import numpy as np
import pandas as pd


def split_in_blocks(raw: pd.DataFrame, block_minutes: int) -> tuple[pd.DataFrame, pd.DataFrame]:
    """Alternating blocks, so train and test cover the same hours of the day."""
    start = raw.groupby("device_id")["timestamp"].transform("min").dt.floor("1min")
    block = ((raw["timestamp"] - start) // pd.Timedelta(minutes=block_minutes)).astype(int)
    with_blocks = raw.assign(segment=block)
    return (
        with_blocks[block % 2 == 0].reset_index(drop=True),
        with_blocks[block % 2 == 1].reset_index(drop=True),
    )


def add_background_loss(raw: pd.DataFrame, loss_rate: float, seed: int) -> pd.DataFrame:
    """Real traces have almost no lost packets."""
    rng = np.random.default_rng(seed)
    with_loss = raw.copy()
    lost = rng.random(len(with_loss)) < loss_rate
    with_loss.loc[lost, ["ping_ms", "success"]] = [np.nan, 0]
    return with_loss


def inject_anomalies(raw: pd.DataFrame, config: dict, seed: int) -> tuple[pd.DataFrame, pd.DataFrame]:
    """Returns the changed pings and the list of added problems (episodes)."""
    rng = np.random.default_rng(seed)
    pings, episodes = [], []
    for (device_id, _), device in raw.groupby(["device_id", "segment"], sort=False):
        device = device.sort_values("timestamp").reset_index(drop=True).copy()
        for episode in plan_episodes(device, config, rng):
            apply_episode(device, episode, rng)
            episodes.append({"device_id": device_id, **episode})
        pings.append(device)
    return pd.concat(pings, ignore_index=True), pd.DataFrame(episodes)


def plan_episodes(device: pd.DataFrame, config: dict, rng: np.random.Generator) -> list[dict]:
    plan = config["episodes"]
    kinds = config["degradation"]["kinds"]
    size = config["device_types"][device["device_type"].iloc[0]]
    block_end = device["timestamp"].max()
    start = (device["timestamp"].min() + pd.Timedelta(minutes=plan["first_after_minutes"])).ceil("1min")

    episodes = []
    while len(episodes) < plan["max_per_segment"]:
        kind = list(kinds)[rng.integers(len(kinds))]
        params = kinds[kind]
        problem_minutes = rng.integers(*params.get("duration_minutes", config["degradation"]["duration_minutes"]), endpoint=True)
        ends_with_failure = params.get("can_fail", True) and rng.random() < plan["failure_probability"]
        failure_minutes = rng.integers(*config["failure"]["duration_minutes"], endpoint=True) if ends_with_failure else 0

        failure_start = start + pd.Timedelta(minutes=int(problem_minutes))
        end = failure_start + pd.Timedelta(minutes=int(failure_minutes))
        if end > block_end:
            break

        episodes.append(
            {
                "kind": kind,
                "sudden": params.get("sudden", False),
                "phase_label": params.get("label", "degraded"),
                "degradation_start": start,
                "failure_start": failure_start if ends_with_failure else pd.NaT,
                "end": end,
                "delay_ms": rng.uniform(*size["delay_ms"]) if params["delay"] else 0.0,
                "jitter_ms": rng.uniform(*size["jitter_ms"]) if params["delay"] else 0.0,
                "max_loss": rng.uniform(*params["max_loss"]),
                "failure_loss": rng.uniform(*config["failure"]["loss"]) if ends_with_failure else 0.0,
                "failure_delay_ms": 2 * rng.uniform(*size["delay_ms"]),
                "failure_jitter_ms": 2 * rng.uniform(*size["jitter_ms"]),
            }
        )
        gap = pd.Timedelta(minutes=plan["min_gap_minutes"] * (1 + rng.random()))
        start = (end + gap).ceil("1min")
    return episodes


def apply_episode(device: pd.DataFrame, episode: dict, rng: np.random.Generator) -> None:
    """A gradual problem grows from 0 to full size, a sudden one is full at once; then the optional failure."""
    timestamps = device["timestamp"]
    failure_start = episode["end"] if pd.isna(episode["failure_start"]) else episode["failure_start"]

    in_problem = (timestamps >= episode["degradation_start"]) & (timestamps < failure_start)
    if episode["sudden"]:
        progress = np.ones(int(in_problem.sum()))
    else:
        progress = ((timestamps[in_problem] - episode["degradation_start"]) / (failure_start - episode["degradation_start"])).to_numpy()
    _disturb(
        device,
        in_problem,
        delay=progress * episode["delay_ms"],
        jitter=progress * episode["jitter_ms"],
        loss=progress * episode["max_loss"],
        rng=rng,
    )
    device.loc[in_problem, "label"] = episode["phase_label"]

    in_failure = (timestamps >= failure_start) & (timestamps < episode["end"])
    n_failed = int(in_failure.sum())
    _disturb(
        device,
        in_failure,
        delay=np.full(n_failed, episode["failure_delay_ms"]),
        jitter=np.full(n_failed, episode["failure_jitter_ms"]),
        loss=np.full(n_failed, episode["failure_loss"]),
        rng=rng,
    )
    device.loc[in_failure, "label"] = "failure"


def _disturb(device, mask, delay, jitter, loss, rng) -> None:
    n = int(mask.sum())
    extra = delay + np.abs(rng.normal(0.0, 1.0, n)) * jitter
    lost = rng.random(n) < loss
    rtt = device.loc[mask, "ping_ms"].to_numpy() + extra
    device.loc[mask, "ping_ms"] = np.where(lost, np.nan, np.round(rtt, 3))
    device.loc[mask, "success"] = np.where(lost, 0, device.loc[mask, "success"].to_numpy())
