#!/usr/bin/env python3
"""Sort every miss by cause, from the saved answers. Run after the evaluation; not part of the protocol.

    python3 -I evaluation/errors.py

A miss is an image that should be found for a query and was not, searching as the app does.
Writes results/errors.json, including every missed (query, file) pair, and prints a summary.
"""
import collections
import json
import pathlib

from_root = pathlib.Path(__file__).resolve().parent

CAUSES = {
    "failed": "the upload failed",
    "other_word": "a listed synonym was saved, but the query word did not match it",
    "dropped": "the answer mentioned it, but the app's label limits dropped it",
    "not_said": "neither the query word nor a listed synonym appears in the answer",
}


def load_scorer():
    # python -I leaves the script's folder off the import path, so load score.py by its path.
    import importlib.util
    spec = importlib.util.spec_from_file_location("score", from_root / "score.py")
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    return module


def cause(record, labels, terms, whole_words):
    if not record["ok"]:
        return "failed"
    if whole_words(terms, labels):
        return "other_word"
    # Only the local model's full text is kept, so only its dropped labels can be seen.
    said = [p for p in record.get("response", "").replace("\n", ",").split(",")
            if not p.strip().lower().startswith("no ")]
    return "dropped" if whole_words(terms, said) else "not_said"


def main():
    score = load_scorer()
    load = lambda name: json.loads((from_root / name).read_text())
    config, sample, synonyms = load("queries.json"), load("sample.json"), load("synonyms.json")
    search, queries = load("results/search.json"), load("results/scores.json")["queries_averaged"]
    truth = score.answers(config, sample, load("scene_labels.json"))
    records = {m: {r["file"]: r for r in map(json.loads, (from_root / f"results/{m}.jsonl").read_text().splitlines())}
               for m in score.MODELS}

    misses, causes = [], {m: collections.Counter() for m in score.MODELS}
    overlap = collections.Counter()
    for query in queries:
        for file in sorted(truth[query][0]):
            found = {m: file in search[m]["hits"][query] for m in score.MODELS}
            overlap[{(True, True): "both", (True, False): "only_qwen",
                     (False, True): "only_rekognition", (False, False): "neither"}[found["qwen"], found["rekognition"]]] += 1
            for model in score.MODELS:
                if not found[model]:
                    why = cause(records[model][file], search[model]["labels"][file], synonyms[query],
                                score.whole_words)
                    causes[model][why] += 1
                    misses.append({"model": model, "query": query, "file": file, "cause": why,
                                   "labels": search[model]["labels"][file]})

    report = {"causes_explained": CAUSES, "overlap": dict(overlap),
              "causes": {m: {c: causes[m][c] for c in CAUSES} for m in score.MODELS}, "misses": misses}

    # Object size: how much of the picture the queried object covers, from the COCO annotations.
    annotations = from_root / "data/annotations/instances_val2017.json"
    if annotations.exists():
        coco = json.loads(annotations.read_text())
        names = {c["id"]: c["name"] for c in coco["categories"]}
        images = {i["id"]: i for i in coco["images"]}
        area = collections.defaultdict(float)
        for a in coco["annotations"]:
            image = images[a["image_id"]]
            area[image["file_name"], names[a["category_id"]]] += a["area"] / (image["width"] * image["height"])
        sizes = (("2-10%", 0.10), ("10-30%", 0.30), ("over 30%", float("inf")))
        by_size = {name: collections.Counter() for name, _ in sizes}
        for query in set(queries) & set(config["object_queries"]):
            for file in truth[query][0]:
                row = by_size[next(name for name, top in sizes if area[file, query] < top)]
                row["positives"] += 1
                for model in score.MODELS:
                    row[model] += file in search[model]["hits"][query]
        report["found_by_object_size"] = {name: dict(row) for name, row in by_size.items()}

        # Did the local answer name the object at all, in any listed wording? Failed uploads are left out.
        unnamed = {(m["query"], m["file"]): m["cause"] for m in misses
                   if m["model"] == "qwen" and m["cause"] in ("failed", "not_said")}
        named = {name: {"answered": 0, "named": 0} for name, _ in sizes}
        for query in config["object_queries"]:
            for file in truth[query][0]:
                why = unnamed.get((query, file))
                if why != "failed":
                    row = named[next(name for name, top in sizes if area[file, query] < top)]
                    row["answered"] += 1
                    row["named"] += why is None
        report["local_named_by_object_size"] = named

    (from_root / "results/errors.json").write_text(json.dumps(report, indent=1) + "\n")
    print(json.dumps({k: v for k, v in report.items() if k != "misses"}, indent=1))
    for model in score.MODELS:
        for why in CAUSES:
            counts = collections.Counter(m["query"] for m in misses if m["model"] == model and m["cause"] == why)
            if counts:
                print(model, why, dict(counts.most_common()))


if __name__ == "__main__":
    main()
