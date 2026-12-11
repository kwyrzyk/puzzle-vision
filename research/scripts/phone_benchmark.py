"""Time TFLite models on a phone with benchmark_model of LiteRT (TFLite).

Models: models/tflite/*.tflite by default (the YOLO models of notebook 3.6, section *Export for
the phone*); with --models models/tflite-ocr --suffix -ocr the OCR models of notebook 3.4
(converted by scripts/ocr_to_tflite.py). Configurations:
CPU (XNNPACK) with 1 and 4 threads for every precision, the GPU delegate for float32 (it
computes in half precision itself). NNAPI is left out: deprecated since Android 15 and its
speed depends on the drivers of the vendor. Each configuration runs after a pause, so the phone
cools down between runs; keep the phone idle, screen on, not charging-hot.

The result goes to data/interim/phone-benchmark/<phone model><suffix>.csv: times in ms (first
inference, mean, std, min of the timed runs; init: loading and, on the GPU,
compiling the kernels) and whether the GPU delegate took the whole graph.

Usage (phone connected with USB debugging; from WSL the Windows adb works):
    uv run python scripts/phone_benchmark.py --adb adb.exe
    uv run python scripts/phone_benchmark.py --adb adb.exe --runs 20 --pause 5  # quick
    uv run python scripts/phone_benchmark.py --adb adb.exe --models models/tflite-ocr \
        --suffix -ocr --glob "*_float32.tflite" --configs "CPU 4,GPU" --runs 20 --warmup 3
"""

import argparse
import csv
from pathlib import Path
import re
import shutil
import subprocess
import time
import urllib.request

_ROOT = Path(__file__).resolve().parents[1]
_MODELS = _ROOT / "models" / "tflite"
_OUT = _ROOT / "data" / "interim" / "phone-benchmark"
_BINARY_URL = (
    "https://storage.googleapis.com/tensorflow-nightly-public/prod/tensorflow/release/lite/"
    "tools/nightly/latest/android_aarch64_benchmark_model"
)
_REMOTE = "/data/local/tmp/puzzle-vision"
_TIMES = re.compile(
    r"count=(\d+) first=(\d+) curr=\d+ min=(\d+) max=(\d+) avg=([\d.e+]+) std=(\d+)"
)
_INIT = re.compile(r"Inference timings in us: Init: (\d+)")
_DELEGATED = re.compile(r"partially executed|completely executed|delegate kernels")


def _configurations(models, configs):
    for model in models:
        precision = model.stem.rsplit("_", 1)[1]
        for threads in (1, 4):
            if f"CPU {threads}" in configs:
                yield model, f"CPU {threads}", [f"--num_threads={threads}"]
        if precision == "float32" and "GPU" in configs:
            yield model, "GPU", ["--use_gpu=true"]


class _Adb:
    def __init__(self, adb):
        self.adb = adb
        self.windows = adb.endswith(".exe")  # Windows adb from WSL: local paths in Windows form

    def __call__(self, *args, check=True):
        result = subprocess.run([self.adb, *args], capture_output=True, text=True, check=False)
        if check and result.returncode != 0:
            raise RuntimeError(f"adb {' '.join(args)}: {result.stdout}{result.stderr}")
        return result.stdout + result.stderr

    def push(self, local, remote):
        if self.windows:  # stage in the Windows temp dir: adb.exe cannot read WSL paths
            temp = subprocess.run(
                ["cmd.exe", "/c", "echo %TEMP%"], capture_output=True, text=True, check=True
            ).stdout.strip()
            stage = Path(subprocess.check_output(["wslpath", "-u", temp], text=True).strip())
            stage = stage / "puzzle-vision-benchmark"
            stage.mkdir(exist_ok=True)
            shutil.copy(local, stage / local.name)
            local = subprocess.check_output(["wslpath", "-w", stage / local.name], text=True)
        self("push", str(local).strip(), remote)


