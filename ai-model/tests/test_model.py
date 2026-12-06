import numpy as np
import pandas as pd

from ai_model.features import add_norm_features, device_norm
from ai_model.model import LEARNING, NO_BASELINE, READY, baseline_status, confirm_alarms


def windows(avg, n_successful=10, device_id="a", start="2025-01-01 10:00"):
    n = len(avg)
    return pd.DataFrame(
        {
            "device_id": device_id,
            "device_type": "LAN_CLIENT",
            "window_start": pd.date_range(start, periods=n, freq="1min"),
            "n_pings": 10,
            "n_successful": n_successful,
            "ping_avg_1m": avg,
            "packet_loss_1m": 1 - np.asarray(n_successful) / 10,
        }
    )


def test_norm_ignores_outage_windows():
    history = pd.concat([windows([5.0] * 50), windows([np.nan] * 50, n_successful=0, start="2025-01-01 11:00")])

    norm = device_norm(history)

    assert norm["median"] == 5.0
    assert norm["history_minutes"] == 50
    assert norm["loss_rate"] < 0.01


def test_deviation_is_measured_in_typical_spreads_of_the_device():
    norms = pd.DataFrame({"median": [5.0], "spread": [1.0], "loss_rate": [0.005], "history_minutes": [100]}, index=["a"])

    result = add_norm_features(windows([5.0, 8.0, 2.0]), norms)

    assert result["deviation"].tolist() == [0.0, 3.0, 0.0]


def test_three_lost_pings_in_a_minute_are_unusual_for_a_device_that_never_loses_any():
    norms = pd.DataFrame({"median": [5.0], "spread": [1.0], "loss_rate": [0.005], "history_minutes": [100]}, index=["a"])

    result = add_norm_features(windows([5.0] * 4, n_successful=[10, 9, 8, 7]), norms)

    assert result["loss_unusual"].tolist() == [False, False, False, True]


def test_baseline_status_depends_on_history_length():
    assert baseline_status(np.array([0, 14, 15, 1439, 1440])).tolist() == [NO_BASELINE, NO_BASELINE, LEARNING, LEARNING, READY]


def test_alarm_is_confirmed_after_consecutive_windows():
    w = windows([1.0] * 6)
    raw_alarms = np.array([True, False, True, True, True, True])

    assert confirm_alarms(w, raw_alarms, 3).tolist() == [False, False, False, False, True, True]


def test_streak_does_not_continue_across_devices_or_gaps():
    w = pd.concat(
        [
            windows([1.0] * 2, device_id="a"),
            windows([1.0] * 2, device_id="b"),
            windows([1.0] * 2, device_id="b", start="2025-01-01 11:00"),
        ],
        ignore_index=True,
    )

    assert not confirm_alarms(w, np.ones(len(w), dtype=bool), 3).any()
