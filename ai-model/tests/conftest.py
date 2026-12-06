import pandas as pd
import pytest

from ai_model.training import train
from factories import DEVICE_TYPES, normal_windows


@pytest.fixture(scope="module")
def artifact():
    # two networks with very different response times for every device type
    networks = [
        normal_windows(f"{device_type}-{rtt}", device_type, rtt, seed=i)
        for i, (device_type, rtt) in enumerate((t, r) for t in DEVICE_TYPES for r in (2.0, 60.0))
    ]
    return train(pd.concat(networks, ignore_index=True), version="test-1")
