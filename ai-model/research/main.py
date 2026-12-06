import argparse
from pathlib import Path

import pandas as pd

import compare_methods
import evaluation
import networks
import plot_episode
import tune_model

GENERATED_DIR = Path(__file__).resolve().parent / "input" / "generated"


def export_data(all_networks: dict):
    training = pd.concat([network.train for network in all_networks.values()], ignore_index=True)
    training.drop(columns=["label"]).to_csv(GENERATED_DIR / "training_windows.csv", index=False)

    seed = evaluation.TEST_SEEDS[0]
    labelled = pd.concat([network.scenarios[seed][0] for network in all_networks.values()], ignore_index=True)
    labelled.rename(columns={"kind": "problem_kind"}).to_csv(GENERATED_DIR / "labelled_windows.csv", index=False)
    print("Saved training_windows.csv and labelled_windows.csv in", GENERATED_DIR)


def check_scores(scores_path: str):
    labels = pd.read_csv(GENERATED_DIR / "labelled_windows.csv", parse_dates=["window_start"])
    scores = pd.read_csv(scores_path, parse_dates=["window_start"])
    both = labels.merge(scores, on=["device_id", "window_start"]).sort_values(["device_id", "window_start"])
    both = both.reset_index(drop=True)
    alarms = both["anomaly"].to_numpy(dtype=bool)

    print("Minutes by label (rows) and model answer (columns):")
    print(pd.crosstab(both["label"], both["anomaly"]))
    print()
    print("Baseline status:", both["baseline_status"].value_counts().to_dict())
    print(f"False alarms per device per day: {evaluation.false_events_per_day(both, alarms):.2f}")
    print()
    problems = both[both["episode"] >= 0].groupby(["device_id", "episode", "problem_kind"])["anomaly"].any()
    print("Share of problems with at least one alert, by kind:")
    print(problems.groupby("problem_kind").mean().round(2).to_string())


def main():
    parser = argparse.ArgumentParser(description="NetHelt AI model research")
    parser.add_argument("--export", action="store_true", help="Create data to train and check the model by hand")
    parser.add_argument("--check", metavar="SCORES_CSV", help="Compare scores from `ai_model predict` with the labels")
    parser.add_argument("--compare", action="store_true", help="Compare approaches on all network profiles")
    parser.add_argument("--tune", action="store_true", help="Tune the production model and check it on unseen networks")
    parser.add_argument("--plot", action="store_true", help="Draw an example problem and the model's answer")
    args = parser.parse_args()

    if args.export or args.compare or args.tune or args.plot:
        all_networks = networks.build_networks()
        if args.export:
            GENERATED_DIR.mkdir(parents=True, exist_ok=True)
            export_data(all_networks)
        if args.compare:
            compare_methods.main(all_networks)
        if args.tune:
            tune_model.main(all_networks)
        if args.plot:
            plot_episode.main(all_networks)
    if args.check:
        check_scores(args.check)


if __name__ == "__main__":
    main()
