import numpy as np
import pandas as pd

# Draws of added problems: the first tune thresholds, the others only judge the result.
VALIDATION_SEEDS = [1, 2, 3, 4, 5]
TEST_SEEDS = [101, 102, 103, 104, 105]


def attach_episodes(windows: pd.DataFrame, episodes: pd.DataFrame) -> pd.DataFrame:
    """Adds `episode` (-1 for none) and `kind` of the problem each window belongs to."""
    windows = windows.copy()
    windows["episode"] = -1
    windows["kind"] = ""
    for idx, episode in episodes.iterrows():
        inside = (
            (windows["device_id"] == episode["device_id"])
            & (windows["window_start"] >= episode["degradation_start"])
            & (windows["window_start"] < episode["end"])
        )
        windows.loc[inside, "episode"] = idx
        windows.loc[inside, "kind"] = episode["kind"]
    return windows


def evaluate(windows: pd.DataFrame, episodes: pd.DataFrame, alarms: np.ndarray) -> dict:
    """Windows must be sorted by device and time."""
    problem = (windows["label"] != "normal").to_numpy()
    true_alarms = int((alarms & problem).sum())
    false_alarms = int((alarms & ~problem).sum())
    precision = true_alarms / max(true_alarms + false_alarms, 1)
    recall = true_alarms / max(problem.sum(), 1)
    metrics = {
        "precision": precision,
        "recall": recall,
        "f1": 2 * precision * recall / (precision + recall) if precision + recall else 0.0,
        "false_events_per_day": false_events_per_day(windows, alarms),
        "recall_failure": share_with_alarm(alarms, (windows["label"] == "failure").to_numpy()),
    }
    metrics.update(evaluate_episodes(windows, episodes, alarms))
    return metrics


def share_with_alarm(alarms: np.ndarray, selected: np.ndarray) -> float:
    return float(alarms[selected].mean()) if selected.any() else np.nan


def false_events_per_day(windows: pd.DataFrame, alarms: np.ndarray) -> float:
    """An alarm lasting several minutes counts once, like the notification the user gets."""
    normal = (windows["label"] == "normal").to_numpy()
    device = windows["device_id"].to_numpy()
    previous_alarm = np.r_[False, alarms[:-1]]
    same_device_as_previous = np.r_[False, device[1:] == device[:-1]]

    previous_is_alarm = previous_alarm & same_device_as_previous

    new_false_events = alarms & ~previous_is_alarm & normal
    events = new_false_events.sum()
    return events / max(normal.sum(), 1) * 60 * 24


def first_alarms(windows: pd.DataFrame, alarms: np.ndarray) -> pd.Series:
    alarm_times = windows.loc[alarms & (windows["episode"] >= 0).to_numpy(), ["episode", "window_start"]]
    return alarm_times.groupby("episode")["window_start"].min()


def evaluate_episodes(windows: pd.DataFrame, episodes: pd.DataFrame, alarms: np.ndarray) -> dict:
    first_alarm = first_alarms(windows, alarms)
    detected, delays, warned_before_failure, lead_times = [], [], [], []
    for idx, episode in episodes.iterrows():
        first = first_alarm.get(idx, pd.NaT)
        detected.append(pd.notna(first))
        if pd.notna(first):
            delays.append((first - episode["degradation_start"]).total_seconds() / 60)
        if pd.notna(episode["failure_start"]):
            warned = pd.notna(first) and first < episode["failure_start"]
            warned_before_failure.append(warned)
            if warned:
                lead_times.append((episode["failure_start"] - first).total_seconds() / 60)
    return {
        "episodes_detected": np.mean(detected) if detected else np.nan,
        "warned_before_failure": np.mean(warned_before_failure) if warned_before_failure else np.nan,
        "detection_delay_min": np.median(delays) if delays else np.nan,
        "lead_time_min": np.median(lead_times) if lead_times else np.nan,
    }


def detection_by_kind(windows: pd.DataFrame, episodes: pd.DataFrame, alarms: np.ndarray) -> pd.DataFrame:
    first_alarm = first_alarms(windows, alarms)
    rows = []
    for idx, episode in episodes.iterrows():
        first = first_alarm.get(idx, pd.NaT)
        rows.append(
            {
                "kind": episode["kind"],
                "detected": float(pd.notna(first)),
                "delay_min": (first - episode["degradation_start"]).total_seconds() / 60 if pd.notna(first) else np.nan,
            }
        )
    return pd.DataFrame(rows)
