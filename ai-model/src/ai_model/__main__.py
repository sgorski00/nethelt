import argparse
import json
import os

import pandas as pd

from ai_model.api import serve
from ai_model.features import build_windows, device_norms
from ai_model.inference import predict
from ai_model.model import DEFAULT_SENSITIVITY, SENSITIVITIES
from ai_model.training import load_artifact, save_artifact, train


def aggregate_command(args):
    pings = pd.read_csv(args.input)
    windows = build_windows(pings)
    windows.to_csv(args.output, index=False)
    print(f"Saved {len(windows)} windows to {args.output}")


def train_command(args):
    windows = pd.read_csv(args.input, parse_dates=["window_start"])
    artifact = train(windows, version=args.version)
    save_artifact(artifact, args.model)
    print(f"Saved model {artifact.version} for {sorted(artifact.detectors)} to {args.model}")


def norms_command(args):
    history = pd.read_csv(args.history, parse_dates=["window_start"])
    norms = device_norms(history)
    norms.to_csv(args.output, index_label="device_id")
    print(f"Saved norms of {len(norms)} devices to {args.output}")


def predict_command(args):
    artifact = load_artifact(args.model)
    windows = pd.read_csv(args.input)
    norms = {}
    if args.norms:
        norms = pd.read_csv(args.norms, index_col="device_id").to_dict(orient="index")
    results = predict(artifact, windows.to_dict(orient="records"), norms, args.sensitivity)
    pd.DataFrame(results).to_csv(args.output, index=False)
    anomalies = sum(1 for result in results if result["anomaly"])
    print(f"Scored {len(results)} windows, {anomalies} anomalies, saved to {args.output}")


def info_command(args):
    artifact = load_artifact(args.model)
    info = {
        "version": artifact.version,
        "trained_at": artifact.trained_at,
        "features": artifact.features,
        "device_types": {
            device_type: {
                sensitivity: {
                    "threshold": round(detector.thresholds[sensitivity], 4),
                    "consecutive_windows": detector.consecutive_windows(sensitivity),
                }
                for sensitivity in SENSITIVITIES
            }
            for device_type, detector in artifact.detectors.items()
        },
    }
    print(json.dumps(info, indent=2))


def serve_command(args):
    api_key = os.environ.get("API_KEY")
    if not api_key:
        raise SystemExit("Set the API_KEY environment variable")
    serve(load_artifact(args.model), api_key, args.port)


def main():
    parser = argparse.ArgumentParser(prog="ai_model", description="NetHelt ping anomaly detection")
    commands = parser.add_subparsers(dest="command", required=True)

    aggregate = commands.add_parser("aggregate", help="Aggregate raw pings into 1-minute windows")
    aggregate.add_argument("--input", required=True, help="CSV with raw pings")
    aggregate.add_argument("--output", required=True, help="CSV with windows")

    training = commands.add_parser("train", help="Train the model on windows of normal traffic")
    training.add_argument("--input", required=True, help="CSV with windows of normal traffic, best from many networks")
    training.add_argument("--model", required=True, help="Path of the model file (.joblib)")
    training.add_argument("--version", help="Model version, current UTC time by default")

    norm = commands.add_parser("norms", help="Compute the norm of every device from its earlier windows")
    norm.add_argument("--history", required=True, help="CSV with earlier windows of the devices")
    norm.add_argument("--output", required=True, help="CSV with one norm per device")

    prediction = commands.add_parser("predict", help="Score windows with a trained model")
    prediction.add_argument("--input", required=True, help="CSV with windows to score")
    prediction.add_argument("--norms", help="CSV with device norms (from the norms command); without it only the rules work")
    prediction.add_argument("--sensitivity", choices=SENSITIVITIES, default=DEFAULT_SENSITIVITY)
    prediction.add_argument("--model", required=True, help="Path of the model file (.joblib)")
    prediction.add_argument("--output", required=True, help="CSV with scores")

    info = commands.add_parser("info", help="Show version and thresholds of a trained model")
    info.add_argument("--model", required=True, help="Path of the model file (.joblib)")

    server = commands.add_parser("serve", help="Run the HTTP API locally, the same as on AWS Lambda (key in API_KEY)")
    server.add_argument("--model", required=True, help="Path of the model file (.joblib)")
    server.add_argument("--port", type=int, default=8000)

    args = parser.parse_args()
    if args.command == "aggregate":
        aggregate_command(args)
    elif args.command == "train":
        train_command(args)
    elif args.command == "norms":
        norms_command(args)
    elif args.command == "predict":
        predict_command(args)
    elif args.command == "info":
        info_command(args)
    elif args.command == "serve":
        serve_command(args)


if __name__ == "__main__":
    main()
