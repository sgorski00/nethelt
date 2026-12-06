import numpy as np
import pandas as pd
from sklearn.ensemble import IsolationForest

from ai_model.features import WINDOW, is_outage

RANDOM_STATE = 42
N_ESTIMATORS = 100
MAX_SCORE = 1.0
FEATURES = ["deviation", "loss_excess"]

# History needed before the model is used, and before the user's sensitivity is used.
MIN_HISTORY_MINUTES = 15
LEARNING_MINUTES = 24 * 60

NO_BASELINE = "NO_BASELINE"
LEARNING = "LEARNING"
READY = "READY"

SENSITIVITIES = ["LOW", "MEDIUM", "HIGH"]
DEFAULT_SENSITIVITY = "MEDIUM"
LEARNING_SETTING = "LEARNING"

# From research/tune_model.py.
DEFAULT_ALARM_SETTINGS = {
    "NETWORK_DEVICE": {
        "LEARNING": {"threshold_quantile": 0.97, "consecutive_windows": 4},
        "LOW": {"threshold_quantile": 0.96, "consecutive_windows": 4},
        "MEDIUM": {"threshold_quantile": 0.93, "consecutive_windows": 4},
        "HIGH": {"threshold_quantile": 0.89, "consecutive_windows": 4},
    },
    "LAN_CLIENT": {
        "LEARNING": {"threshold_quantile": 0.99, "consecutive_windows": 3},
        "LOW": {"threshold_quantile": 0.96, "consecutive_windows": 3},
        "MEDIUM": {"threshold_quantile": 0.94, "consecutive_windows": 3},
        "HIGH": {"threshold_quantile": 0.92, "consecutive_windows": 3},
    },
    "WIFI_CLIENT": {
        "LEARNING": {"threshold_quantile": 0.83, "consecutive_windows": 4},
        "LOW": {"threshold_quantile": 0.84, "consecutive_windows": 4},
        "MEDIUM": {"threshold_quantile": 0.82, "consecutive_windows": 4},
        "HIGH": {"threshold_quantile": 0.8, "consecutive_windows": 4},
    },
}


class DeviceTypeDetector:

    def __init__(self, alarm_settings: dict, n_estimators: int = N_ESTIMATORS):
        self.alarm_settings = alarm_settings
        self.model = IsolationForest(n_estimators=n_estimators, random_state=RANDOM_STATE)
        self.thresholds = {}

    def fit(self, normal_windows: pd.DataFrame) -> "DeviceTypeDetector":
        train = normal_windows[~is_outage(normal_windows)]
        self.model.fit(train[FEATURES].to_numpy())
        train_scores = self._forest_scores(train)
        for sensitivity, setting in self.alarm_settings.items():
            self.thresholds[sensitivity] = float(np.quantile(train_scores, setting["threshold_quantile"]))
        return self

    def score(self, windows: pd.DataFrame) -> np.ndarray:
        """Anomaly score from 0 to 1. An outage window gets the maximum score."""
        scores = np.full(len(windows), MAX_SCORE)
        measurable = ~is_outage(windows).to_numpy()
        if measurable.any():
            scores[measurable] = self._forest_scores(windows[measurable])
        return scores

    def is_above_threshold(self, scores: np.ndarray, sensitivity: str) -> np.ndarray:
        return scores > self.thresholds[sensitivity]

    def consecutive_windows(self, sensitivity: str) -> int:
        return self.alarm_settings[sensitivity]["consecutive_windows"]

    def _forest_scores(self, windows: pd.DataFrame) -> np.ndarray:
        return -self.model.score_samples(windows[FEATURES].to_numpy())


def baseline_status(history_minutes: np.ndarray) -> np.ndarray:
    status = np.full(len(history_minutes), READY, dtype=object)
    status[history_minutes < LEARNING_MINUTES] = LEARNING
    status[history_minutes < MIN_HISTORY_MINUTES] = NO_BASELINE
    return status


def detect(detector: DeviceTypeDetector, windows: pd.DataFrame, sensitivity: str) -> tuple[np.ndarray, np.ndarray, np.ndarray]:
    """
    Windows of one device type, sorted by device and time.
    NO_BASELINE: only the rules, LEARNING: learning settings, READY: the user's sensitivity.
    An outage is an anomaly at once, anything else needs several windows in a row.
    """
    status = baseline_status(windows["history_minutes"].to_numpy())
    scores = detector.score(windows)
    outage = is_outage(windows).to_numpy()
    loss_unusual = windows["loss_unusual"].to_numpy()

    anomaly = outage.copy()
    for current_status, used_sensitivity in [(NO_BASELINE, LEARNING_SETTING), (LEARNING, LEARNING_SETTING), (READY, sensitivity)]:
        suspicious = loss_unusual.copy()
        if current_status != NO_BASELINE:
            suspicious |= detector.is_above_threshold(scores, used_sensitivity)
        confirmed = confirm_alarms(windows, suspicious, detector.consecutive_windows(used_sensitivity))
        in_status = status == current_status
        anomaly[in_status] |= confirmed[in_status]

    scores[status == NO_BASELINE] = np.where(outage[status == NO_BASELINE], MAX_SCORE, np.nan)
    return scores, anomaly, status


def confirm_alarms(windows: pd.DataFrame, alarms: np.ndarray, consecutive_windows: int) -> np.ndarray:
    device_ids = windows["device_id"].to_numpy()
    starts = pd.to_datetime(windows["window_start"]).to_numpy()
    one_window = np.timedelta64(pd.Timedelta(WINDOW))

    confirmed = np.zeros(len(windows), dtype=bool)
    streak = 0
    for i in range(len(windows)):
        follows_previous = i > 0 and device_ids[i] == device_ids[i - 1] and starts[i] - starts[i - 1] == one_window
        if not alarms[i]:
            streak = 0
        elif follows_previous:
            streak += 1
        else:
            streak = 1
        confirmed[i] = streak >= consecutive_windows
    return confirmed
