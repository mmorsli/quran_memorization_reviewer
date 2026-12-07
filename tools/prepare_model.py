"""Prepares the FastConformer Quran speech model for the Android app.

Downloads the ONNX export from Hugging Face (the repository is gated: accept its terms
with your account first and pass a token), shrinks it to int8 so the phone download is
about a quarter of the size, checks that it still runs, and writes the files the app
downloads into an output folder.

    HF_TOKEN=... python tools/prepare_model.py out/
"""

import os
import shutil
import sys

import numpy as np
import onnxruntime as ort
from huggingface_hub import hf_hub_download
from onnxruntime.quantization import QuantType, quantize_dynamic

REPO = "Muno459/fastconformer-quran"


def main(out_dir: str) -> None:
    os.makedirs(out_dir, exist_ok=True)
    token = os.environ.get("HF_TOKEN")
    get = lambda name: hf_hub_download(REPO, name, token=token)

    config = get("model_config.yaml")
    print("---- preprocessor settings (the app's FeatureConfig must match) ----")
    in_pre = False
    for line in open(config, encoding="utf-8"):
        if line.startswith("preprocessor:"):
            in_pre = True
        elif in_pre and line and not line[0].isspace():
            break
        if in_pre:
            print(line.rstrip())
    print("--------------------------------------------------------------------")

    fp32 = get("onnx/model.onnx")
    int8 = os.path.join(out_dir, "model.int8.onnx")
    quantize_dynamic(fp32, int8, weight_type=QuantType.QUInt8, op_types_to_quantize=["MatMul", "Gemm"])

    session = ort.InferenceSession(int8, providers=["CPUExecutionProvider"])
    print("inputs:", [(i.name, i.shape, i.type) for i in session.get_inputs()])
    print("outputs:", [(o.name, o.shape, o.type) for o in session.get_outputs()])
    frames = 300
    feeds = {}
    for i in session.get_inputs():
        if len(i.shape) == 3:
            feeds[i.name] = np.random.randn(1, 80, frames).astype(np.float32)
        else:
            feeds[i.name] = np.array([frames], dtype=np.int64)
    out = session.run(None, feeds)[0]
    print("test run output shape:", out.shape)

    shutil.copy(get("tokens.txt"), os.path.join(out_dir, "tokens.txt"))
    shutil.copy(get("LICENSE"), os.path.join(out_dir, "MODEL_LICENSE.txt"))
    for name in sorted(os.listdir(out_dir)):
        print(f"{name}: {os.path.getsize(os.path.join(out_dir, name)) / 1e6:.1f} MB")


if __name__ == "__main__":
    main(sys.argv[1] if len(sys.argv) > 1 else "model-out")
