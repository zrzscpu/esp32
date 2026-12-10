"""Compile the real input queue/parser with host-only USB and Arduino stubs."""
import argparse
from pathlib import Path
import shutil
import subprocess
import tempfile

parser = argparse.ArgumentParser(description=__doc__)
parser.add_argument("--compiler", default=shutil.which("g++"))
args = parser.parse_args()
if not args.compiler:
    parser.error("pass --compiler with the path to g++")
tests = Path(__file__).resolve().parent
with tempfile.TemporaryDirectory(prefix="input-queue-tests-") as tmp:
    binary = Path(tmp) / "input_queue_test.exe"
    subprocess.run([
        args.compiler, "-std=c++17", "-Wall", "-Wextra", "-Werror", "-Wno-unused-parameter", "-pthread",
        "-static", "-I", str(tests / "stubs"), "-I", str(tests.parent / "板1_输入板"),
        str(tests / "input_queue_test.cpp"), "-o", str(binary),
    ], check=True, timeout=60)
    subprocess.run([str(binary)], check=True, timeout=10)
