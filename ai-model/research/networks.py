from pathlib import Path

import numpy as np
import pandas as pd
import yaml

import evaluation
import real_data
import synthetic
from ai_model.features import build_windows

PROFILES_PATH = Path(__file__).resolve().parent / "profiles.yaml"
SEED = 42
BLOCK_MINUTES = 60

JITTER_UPPER_QUANTILE = 0.75
JITTER_LOWER_QUANTILE = 0.25
IQR_TO_STD_FACTOR = 1.349


def load_profiles_config() -> dict:
    with open(PROFILES_PATH) as f:
        return yaml.safe_load(f)


def build_networks() -> dict:
    config = load_profiles_config()
    raw = real_data.load_raw_pings()
    rng = np.random.default_rng(SEED)
    return {name: Network(name, profile, config, raw, rng) for name, profile in config["profiles"].items()}


class Network:
    """
    train: normal windows, for training and device norms,
    scenarios: the other hours with problems added, per seed,
    network_wide: the other hours with the whole network slowed down, per seed.
    """

    def __init__(self, name: str, profile: dict, config: dict, raw: pd.DataFrame, rng: np.random.Generator):
        self.name = name
        pings = reshape_to_profile(raw, name, profile, rng)
        pings = synthetic.add_background_loss(pings, profile["background_loss"], SEED)
        train_pings, test_pings = synthetic.split_in_blocks(pings, BLOCK_MINUTES)
        self.train = self._windows(train_pings)

        self.scenarios = {}
        for seed in evaluation.VALIDATION_SEEDS + evaluation.TEST_SEEDS:
            labelled, episodes = [], []
            for i, (_, device) in enumerate(test_pings.groupby("device_id")):
                device_pings, device_episodes = synthetic.inject_anomalies(device, problems_sized_for(device, config), seed * 100 + i)
                labelled.append(device_pings)
                episodes.append(device_episodes)
            self.scenarios[seed] = self._labelled_windows(labelled, episodes)

        self.network_wide = {}
        for seed in evaluation.TEST_SEEDS:
            labelled, episodes = whole_network_slowdown(test_pings, seed)
            self.network_wide[seed] = self._labelled_windows([labelled], [episodes])

    def _windows(self, pings: pd.DataFrame) -> pd.DataFrame:
        windows = build_windows(pings)
        windows["network"] = self.name
        return windows

    def _labelled_windows(self, pings: list, episodes: list) -> tuple[pd.DataFrame, pd.DataFrame]:
        episodes = pd.concat(episodes, ignore_index=True)
        windows = self._windows(pd.concat(pings, ignore_index=True))
        return evaluation.attach_episodes(windows, episodes), episodes


def robust_jitter(rtt: pd.Series) -> float:
    """Spread of the ping ignoring rare spikes (IQR scaled to a standard deviation)."""
    return (rtt.quantile(JITTER_UPPER_QUANTILE) - rtt.quantile(JITTER_LOWER_QUANTILE)) / IQR_TO_STD_FACTOR


def reshape_to_profile(raw: pd.DataFrame, name: str, profile: dict, rng: np.random.Generator) -> pd.DataFrame:
    """All devices of a network get the same shift and scale, so differences between device types stay real."""
    infrastructure = raw[raw["device_type"] == "NETWORK_DEVICE"].groupby("device_id")["ping_ms"]
    reference_rtt = infrastructure.median().median()
    reference_jitter = infrastructure.apply(robust_jitter).median()
    network_rtt = rng.uniform(*profile["rtt_ms"])
    jitter_scale = rng.uniform(*profile["jitter_ms"]) / reference_jitter

    devices = []
    for device_id, device in raw.groupby("device_id"):
        rtt = device["ping_ms"]
        typical_rtt = network_rtt + (rtt.median() - reference_rtt)
        reshaped = typical_rtt + (rtt - rtt.median()) * jitter_scale
        devices.append(
            device.assign(
                device_id=f"{name}/{device_id}",
                ping_ms=reshaped.clip(lower=0.1).round(3),
                typical_rtt=typical_rtt,
                jitter=robust_jitter(rtt) * jitter_scale,
            )
        )
    return pd.concat(devices, ignore_index=True)


def problems_sized_for(device: pd.DataFrame, config: dict) -> dict:
    """Problem sizes relative to the device's typical ping and jitter."""
    typical_rtt = device["typical_rtt"].iloc[0]
    jitter = device["jitter"].iloc[0]
    size = {
        "delay_ms": [factor * typical_rtt for factor in config["relative_delay"]],
        "jitter_ms": [factor * jitter for factor in config["relative_jitter"]],
    }
    return {**config, "device_types": {device["device_type"].iloc[0]: size}}


def whole_network_slowdown(test_pings: pd.DataFrame, seed: int) -> tuple[pd.DataFrame, pd.DataFrame]:
    """All devices slow down at the same time, e.g. a congested uplink."""
    rng = np.random.default_rng(seed)
    reference = test_pings[test_pings["device_id"].str.endswith("/switch")]
    block_starts = reference.groupby("segment")["timestamp"].min().sort_values()
    chosen_blocks = rng.choice(len(block_starts), size=min(2, len(block_starts)), replace=False)

    pings, episodes = [], []
    for device_id, device in test_pings.groupby("device_id"):
        device = device.sort_values("timestamp").reset_index(drop=True).copy()
        for block in chosen_blocks:
            start = block_starts.iloc[block].ceil("1min") + pd.Timedelta(minutes=5)
            end = start + pd.Timedelta(minutes=20)
            if not ((device["timestamp"] >= start) & (device["timestamp"] < end)).any():
                continue
            episode = {
                "kind": "network_wide", "sudden": False, "phase_label": "degraded",
                "degradation_start": start, "failure_start": pd.NaT, "end": end,
                "delay_ms": 3 * device["typical_rtt"].iloc[0], "jitter_ms": 2 * device["jitter"].iloc[0],
                "max_loss": 0.0, "failure_loss": 0.0, "failure_delay_ms": 0.0, "failure_jitter_ms": 0.0,
            }
            synthetic.apply_episode(device, episode, rng)
            episodes.append({"device_id": device_id, **episode})
        pings.append(device)
    return pd.concat(pings, ignore_index=True), pd.DataFrame(episodes)
