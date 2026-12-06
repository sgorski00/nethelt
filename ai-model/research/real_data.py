from pathlib import Path

import pandas as pd

REAL_DATA_DIR = Path(__file__).resolve().parent / "input" / "real_data"
SUCCESS_STATUS = "Udany"

# (file, sheet) -> (device_id, device_type)
SOURCES = {
    ("infrastructure.xlsx", "Switch"): ("switch", "NETWORK_DEVICE"),
    ("infrastructure.xlsx", "Macierz"): ("storage", "NETWORK_DEVICE"),
    ("infrastructure.xlsx", "Router"): ("router", "NETWORK_DEVICE"),
    ("infrastructure.xlsx", "AP"): ("access_point", "NETWORK_DEVICE"),
    ("lan_client.xlsx", "serwer"): ("server", "LAN_CLIENT"),
    ("lan_client.xlsx", "iot"): ("iot", "LAN_CLIENT"),
    ("client_wifi.xlsx", "Arkusz1"): ("wifi_laptop", "WIFI_CLIENT"),
}


def load_raw_pings() -> pd.DataFrame:
    frames = [_load_sheet(file, sheet, *device) for (file, sheet), device in SOURCES.items()]
    return pd.concat(frames, ignore_index=True)


def _load_sheet(file: str, sheet: str, device_id: str, device_type: str) -> pd.DataFrame:
    df = pd.read_excel(REAL_DATA_DIR / file, sheet_name=sheet)
    success = (df["status"] == SUCCESS_STATUS).astype(int)
    return pd.DataFrame(
        {
            "device_id": device_id,
            "device_type": device_type,
            "timestamp": pd.to_datetime(df["data"]),
            "ping_ms": df["ping"].where(success == 1),
            "success": success,
            "label": "normal",
        }
    )
