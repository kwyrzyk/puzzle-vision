"""Convert the ONNX models of PaddleOCR (RapidOCR) of notebook 3.4 to TFLite for the phone.

The models have dynamic input sizes; benchmark_model needs fixed ones, so each model is
converted at a few sizes and notebook 3.4 fits the time on the phone as a line in the size
(detector: pixels of its input; recognizer: width of a 48 px high crop) and applies it to the
sizes of every image of the pipeline. Converted by onnx2tf (float32 and float16 models); the
result goes to models/tflite-ocr/ocr-<model>-<H>x<W>_<precision>.tflite, then:

    uv run python scripts/phone_benchmark.py --adb adb.exe --models models/tflite-ocr \\
        --suffix=-ocr --glob "*_float32.tflite" --configs "CPU 4,GPU" --runs 20 --warmup 3

onnx2tf needs TensorFlow, which has no wheels for Python 3.14: run in a separate environment
(nothing installed in the project), from research/:

    uv run --no-project --python 3.12 --with onnx2tf --with tensorflow --with tf-keras \\
        --with onnx --with onnxruntime --with onnxsim --with onnx-graphsurgeon \\
        --with sng4onnx --with psutil --with ai-edge-litert python scripts/ocr_to_tflite.py

The ONNX models are those RapidOCR downloaded into its package (.venv of research/); a model
missing there is downloaded by running its detector or recognizer once in notebook 3.4.
"""

import argparse
from pathlib import Path
import shutil
import subprocess
import tempfile

_ROOT = Path(__file__).resolve().parents[1]
_OUT = _ROOT / "models" / "tflite-ocr"

# name -> ONNX file of RapidOCR; names are used by notebook 3.4 (PHONE_MODELS)
DETECTORS = {
    "det-v6-small": "PP-OCRv6_det_small.onnx",
    "det-v6-tiny": "PP-OCRv6_det_tiny.onnx",
    "det-v4-mobile": "ch_PP-OCRv4_det_mobile.onnx",
    "det-v5-mobile": "ch_PP-OCRv5_det_mobile.onnx",
}
RECOGNIZERS = {
    "rec-v6-small": "PP-OCRv6_rec_small.onnx",
    "rec-v6-tiny": "PP-OCRv6_rec_tiny.onnx",
    "rec-v5-en": "en_PP-OCRv5_rec_mobile.onnx",
}
# detector inputs (H, W), multiples of 32: a 4:3 photo at 2000 px and two smaller ones
DET_SIZES = [(2016, 1504), (1504, 1120), (992, 736)]
# recognizer inputs: 48 px high crops, RapidOCR pads a crop to at least 320 px
REC_WIDTHS = [320, 640, 1280]


def _onnx_dir():
    found = sorted(_ROOT.glob(".venv/lib/python3.*/site-packages/rapidocr/models"))
    if not found:
        raise SystemExit("no RapidOCR models in .venv of research/: run `uv sync` and 3.4 once")
    return found[-1]


def _convert(onnx, name, shape, out, overwrite):
    stem = f"ocr-{name}-{shape[2]}x{shape[3]}"
    targets = [out / f"{stem}_{precision}.tflite" for precision in ("float32", "float16")]
    if not overwrite and all(t.exists() for t in targets):
        print(f"{stem}: exists")
        return
    with tempfile.TemporaryDirectory() as work:
        # the input name of the PaddleOCR models is x
        command = [
            "onnx2tf",
            "-i",
            str(onnx),
            "-o",
            work,
            "-ois",
            f"x:{','.join(map(str, shape))}",
        ]
        result = subprocess.run(command, capture_output=True, text=True, check=False)
        produced = {p.stem.rsplit("_", 1)[1]: p for p in Path(work).glob("*.tflite")}
        if result.returncode != 0 or not produced:
            print(f"{stem}: failed\n{(result.stdout + result.stderr)[-2000:]}")
            return
        for target in targets:
            precision = target.stem.rsplit("_", 1)[1]
            if precision in produced:
                shutil.copy(produced[precision], target)
    print(f"{stem}: {', '.join(t.name for t in targets if t.exists())}")


def main():
    parser = argparse.ArgumentParser(description="ONNX models of 3.4 -> TFLite (onnx2tf).")
    parser.add_argument("--onnx", type=Path, help="folder of the ONNX models (default: RapidOCR)")
    parser.add_argument("--overwrite", action="store_true", help="convert existing ones again")
    args = parser.parse_args()
    source = args.onnx or _onnx_dir()
    _OUT.mkdir(parents=True, exist_ok=True)
    jobs = [(n, f, (1, 3, h, w)) for n, f in DETECTORS.items() for h, w in DET_SIZES]
    jobs += [(n, f, (1, 3, 48, w)) for n, f in RECOGNIZERS.items() for w in REC_WIDTHS]
    for name, file, shape in jobs:
        onnx = source / file
        if not onnx.exists():
            print(f"{name}: no {onnx}")
            continue
        _convert(onnx, name, shape, _OUT, args.overwrite)


if __name__ == "__main__":
    main()
