import numpy as np
import pandas as pd
from scipy.stats import binom

WINDOW = "1min"
OUTAGE_LOSS = 0.8
MAD_TO_STDDEV = 1.4826
MIN_SPREAD_RATIO = 0.05
MIN_NORMAL_LOSS = 0.005
UNUSUAL_LOSS_PROBABILITY = 0.001
NORM_FIELDS = ["median", "spread", "loss_rate", "history_minutes"]
LABELS_BY_SEVERITY = ["normal", "degraded", "failure"]

def build_windows(raw: pd.DataFrame) -> pd.DataFrame:
    """Raw ping columns: device_id, device_type, timestamp, ping_ms, success (1/0), optional label."""
    df = raw.copy()
    df["timestamp"] = pd.to_datetime(df["timestamp"])
    df["window_start"] = df["timestamp"].dt.floor(WINDOW)
    df["rtt"] = df["ping_ms"].where(df["success"] == 1)

    grouped = df.groupby(["device_id", "window_start"], sort=True)
    windows = grouped.agg(
        device_type=("device_type", "first"),
        n_pings=("success", "size"),
        n_successful=("success", "sum"),
        ping_avg_1m=("rtt", "mean"),
    ).reset_index()
    windows["packet_loss_1m"] = 1 - windows["n_successful"] / windows["n_pings"]

    # research data only: a window takes the most severe label of its pings
    if "label" in df:
        df["severity"] = df["label"].map(LABELS_BY_SEVERITY.index)
        worst = df.groupby(["device_id", "window_start"], sort=True)["severity"].max()
        windows["label"] = [LABELS_BY_SEVERITY[severity] for severity in worst]

    return windows


def is_outage(windows: pd.DataFrame) -> pd.Series:
    """Most pings of the minute got no answer. Based on the share, so it works for any ping interval."""
    return windows["packet_loss_1m"] >= OUTAGE_LOSS


def device_norm(history: pd.DataFrame) -> dict:
    """Outage windows are left out, otherwise days when the device was off would make packet loss look normal."""
    usable = history[~is_outage(history)]
    if usable.empty:
        return {"median": np.nan, "spread": np.nan, "loss_rate": MIN_NORMAL_LOSS, "history_minutes": 0}

    avg = usable["ping_avg_1m"]
    median = float(avg.median())
    spread = MAD_TO_STDDEV * float((avg - median).abs().median())
    lost = (usable["n_pings"] - usable["n_successful"]).sum()
    return {
        "median": median,
        "spread": max(spread, MIN_SPREAD_RATIO * median),
        "loss_rate": max(float(lost / usable["n_pings"].sum()), MIN_NORMAL_LOSS),
        "history_minutes": len(usable),
    }


def device_norms(history: pd.DataFrame) -> pd.DataFrame:
    norms = {device_id: device_norm(windows) for device_id, windows in history.groupby("device_id")}
    return pd.DataFrame.from_dict(norms, orient="index", columns=NORM_FIELDS)


def add_norm_features(windows: pd.DataFrame, norms: pd.DataFrame) -> pd.DataFrame:
    """
    deviation: how many spreads the ping is above the device's median (0 when below),
    loss_excess: packet loss above the device's usual loss,
    loss_unusual: this many lost pings would be very unlikely for the device.
    """
    windows = windows.copy()
    norm = norms.reindex(windows["device_id"]).astype(float)
    median = norm["median"].to_numpy()
    spread = norm["spread"].to_numpy()
    loss_rate = norm["loss_rate"].fillna(MIN_NORMAL_LOSS).to_numpy()

    windows["history_minutes"] = norm["history_minutes"].fillna(0).to_numpy()
    windows["deviation"] = ((windows["ping_avg_1m"] - median) / spread).clip(lower=0).fillna(0.0)
    windows["loss_excess"] = windows["packet_loss_1m"] - loss_rate
    lost = windows["n_pings"] - windows["n_successful"]
    windows["loss_unusual"] = binom.sf(lost - 1, windows["n_pings"], loss_rate) < UNUSUAL_LOSS_PROBABILITY
    return windows