def _device(adb):
    def prop(name):
        return adb("shell", "getprop", name).strip()

    return {
        "phone": prop("ro.product.model"),
        "soc": prop("ro.soc.model") or prop("ro.board.platform"),
        "android": prop("ro.build.version.release"),
    }


def main():
    parser = argparse.ArgumentParser(
        description="Time the YOLO models on a phone (benchmark_model)."
    )
    parser.add_argument("--adb", default="adb", help="adb executable (from WSL: adb.exe)")
    parser.add_argument("--runs", type=int, default=50, help="timed runs per configuration")
    parser.add_argument("--warmup", type=int, default=10, help="warm-up runs")
    parser.add_argument("--pause", type=float, default=20, help="seconds between configurations")
    parser.add_argument(
        "--models", type=Path, default=_MODELS, help="folder of the .tflite models"
    )
    parser.add_argument("--glob", default="*.tflite", help="models of the folder to time")
    parser.add_argument(
        "--configs", default="CPU 1,CPU 4,GPU", help="configurations, comma separated"
    )
    parser.add_argument("--suffix", default="", help="added to the name of the result file")
    args = parser.parse_args()

    folder = args.models if args.models.is_absolute() else _ROOT / args.models
    models = sorted(folder.glob(args.glob))
    if not models:
        raise SystemExit(
            f"no models {args.glob} in {folder}: 3.6 *Export for the phone* (YOLO) or "
            "scripts/ocr_to_tflite.py (OCR)"
        )
    configs = {c.strip() for c in args.configs.split(",")}
    adb = _Adb(args.adb)
    devices = [line for line in adb("devices").splitlines()[1:] if line.strip()]
    if len(devices) != 1 or not devices[0].endswith("device"):
        raise SystemExit(f"need exactly one authorized device, adb devices: {devices}")
    device = _device(adb)
    print(device)

    binary = _OUT / "android_aarch64_benchmark_model"
    if not binary.exists():
        _OUT.mkdir(parents=True, exist_ok=True)
        urllib.request.urlretrieve(_BINARY_URL, binary)
    adb("shell", "mkdir", "-p", _REMOTE)
    adb.push(binary, f"{_REMOTE}/benchmark_model")
    adb("shell", "chmod", "+x", f"{_REMOTE}/benchmark_model")
    for model in models:
        adb.push(model, f"{_REMOTE}/{model.name}")

    rows = []
    for model, config, flags in _configurations(models, configs):
        time.sleep(args.pause)
        log = adb(
            "shell", f"{_REMOTE}/benchmark_model", f"--graph={_REMOTE}/{model.name}",
            f"--num_runs={args.runs}", f"--warmup_runs={args.warmup}", "--min_secs=0", *flags,
            check=False,
        )  # fmt: skip
        times = _TIMES.findall(log)
        if not times:
            print(f"{model.name}, {config}: failed\n{log[-1500:]}")
            rows.append(device | {"model": model.stem, "config": config, "error": log[-300:]})
            continue
        count, first, low, _, mean, std = times[-1]  # the last: the timed runs, not warm-up
        delegated = _DELEGATED.search(log)
        init = _INIT.search(log)  # the GPU delegate compiles its kernels here (minutes on Mali)
        row = device | {
            "model": model.stem.rsplit("_", 1)[0],
            "precision": model.stem.rsplit("_", 1)[1],
            "config": config,
            "runs": int(count),
            "init ms": int(init.group(1)) / 1000 if init else None,
            "first ms": int(first) / 1000,
            "mean ms": round(float(mean) / 1000, 3),
            "std ms": int(std) / 1000,
            "min ms": int(low) / 1000,
            "gpu": delegated.group(0) if delegated and config == "GPU" else "",
        }
        print(row)
        rows.append(row)

    out = _OUT / f"{device['phone']}{args.suffix}.csv"
    fields = list(dict.fromkeys(key for row in rows for key in row))
    with out.open("w", newline="") as f:
        writer = csv.DictWriter(f, fields)
        writer.writeheader()
        writer.writerows(rows)
    print(out)


if __name__ == "__main__":
    main()
