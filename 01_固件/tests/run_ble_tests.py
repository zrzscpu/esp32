"""Run the real ConfigBluetooth reconnect state machine with a fake BLE stack."""
from pathlib import Path
import shutil
import subprocess
import tempfile

tests = Path(__file__).resolve().parent
compiler = shutil.which("g++")
if not compiler:
    raise SystemExit("g++ is required")
with tempfile.TemporaryDirectory(prefix="ble-reconnect-tests-") as directory:
    tmp = Path(directory)
    for header in ("BLEDevice.h", "BLEServer.h", "BLEUtils.h", "BLE2902.h"):
        (tmp / header).write_text("#pragma once\n")
    binary = tmp / "ble_test.exe"
    subprocess.run([compiler, "-std=c++17", "-Wall", "-Wextra", "-Werror", "-Wno-sign-compare", "-static",
                    "-I", str(tmp), "-I", str(tests / "stubs"),
                    "-I", str(tests.parent / "板2_触摸板"),
                    str(tests / "ble_reconnect_test.cpp"), "-o", str(binary)], check=True)
    subprocess.run([str(binary)], check=True, timeout=10)
