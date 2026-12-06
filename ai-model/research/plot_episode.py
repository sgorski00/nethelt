"""Draws one added problem and the answer of the production model, for the thesis."""

from pathlib import Path

import matplotlib

matplotlib.use("Agg")
import matplotlib.pyplot as plt
import pandas as pd

import evaluation
from ai_model.features import device_norms
from ai_model.model import DEFAULT_SENSITIVITY, LEARNING_MINUTES
from ai_model.training import train
from tune_model import production_alarms, with_norm_features

OUTPUT_PATH = Path(__file__).resolve().parent / "output" / "episode-example.png"
NETWORK = "LAN_STABLE"
MINUTES_AROUND = 15


def main(networks: dict):
    tested = networks[NETWORK]
    others = [n for name, n in networks.items() if name != NETWORK]
    artifact = train(pd.concat([n.train for n in others], ignore_index=True))
    detector = artifact.detectors["NETWORK_DEVICE"]

    norms = device_norms(tested.train)
    norms["history_minutes"] = LEARNING_MINUTES
    windows, episodes = tested.scenarios[evaluation.TEST_SEEDS[0]]
    windows = with_norm_features(windows, norms)
    windows = windows[windows["device_type"] == "NETWORK_DEVICE"].reset_index(drop=True)
    windows["score"] = detector.score(windows)
    windows["alarm"] = production_alarms(artifact, windows, DEFAULT_SENSITIVITY)

    episode = longest_warned_slow_episode(episodes, windows)
    shown = windows[
        (windows["device_id"] == episode["device_id"])
        & (windows["window_start"] >= episode["degradation_start"] - pd.Timedelta(minutes=MINUTES_AROUND))
        & (windows["window_start"] < episode["end"] + pd.Timedelta(minutes=5))
    ]
    draw(shown, episode, detector.thresholds[DEFAULT_SENSITIVITY])


def longest_warned_slow_episode(episodes: pd.DataFrame, windows: pd.DataFrame) -> pd.Series:
    """A gradual problem that ended with a failure and got an alarm before it."""
    candidates = episodes[
        episodes["device_id"].isin(windows["device_id"])
        & episodes["kind"].isin(["latency", "mixed"])
        & episodes["failure_start"].notna()
    ]
    warned = []
    for _, episode in candidates.iterrows():
        alarm_times = windows.loc[windows["alarm"] & (windows["device_id"] == episode["device_id"]), "window_start"]
        if ((alarm_times >= episode["degradation_start"]) & (alarm_times < episode["failure_start"])).any():
            warned.append(episode)
    return max(warned, key=lambda e: e["failure_start"] - e["degradation_start"])


def draw(windows: pd.DataFrame, episode: pd.Series, threshold: float):
    minutes = windows["window_start"]
    fig, (ping, loss, score) = plt.subplots(3, 1, figsize=(10, 7), sharex=True)

    ping.plot(minutes, windows["ping_avg_1m"], color="tab:blue")
    ping.set_ylabel("średni ping [ms]")
    loss.bar(minutes, windows["packet_loss_1m"] * 100, width=1 / (24 * 60), color="tab:orange")
    loss.set_ylabel("utracone pakiety [%]")
    score.plot(minutes, windows["score"], color="tab:gray", label="wynik anomalii")
    score.axhline(threshold, color="tab:red", linestyle="--", label="próg (MEDIUM)")
    alarms = windows[windows["alarm"]]
    score.scatter(alarms["window_start"], alarms["score"], color="tab:red", zorder=3, label="alarm")
    score.set_ylabel("wynik")
    score.set_ylim(0.3, 1.02)
    score.legend(loc="upper left")

    for axis in (ping, loss, score):
        axis.axvspan(episode["degradation_start"], episode["failure_start"], color="gold", alpha=0.25)
        axis.axvspan(episode["failure_start"], episode["end"], color="red", alpha=0.15)
    ping.text(episode["degradation_start"], ping.get_ylim()[1] * 0.9, " degradacja")
    ping.text(episode["failure_start"], ping.get_ylim()[1] * 0.9, " awaria")
    score.xaxis.set_major_formatter(matplotlib.dates.DateFormatter("%H:%M"))
    score.set_xlabel("godzina")

    fig.tight_layout()
    OUTPUT_PATH.parent.mkdir(parents=True, exist_ok=True)
    fig.savefig(OUTPUT_PATH, dpi=150)
    print("Saved", OUTPUT_PATH)
    first_alarm = windows.loc[windows["alarm"] & (minutes >= episode["degradation_start"]), "window_start"].min()
    print("degradation", episode["degradation_start"], "failure", episode["failure_start"], "end", episode["end"],
          "first alarm", first_alarm, "kind", episode["kind"])
