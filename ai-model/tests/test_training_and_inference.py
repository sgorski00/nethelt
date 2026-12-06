import numpy as np
import pandas as pd
import pytest

from ai_model.inference import predict
from ai_model.model import LEARNING, LEARNING_MINUTES, NO_BASELINE, READY
from ai_model.training import load_artifact, save_artifact, train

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


@pytest.fixture(scope="module")
def artifact():
    # two networks with very different response times for every device type
    networks = [
        normal_windows(f"{device_type}-{rtt}", device_type, rtt, seed=i)
        for i, (device_type, rtt) in enumerate((t, r) for t in DEVICE_TYPES for r in (2.0, 60.0))
    ]
    return train(pd.concat(networks, ignore_index=True), version="test-1")


def test_training_creates_one_detector_per_device_type(artifact):
    assert sorted(artifact.detectors) == sorted(DEVICE_TYPES)
    assert artifact.version == "test-1"


def test_artifact_survives_saving_and_loading(artifact, tmp_path):
    path = tmp_path / "model.joblib"
    save_artifact(artifact, path)

    loaded = load_artifact(path)

    assert loaded.detectors["LAN_CLIENT"].thresholds == artifact.detectors["LAN_CLIENT"].thresholds


@pytest.mark.parametrize("typical_rtt", [3.0, 120.0])
def test_normal_traffic_is_normal_whatever_the_network_speed(artifact, typical_rtt):
    results = predict(artifact, [window(m, typical_rtt) for m in range(6)], {"router": norm(typical_rtt)})

    assert not any(r["anomaly"] for r in results)
    assert all(r["baseline_status"] == READY for r in results)


def test_slower_than_usual_device_is_an_anomaly_after_a_few_windows(artifact):
    windows = [window(m, 5.0 if m < 2 else 50.0) for m in range(8)]

    results = predict(artifact, windows, {"router": norm(5.0)}, sensitivity="HIGH")

    assert not results[0]["anomaly"]
    assert results[-1]["anomaly"]


def test_outage_is_reported_immediately_even_without_a_norm(artifact):
    results = predict(artifact, [window(0, 5.0), window(1, None, n_successful=0)], norms={})

    assert results[0]["baseline_status"] == NO_BASELINE
    assert results[1]["anomaly"]
    assert results[1]["score"] == 1.0


def test_device_with_short_history_is_learning(artifact):
    results = predict(artifact, [window(0, 5.0)], {"router": norm(5.0, history_minutes=60)})

    assert results[0]["baseline_status"] == LEARNING


def test_low_sensitivity_never_alerts_more_than_high(artifact):
    windows = [window(m, 5.0 + m) for m in range(20)]

    low = predict(artifact, windows, {"router": norm(5.0)}, sensitivity="LOW")
    high = predict(artifact, windows, {"router": norm(5.0)}, sensitivity="HIGH")

    assert sum(r["anomaly"] for r in low) <= sum(r["anomaly"] for r in high)


def test_unknown_sensitivity_and_device_type_are_rejected(artifact):
    with pytest.raises(ValueError, match="sensitivity"):
        predict(artifact, [window(0, 5.0)], {}, sensitivity="EXTREME")
    with pytest.raises(ValueError, match="PRINTER"):
        predict(artifact, [window(0, 5.0, device_type="PRINTER")], {})


def test_empty_request_gives_empty_result(artifact):
    assert predict(artifact, [], {}) == []


def test_results_come_in_the_order_of_the_input(artifact):
    windows = [
        window(1, 2.0, device_id="b-router"),
        window(0, 2.0, device_id="a-router"),
        window(0, 5.0, device_id="laptop", device_type="WIFI_CLIENT"),
        window(0, 2.0, device_id="b-router"),
    ]

    results = predict(artifact, windows, {})

    assert [(r["device_id"], r["window_start"][-8:-3]) for r in results] == [
        ("b-router", "10:01"),
        ("a-router", "10:00"),
        ("laptop", "10:00"),
        ("b-router", "10:00"),
    ]
