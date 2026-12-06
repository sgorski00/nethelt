"""Compares ways of deciding that a ping is suspicious, all with the same rules, tuning and unseen-network test."""

from pathlib import Path

import numpy as np
import pandas as pd

from sklearn.ensemble import IsolationForest

import evaluation
from ai_model.features import device_norms, is_outage
from ai_model.model import N_ESTIMATORS, RANDOM_STATE
from tune_model import DEVICE_TYPES, FastForest, alarms_with_rules, pick, try_settings, with_norm_features

OUTPUT_DIR = Path(__file__).resolve().parent / "output" / "methods"
MAX_FALSE_EVENTS_PER_DAY = 1.0

QUANTILES = [0.8, 0.85, 0.9, 0.93, 0.95, 0.97, 0.98, 0.99, 0.995]
METHODS = {
    # ping above a multiple of the device's 99th percentile
    "suggested_threshold": [0.8, 0.9, 1.0, 1.25, 1.5, 2.0, 3.0],
    # ping more than X spreads above the device's median, no AI
    "deviation_rule": [1, 1.5, 2, 3, 4, 5, 6, 8, 10, 15],
    "forest_own": QUANTILES,
    # the same, but one forest for all device types
    "forest_one_for_all_types": QUANTILES,
    # + deviation compared to other devices of the same type
    "forest_own_and_peers": QUANTILES,
}


class OneForestForAllTypes(FastForest):
    """Only the threshold quantile is still chosen per device type."""

    def fit(self, train_windows: pd.DataFrame) -> "OneForestForAllTypes":
        X = train_windows[~is_outage(train_windows)][self.features].to_numpy()
        self.model = IsolationForest(n_estimators=N_ESTIMATORS, random_state=RANDOM_STATE).fit(X)
        self.all_training_scores = -self.model.score_samples(X)
        return self

    def scores(self, windows: pd.DataFrame) -> np.ndarray:
        return -self.model.score_samples(windows[self.features].to_numpy())

    def threshold(self, device_type: str, quantile: float) -> float:
        return float(np.quantile(self.all_training_scores, quantile))


FORESTS = {
    "forest_own": (FastForest, ["deviation", "loss_excess"]),
    "forest_one_for_all_types": (OneForestForAllTypes, ["deviation", "loss_excess"]),
    "forest_own_and_peers": (FastForest, ["deviation", "deviation_from_peers", "loss_excess"]),
}


def with_all_features(windows: pd.DataFrame, norms: pd.DataFrame, p99: pd.Series) -> pd.DataFrame:
    windows = with_norm_features(windows, norms)
    windows["ratio_to_p99"] = (windows["ping_avg_1m"] / windows["device_id"].map(p99)).fillna(0.0)
    windows["deviation_from_peers"] = deviation_from_peers(windows).fillna(0.0)
    return windows


def deviation_from_peers(windows: pd.DataFrame) -> pd.Series:
    """Own deviation minus the median deviation of same-type devices in the same network and minute."""
    result = windows["deviation"].copy()
    for _, group in windows.groupby(["network", "device_type"]):
        table = group.pivot_table(index="window_start", columns="device_id", values="deviation")
        for device_id in table.columns:
            others = table.drop(columns=device_id)
            if others.shape[1] == 0:
                continue
            peers_median = pd.Series(np.nanmedian(others.to_numpy(), axis=1), index=table.index)
            rows = group[group["device_id"] == device_id]
            matched = rows["window_start"].map(peers_median)
            result.loc[rows.index] = (rows["deviation"] - matched).where(matched.notna(), rows["deviation"])
    return result.clip(lower=0)


def suspicious_ping(method: str, windows: pd.DataFrame, parameter: float, device_type: str, forests: dict) -> np.ndarray:
    if method == "suggested_threshold":
        return (windows["ratio_to_p99"] > parameter).to_numpy()
    if method == "deviation_rule":
        return (windows["deviation"] > parameter).to_numpy()
    forest = forests[method]
    return windows["score_" + method].to_numpy() > forest.threshold(device_type, parameter)


def prepared(windows: pd.DataFrame, norms: pd.DataFrame, p99: pd.Series, forests: dict) -> pd.DataFrame:
    windows = with_all_features(windows, norms, p99)
    for method, forest in forests.items():
        windows["score_" + method] = forest.scores(windows)
    return windows


def compare(networks: dict) -> tuple[pd.DataFrame, pd.DataFrame, pd.DataFrame]:
    results, by_kind, chosen_settings = [], [], []
    norms = pd.concat([device_norms(n.train) for n in networks.values()])
    p99 = pd.concat([n.train[~is_outage(n.train)].groupby("device_id")["ping_avg_1m"].quantile(0.99) for n in networks.values()])

    for tested_name, tested in networks.items():
        others = [n for name, n in networks.items() if name != tested_name]
        train_windows = pd.concat([with_all_features(n.train, norms, p99) for n in others], ignore_index=True)
        forests = {method: forest(features).fit(train_windows) for method, (forest, features) in FORESTS.items()}
        validation = [prepared(n.scenarios[s][0], norms, p99, forests) for n in others for s in evaluation.VALIDATION_SEEDS]
        tests = {seed: prepared(tested.scenarios[seed][0], norms, p99, forests) for seed in evaluation.TEST_SEEDS}

        for method, parameters in METHODS.items():
            settings = {}
            for device_type in DEVICE_TYPES:

                def method_says_suspicious(windows: pd.DataFrame, parameter: float) -> np.ndarray:
                    return suspicious_ping(method, windows, parameter, device_type, forests)

                tried = try_settings(validation, device_type, parameters, method_says_suspicious)
                settings[device_type] = pick(tried, MAX_FALSE_EVENTS_PER_DAY, "f1")
                chosen_settings.append({"tested_network": tested_name, "method": method, "device_type": device_type,
                                        **settings[device_type]})

            for seed, windows in tests.items():
                episodes = tested.scenarios[seed][1]
                alarms = np.zeros(len(windows), dtype=bool)
                for device_type, setting in settings.items():
                    of_type = (windows["device_type"] == device_type).to_numpy()
                    part = windows[of_type].reset_index(drop=True)
                    flags = suspicious_ping(method, part, setting["parameter"], device_type, forests)
                    alarms[of_type] = alarms_with_rules(part, flags, int(setting["minutes_in_a_row"]))
                for device_type in ["ALL", *DEVICE_TYPES]:
                    part = np.ones(len(windows), bool) if device_type == "ALL" else (windows["device_type"] == device_type).to_numpy()
                    part_windows = windows[part].reset_index(drop=True)
                    part_episodes = episodes[episodes["device_id"].isin(part_windows["device_id"])]
                    results.append({"tested_network": tested_name, "method": method, "seed": seed, "device_type": device_type,
                                    **evaluation.evaluate(part_windows, part_episodes, alarms[part])})
                by_kind.append(evaluation.detection_by_kind(windows, episodes, alarms).assign(tested_network=tested_name, method=method))
    return pd.DataFrame(results), pd.concat(by_kind, ignore_index=True), pd.DataFrame(chosen_settings)


def main(networks: dict):
    OUTPUT_DIR.mkdir(parents=True, exist_ok=True)
    results, by_kind, settings = compare(networks)
    results.to_csv(OUTPUT_DIR / "methods.csv", index=False)
    by_kind.to_csv(OUTPUT_DIR / "methods_by_kind.csv", index=False)
    settings.to_csv(OUTPUT_DIR / "methods_settings.csv", index=False)
    print("Method comparison saved in", OUTPUT_DIR)
