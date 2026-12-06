import pandas as pd

from ai_model.features import NORM_FIELDS, add_norm_features
from ai_model.model import DEFAULT_SENSITIVITY, SENSITIVITIES, detect
from ai_model.training import ModelArtifact

REQUIRED_WINDOW_FIELDS = ["device_id", "device_type", "window_start", "n_pings", "n_successful", "ping_avg_1m", "packet_loss_1m"]


def predict(artifact: ModelArtifact, windows: list[dict], norms: dict[str, dict], sensitivity: str = DEFAULT_SENSITIVITY) -> list[dict]:
    """
    Send a few previous windows of each device too, an anomaly needs several windows in a row.
    norms: device_id -> features.device_norm(); a device without one is checked only by the rules.
    Results come in the order of the input windows.
    """
    if not windows:
        return []
    if sensitivity not in SENSITIVITIES:
        raise ValueError(f"Unknown sensitivity {sensitivity}, use one of {SENSITIVITIES}")

    table = pd.DataFrame(windows)
    table["input_order"] = range(len(table))
    missing = [name for name in REQUIRED_WINDOW_FIELDS if name not in table]
    if missing:
        raise ValueError(f"Missing window fields: {missing}")
    unknown_types = set(table["device_type"]) - set(artifact.detectors)
    if unknown_types:
        raise ValueError(f"No model for device types: {sorted(unknown_types)}")

    table["window_start"] = pd.to_datetime(table["window_start"])
    table = table.sort_values(["device_id", "window_start"]).reset_index(drop=True)
    norms_table = pd.DataFrame.from_dict(norms, orient="index", columns=NORM_FIELDS)
    table = add_norm_features(table, norms_table)

    results = [None] * len(table)
    for device_type, windows_of_type in table.groupby("device_type"):
        windows_of_type = windows_of_type.reset_index(drop=True)
        scores, anomalies, statuses = detect(artifact.detectors[device_type], windows_of_type, sensitivity)
        rows = zip(windows_of_type["input_order"], windows_of_type["device_id"], windows_of_type["window_start"], scores, anomalies, statuses)
        for input_order, device_id, window_start, score, anomaly, status in rows:
            results[input_order] = {
                "device_id": device_id,
                "window_start": window_start.isoformat(),
                "score": None if pd.isna(score) else round(float(score), 4),
                "anomaly": bool(anomaly),
                "baseline_status": status,
                "model_version": artifact.version,
            }
    return results
