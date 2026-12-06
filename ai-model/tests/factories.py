import numpy as np
import pandas as pd

from ai_model.model import LEARNING_MINUTES

DEVICE_TYPES = ["NETWORK_DEVICE", "LAN_CLIENT", "WIFI_CLIENT"]


def normal_windows(device_id, device_type, typical_rtt, n=400, seed=0):
    rng = np.random.default_rng(seed)
    n_successful = np.where(rng.random(n) < 0.05, 9, 10)
    return pd.DataFrame(
        {
            "device_id": device_id,
            "device_type": device_type,
            "window_start": pd.date_range("2025-01-01 00:00", periods=n, freq="1min"),
            "n_pings": 10,
            "n_successful": n_successful,
            "ping_avg_1m": rng.normal(typical_rtt, typical_rtt * 0.1, n),
            "packet_loss_1m": 1 - n_successful / 10,
        }
    )


def window(minute, avg, n_successful=10, device_id="router", device_type="NETWORK_DEVICE"):
    return {
        "device_id": device_id,
        "device_type": device_type,
        "window_start": f"2025-01-02T10:{minute:02d}:00",
        "n_pings": 10,
        "n_successful": n_successful,
        "ping_avg_1m": avg,
        "packet_loss_1m": 1 - n_successful / 10,
    }


def norm(median, history_minutes=LEARNING_MINUTES):
    return {"median": median, "spread": median * 0.1, "loss_rate": 0.005, "history_minutes": history_minutes}
