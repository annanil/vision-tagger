#!/usr/bin/env python3
"""Tag every sampled image with Qwen3-VL, as the app does, and save the raw answers.

    python3 -I evaluation/run_qwen.py

Writes results/qwen.jsonl. Rerunning continues where it stopped; a failed image stays a failure, as the protocol
allows one run each. The address is Docker's Ollama: on this Mac 127.0.0.1:11434 is a different, native one.
"""
import argparse
import base64
import hashlib
import json
import pathlib
import time
import urllib.request

ROOT = pathlib.Path(__file__).resolve().parent
MODEL = "qwen3-vl:4b-instruct"
DIGEST = "84f7ed8042fa"
# Must match OllamaVisionService.
PROMPT = ("List all objects, scenes, people, and activities visible in this image. "
          "Respond with only a comma-separated list of short phrases, nothing else.")
OPTIONS = {"num_predict": 256, "temperature": 0.2, "repeat_penalty": 1.1}
TIMEOUT_SECONDS = 300


def call(base, path, body=None, timeout=30):
    request = urllib.request.Request(base + path, None if body is None else json.dumps(body).encode(),
                                     {"Content-Type": "application/json"})
    with urllib.request.urlopen(request, timeout=timeout) as response:
        return json.load(response)


def main():
    args = argparse.ArgumentParser()
    args.add_argument("--base-url", default="http://[::1]:11434")
    args.add_argument("--images", default=str(ROOT / "data" / "images"))
    args.add_argument("--sample", default=str(ROOT / "sample.json"))
    args.add_argument("--out", default=str(ROOT / "results"))
    args = args.parse_args()

    models = {m["name"]: m["digest"] for m in call(args.base_url, "/api/tags")["models"]}
    if not models.get(MODEL, "").removeprefix("sha256:").startswith(DIGEST):
        raise SystemExit(f"{MODEL} with digest {DIGEST} is not at {args.base_url}")

    out = pathlib.Path(args.out)
    out.mkdir(parents=True, exist_ok=True)
    results = out / "qwen.jsonl"
    done = set()
    if results.exists():
        done = {json.loads(line)["file"] for line in results.read_text().splitlines()}
    (out / "qwen_config.json").write_text(json.dumps({
        "model": MODEL, "digest": DIGEST, "ollama": call(args.base_url, "/api/version")["version"],
        "prompt": PROMPT, "options": OPTIONS, "timeout_seconds": TIMEOUT_SECONDS}, indent=1) + "\n")

    sample = json.loads(pathlib.Path(args.sample).read_text())
    for number, entry in enumerate(sample, 1):
        name = entry["file"]
        if name in done:
            continue
        content = (pathlib.Path(args.images) / name).read_bytes()
        if hashlib.sha256(content).hexdigest() != entry["sha256"]:
            raise SystemExit(f"{name} does not match its checksum")
        record = {"file": name}
        started = time.monotonic()
        try:
            answer = call(args.base_url, "/api/generate", {
                "model": MODEL, "prompt": PROMPT, "images": [base64.b64encode(content).decode()],
                "stream": False, "options": OPTIONS}, TIMEOUT_SECONDS)
            record.update(ok=True, response=answer["response"], done_reason=answer.get("done_reason"),
                          tokens=answer.get("eval_count"), load_seconds=answer.get("load_duration", 0) / 1e9)
        except Exception as error:  # a timeout or server error is a result: the image gets no labels
            record.update(ok=False, error=str(error))
        record["seconds"] = round(time.monotonic() - started, 2)
        with results.open("a") as file:
            file.write(json.dumps(record) + "\n")
        print(f"{number}/{len(sample)} {name} {record['seconds']}s {'ok' if record['ok'] else 'FAILED'}", flush=True)


if __name__ == "__main__":
    main()
