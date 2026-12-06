import numpy as np
import pandas as pd
import pytest

from ai_model.features import build_windows, is_outage


def pings(device_id, start, rtts, label="normal"):
    timestamps = pd.date_range(start, periods=len(rtts), freq="6s")
    return pd.DataFrame(
        {
            "device_id": device_id,
            "device_type": "LAN_CLIENT",
            "timestamp": timestamps,
            "ping_ms": rtts,
            "success": [0 if np.isnan(r) else 1 for r in rtts],
            "label": label,
        }
    )


def test_window_statistics_use_only_successful_pings():
    raw = pings("a", "2025-01-01 10:00:00", [1.0, 2.0, 3.0, np.nan, 4.0, np.nan, 5.0, 6.0, 7.0, 8.0])

    window = build_windows(raw).iloc[0]

    assert window["n_pings"] == 10
    assert window["packet_loss_1m"] == pytest.approx(0.2)
    assert window["ping_avg_1m"] == pytest.approx(4.5)


def test_window_without_answers_has_no_rtt_statistics():
    raw = pings("a", "2025-01-01 10:00:00", [np.nan] * 10)

    window = build_windows(raw).iloc[0]

    assert window["packet_loss_1m"] == 1.0
    assert np.isnan(window["ping_avg_1m"])


def test_outage_depends_on_share_of_lost_pings_not_on_their_number():
    rare_pings = pings("a", "2025-01-01 10:00:00", [1.0, 2.0]).iloc[::5]
    mostly_lost = pings("b", "2025-01-01 10:00:00", [1.0, 2.0] + [np.nan] * 8)

    windows = build_windows(pd.concat([rare_pings, mostly_lost]))

    assert is_outage(windows).tolist() == [False, True]


def test_window_gets_most_severe_label():
    raw = pd.concat(
        [
            pings("a", "2025-01-01 10:00:00", [1.0] * 5, label="degraded"),
            pings("a", "2025-01-01 10:00:30", [1.0] * 5, label="failure"),
        ]
    )

    assert build_windows(raw).iloc[0]["label"] == "failure"
