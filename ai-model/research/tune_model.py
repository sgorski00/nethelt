"""
Tunes the thresholds of the production model and checks it with the real code on networks it was not tuned on.
The result (alarm_settings.json) goes to DEFAULT_ALARM_SETTINGS in src/ai_model/model.py.
"""

import json
from pathlib import Path

import numpy as np
import pandas as pd
from sklearn.ensemble import IsolationForest

import evaluation
from ai_model.features import add_norm_features, device_norms, is_outage
from ai_model.model import FEATURES, LEARNING_MINUTES, N_ESTIMATORS, RANDOM_STATE, SENSITIVITIES, detect
from ai_model.training import train

OUTPUT_DIR = Path(__file__).resolve().parent / "output" / "model"
DEVICE_TYPES = ["NETWORK_DEVICE", "LAN_CLIENT", "WIFI_CLIENT"]

# Most false alarms per device per day on the tuning networks.
SENSITIVITY_BUDGETS = {"LOW": 0.25, "MEDIUM": 2.5, "HIGH": 5.0}
LEARNING_BUDGET = 1.0
# Learning settings are tuned on norms from only this much history.
LEARNING_TUNING_HISTORY_MINUTES = 60

THRESHOLD_QUANTILES = [round(0.80 + 0.01 * i, 2) for i in range(20)] + [0.995]
CONSECUTIVE_OPTIONS = [1, 2, 3, 4, 5, 6, 7, 8]


class FastForest:
    """The production forest that keeps its training scores, so any quantile can be tried without retraining."""

    def __init__(self, features: list[str] = FEATURES):
        self.features = features
        self.models = {}
        self.training_scores = {}

    def fit(self, train_windows: pd.DataFrame) -> "FastForest":
        for device_type, windows in train_windows.groupby("device_type"):
            X = windows[~is_outage(windows)][self.features].to_numpy()
            model = IsolationForest(n_estimators=N_ESTIMATORS, random_state=RANDOM_STATE).fit(X)
            self.models[device_type] = model
            self.training_scores[device_type] = -model.score_samples(X)
        return self

    def scores(self, windows: pd.DataFrame) -> np.ndarray:
        scores = np.zeros(len(windows))
        for device_type, model in self.models.items():
            of_type = (windows["device_type"] == device_type).to_numpy()
            if of_type.any():
                scores[of_type] = -model.score_samples(windows.loc[of_type, self.features].to_numpy())
        return scores

    def threshold(self, device_type: str, quantile: float) -> float:
        return float(np.quantile(self.training_scores[device_type], quantile))


def with_norm_features(windows: pd.DataFrame, norms: pd.DataFrame) -> pd.DataFrame:
    """Also sorts by device and time."""
    windows = add_norm_features(windows, norms)
    return windows.sort_values(["device_id", "window_start"]).reset_index(drop=True)


def confirm(windows: pd.DataFrame, flags: np.ndarray, minutes_in_a_row: int) -> np.ndarray:
    """Array version of confirm_alarms from src/ai_model/model.py, much faster for thousands of runs."""
    device = windows["device_id"].to_numpy()
    start = windows["window_start"].to_numpy()
    follows = np.r_[False, (device[1:] == device[:-1]) & (start[1:] - start[:-1] == np.timedelta64(60, "s"))]
    confirmed = flags.copy()
    earlier_flags, chain = flags.copy(), np.ones(len(flags), dtype=bool)
    for _ in range(minutes_in_a_row - 1):
        chain = chain & follows
        earlier_flags = np.r_[False, earlier_flags[:-1]]
        confirmed = confirmed & earlier_flags & chain
        follows = np.r_[False, follows[:-1]] & follows
    return confirmed


def alarms_with_rules(windows: pd.DataFrame, suspicious_ping: np.ndarray, minutes_in_a_row: int) -> np.ndarray:
    """Suspicious ping or unusual loss for N minutes in a row; an outage at once."""
    suspicious = suspicious_ping | windows["loss_unusual"].to_numpy()
    return confirm(windows, suspicious, minutes_in_a_row) | is_outage(windows).to_numpy()


def quick_measures(windows: pd.DataFrame, alarms: np.ndarray) -> dict:
    problem = (windows["label"] != "normal").to_numpy()
    true_alarms = (alarms & problem).sum()
    precision = true_alarms / max(alarms.sum(), 1)
    recall = true_alarms / max(problem.sum(), 1)
    return {
        "f1": 2 * precision * recall / (precision + recall) if precision + recall else 0.0,
        "recall": recall,
        "false_events_per_day": evaluation.false_events_per_day(windows, alarms),
    }


def try_settings(validation: list[pd.DataFrame], device_type: str, parameters: list, suspicious_ping) -> list[dict]:
    """Measures every (parameter, minutes in a row) pair for one device type."""
    of_type = [w[w["device_type"] == device_type].reset_index(drop=True) for w in validation]
    results = []
    for parameter in parameters:
        flags = [suspicious_ping(w, parameter) for w in of_type]
        for minutes_in_a_row in CONSECUTIVE_OPTIONS:
            measures = [quick_measures(w, alarms_with_rules(w, f, minutes_in_a_row)) for w, f in zip(of_type, flags)]
            mean = pd.DataFrame(measures).mean()
            results.append({"parameter": parameter, "minutes_in_a_row": minutes_in_a_row, **mean.to_dict()})
    return results


def pick(settings: list[dict], budget: float, best_by: str) -> dict:
    """The quietest setting if none fits the budget."""
    within_budget = [s for s in settings if s["false_events_per_day"] <= budget]
    if within_budget:
        return max(within_budget, key=lambda s: (s[best_by], -s["false_events_per_day"]))
    return min(settings, key=lambda s: s["false_events_per_day"])


