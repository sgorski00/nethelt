from dataclasses import dataclass
from datetime import datetime, timezone
from pathlib import Path

import joblib
import pandas as pd

from ai_model.features import add_norm_features, device_norms
from ai_model.model import DEFAULT_ALARM_SETTINGS, FEATURES, N_ESTIMATORS, DeviceTypeDetector


@dataclass
class ModelArtifact:
    version: str
    trained_at: str
    features: list[str]
    detectors: dict[str, DeviceTypeDetector]


def train(
    normal_windows: pd.DataFrame,
    version: str | None = None,
    alarm_settings: dict = DEFAULT_ALARM_SETTINGS,
    n_estimators: int = N_ESTIMATORS,
) -> ModelArtifact:
    """Normal traffic, best from many different networks; device norms are computed from the same windows."""
    windows = add_norm_features(normal_windows, device_norms(normal_windows))
    detectors = {}
    for device_type, windows_of_type in windows.groupby("device_type"):
        detector = DeviceTypeDetector(alarm_settings[device_type], n_estimators)
        detectors[device_type] = detector.fit(windows_of_type)

    now = datetime.now(timezone.utc)
    return ModelArtifact(
        version=version or now.strftime("%Y%m%d-%H%M%S"),
        trained_at=now.isoformat(timespec="seconds"),
        features=list(FEATURES),
        detectors=detectors,
    )


def save_artifact(artifact: ModelArtifact, path: Path) -> None:
    path = Path(path)
    path.parent.mkdir(parents=True, exist_ok=True)
    joblib.dump(artifact, path)


def load_artifact(path: Path) -> ModelArtifact:
    return joblib.load(Path(path))