def as_model_setting(setting: dict) -> dict:
    return {"threshold_quantile": setting["parameter"], "consecutive_windows": int(setting["minutes_in_a_row"])}


def sensitivity_levels(settings: list[dict]) -> dict:
    """Levels share the number of minutes and differ only by threshold, so a more sensitive one never alerts later."""
    options = []
    for minutes_in_a_row in CONSECUTIVE_OPTIONS:
        same_minutes = [s for s in settings if s["minutes_in_a_row"] == minutes_in_a_row]
        levels = {level: pick(same_minutes, budget, "recall") for level, budget in SENSITIVITY_BUDGETS.items()}
        medium = levels["MEDIUM"]
        medium_fits = medium["false_events_per_day"] <= SENSITIVITY_BUDGETS["MEDIUM"]
        options.append(((medium_fits, medium["recall"], -medium["false_events_per_day"]), levels))
    best_levels = max(options, key=lambda option: option[0])[1]
    return {level: as_model_setting(setting) for level, setting in best_levels.items()}


def first_minutes(windows: pd.DataFrame, minutes: int) -> pd.DataFrame:
    return windows.sort_values(["device_id", "window_start"]).groupby("device_id").head(minutes)


def scored_validation(networks: list, forest: FastForest, norms: pd.DataFrame) -> list[pd.DataFrame]:
    validation = []
    for network in networks:
        for seed in evaluation.VALIDATION_SEEDS:
            windows = with_norm_features(network.scenarios[seed][0], norms)
            windows["forest_score"] = forest.scores(windows)
            validation.append(windows)
    return validation


_tuned = {}


def tune(networks: list) -> dict:
    """Same structure as DEFAULT_ALARM_SETTINGS."""
    key = tuple(sorted(n.name for n in networks))
    if key in _tuned:
        return _tuned[key]

    full_norms = pd.concat([device_norms(n.train) for n in networks])
    short_norms = pd.concat([device_norms(first_minutes(n.train, LEARNING_TUNING_HISTORY_MINUTES)) for n in networks])
    forest = FastForest().fit(pd.concat([with_norm_features(n.train, full_norms) for n in networks]))
    validation = scored_validation(networks, forest, full_norms)
    learning_validation = scored_validation(networks, forest, short_norms)

    settings = {}
    for device_type in DEVICE_TYPES:

        def forest_says_suspicious(windows: pd.DataFrame, quantile: float) -> np.ndarray:
            return windows["forest_score"].to_numpy() > forest.threshold(device_type, quantile)

        tried = try_settings(validation, device_type, THRESHOLD_QUANTILES, forest_says_suspicious)
        settings[device_type] = sensitivity_levels(tried)
        tried_learning = try_settings(learning_validation, device_type, THRESHOLD_QUANTILES, forest_says_suspicious)
        learning = pick(tried_learning, LEARNING_BUDGET, "recall")
        settings[device_type]["LEARNING"] = as_model_setting(learning)
    _tuned[key] = settings
    return settings


def production_alarms(artifact, windows: pd.DataFrame, sensitivity: str) -> np.ndarray:
    """Windows must be sorted by device and time."""
    alarms = np.zeros(len(windows), dtype=bool)
    for device_type, detector in artifact.detectors.items():
        of_type = (windows["device_type"] == device_type).to_numpy()
        if of_type.any():
            _, alarms[of_type], _ = detect(detector, windows[of_type].reset_index(drop=True), sensitivity)
    return alarms


def check_on_unseen_networks(networks: dict, history_minutes: int | None = None) -> pd.DataFrame:
    """Tests each network with a model tuned and trained on the others. history_minutes simulates new devices."""
    rows = []
    all_norms = pd.concat([device_norms(n.train) for n in networks.values()])
    for tested_name, tested in networks.items():
        others = [n for name, n in networks.items() if name != tested_name]
        artifact = train(pd.concat([n.train for n in others], ignore_index=True), alarm_settings=tune(others))

        norms = all_norms.copy()
        if history_minutes is None:
            norms["history_minutes"] = LEARNING_MINUTES
        else:
            norms.update(device_norms(first_minutes(tested.train, history_minutes)))

        for scenario, data in [("device", tested.scenarios), ("network_wide", tested.network_wide)]:
            for seed in evaluation.TEST_SEEDS:
                windows, episodes = data[seed]
                windows = with_norm_features(windows, norms)
                for sensitivity in SENSITIVITIES:
                    alarms = production_alarms(artifact, windows, sensitivity)
                    for device_type in ["ALL", *DEVICE_TYPES]:
                        part = np.ones(len(windows), bool) if device_type == "ALL" else (windows["device_type"] == device_type).to_numpy()
                        part_windows = windows[part].reset_index(drop=True)
                        part_episodes = episodes[episodes["device_id"].isin(part_windows["device_id"])]
                        rows.append({"tested_network": tested_name, "scenario": scenario, "seed": seed,
                                     "sensitivity": sensitivity, "device_type": device_type,
                                     **evaluation.evaluate(part_windows, part_episodes, alarms[part])})
    return pd.DataFrame(rows)


def main(networks: dict):
    OUTPUT_DIR.mkdir(parents=True, exist_ok=True)
    check_on_unseen_networks(networks).to_csv(OUTPUT_DIR / "sensitivities.csv", index=False)
    new_device = [check_on_unseen_networks(networks, minutes).assign(history_minutes=minutes) for minutes in [10, 20, 60, 180]]
    pd.concat(new_device).to_csv(OUTPUT_DIR / "new_device.csv", index=False)
    settings = tune(list(networks.values()))
    (OUTPUT_DIR / "alarm_settings.json").write_text(json.dumps(settings, indent=2))
    print("Model tuning results saved in", OUTPUT_DIR)
