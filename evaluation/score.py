#!/usr/bin/env python3
"""Score both models as PROTOCOL.md describes, from results/search.json and the raw answers.

    python3 -I evaluation/score.py

Writes results/scores.json and prints a summary.
"""
import argparse
import json
import pathlib
import random
import re

ROOT = pathlib.Path(__file__).resolve().parent
MODELS = ("qwen", "rekognition")
MIN_SCENE_POSITIVES = 5
REPLICATES = 10_000
USD_PER_1000_REKOGNITION = 1.00  # list price, first tier


def whole_words(terms, labels):
    pattern = re.compile(r"\b(?:" + "|".join(re.escape(t) for t in terms) + r")\b", re.IGNORECASE)
    return any(pattern.search(label) for label in labels)


def answers(config, sample, scene_labels):
    """For each query: the files that should be found, and those that count neither way."""
    truth = {}
    for q in config["object_queries"] + config["absent_queries"]:
        truth[q] = ({e["file"] for e in sample if q in e["positive"]},
                    {e["file"] for e in sample if q in e["ignore"]})
    for q in config["scene_queries"]:
        truth[q] = ({f for f, scenes in scene_labels.items() if q in scenes}, set())
    return truth


def retrieved(variant, query, data, synonyms):
    if variant == "as_searched":
        return set(data["hits"][query])
    # "whole_word" is the proposed search fix (a plural still matches); "synonyms" shows what the model saw.
    terms = [query, query + "s", query + "es"] if variant == "whole_word" else synonyms[query]
    return {f for f, labels in data["labels"].items() if whole_words(terms, labels)}


def mean(values):
    values = [v for v in values if v is not None]
    return sum(values) / len(values) if values else None


def ratio(part, whole):
    return part / whole if whole else None


def summarise(truth, found, queries):
    rows = {}
    for q in queries:
        positives, ignored = truth[q]
        returned = found[q] - ignored
        tp = len(returned & positives)
        precision, recall = ratio(tp, len(returned)), ratio(tp, len(positives))
        f1 = ratio(2 * tp, len(returned) + len(positives))
        rows[q] = {"positives": len(positives), "returned": len(returned), "correct": tp,
                   "precision": precision, "recall": recall, "f1": f1}
    total = {k: sum(r[k] for r in rows.values()) for k in ("positives", "returned", "correct")}
    return {
        "macro": {m: mean(r[m] for r in rows.values()) for m in ("precision", "recall", "f1")},
        "micro": {"precision": ratio(total["correct"], total["returned"]),
                  "recall": ratio(total["correct"], total["positives"]),
                  "f1": ratio(2 * total["correct"], total["returned"] + total["positives"])},
        "queries_with_no_results": sum(not r["returned"] for r in rows.values()),
        "per_query": rows,
    }


def bootstrap(truth, found, queries, files, seed):
    """95% intervals for each model's macro recall and for Rekognition minus Qwen, resampling images."""
    index = {f: i for i, f in enumerate(files)}
    positives = [[index[f] for f in truth[q][0]] for q in queries]
    hits = {m: [[index[f] for f in truth[q][0] & found[m][q]] for q in queries] for m in MODELS}
    rng = random.Random(seed)
    draws = {m: [] for m in MODELS}
    difference = []
    for _ in range(REPLICATES):
        weight = [0] * len(files)
        for _ in files:
            weight[rng.randrange(len(files))] += 1
        totals = [sum(weight[i] for i in p) for p in positives]
        if not any(totals):  # no query has a positive image in this resample (only possible in tiny sets)
            continue
        for m in MODELS:
            draws[m].append(mean(ratio(sum(weight[i] for i in h), t) for h, t in zip(hits[m], totals)))
        difference.append(draws["rekognition"][-1] - draws["qwen"][-1])

    def interval(values):
        values = sorted(values)
        return [values[int(0.025 * len(values))], values[int(0.975 * len(values)) - 1]]

    return {**{m: interval(draws[m]) for m in MODELS}, "difference": interval(difference)}


def decision(interval):
    low, high = (100 * v for v in interval)
    if high < 10:
        return "Local stays the default; cloud is documented as the accuracy upgrade."
    if low > 10:
        return "Local stays the default, and the README states the gap plainly."
    return "Inconclusive: the interval includes 10 points."


def runs(path, model):
    records = [json.loads(line) for line in path.read_text().splitlines()]
    seconds = sorted(r["seconds"] for r in records)
    stats = {"images": len(records), "failed": sum(not r["ok"] for r in records),
             "median_seconds": seconds[len(seconds) // 2],
             "p95_seconds": seconds[max(0, -(-95 * len(seconds) // 100) - 1)]}
    if model == "qwen":
        pieces = [[p.strip().lower() for p in re.split(r"[,\n]", r.get("response", "")) if p.strip()]
                  for r in records if r["ok"]]
        stats["answers_with_repeats"] = ratio(sum(len(p) != len(set(p)) for p in pieces), len(pieces))
        stats["answers_cut_at_limit"] = sum(r.get("done_reason") == "length" for r in records)
        stats["usd_per_1000_images"] = 0.0
    else:
        stats["answers_with_repeats"] = 0.0
        stats["usd_per_1000_images"] = USD_PER_1000_REKOGNITION
        stats["model_versions"] = sorted({r["model_version"] for r in records if r.get("model_version")})
    return stats


def score(config, sample, scene_labels, synonyms, search):
    truth = answers(config, sample, scene_labels)
    files = [e["file"] for e in sample]
    for m in MODELS:
        if set(search[m]["labels"]) != set(files):
            raise SystemExit(f"{m} does not have exactly one answer for every sampled image")
    scenes = [q for q in config["scene_queries"] if len(truth[q][0]) >= MIN_SCENE_POSITIVES]
    queries = config["object_queries"] + scenes
    report = {"queries_averaged": queries,
              "scenes_left_out": [q for q in config["scene_queries"] if q not in scenes], "variants": {}}
    for variant in ("as_searched", "synonyms", "whole_word"):
        every = queries + config["absent_queries"] + report["scenes_left_out"]
        found = {m: {q: retrieved(variant, q, search[m], synonyms) for q in every} for m in MODELS}
        result = {m: summarise(truth, found[m], queries) for m in MODELS}
        result["recall_interval"] = bootstrap(truth, found, queries, files, config["seed"])
        result["absent_false_positives"] = {m: {q: len(found[m][q] - truth[q][1])
                                                for q in config["absent_queries"]} for m in MODELS}
        result["left_out_scenes"] = {m: summarise(truth, found[m], report["scenes_left_out"])["per_query"]
                                     for m in MODELS}
        report["variants"][variant] = result
    report["decision"] = decision(report["variants"]["as_searched"]["recall_interval"]["difference"])
    return report


def main():
    args = argparse.ArgumentParser()
    args.add_argument("--results", default=str(ROOT / "results"))
    results = pathlib.Path(args.parse_args().results)
    load = lambda name: json.loads((ROOT / name).read_text())
    report = score(load("queries.json"), load("sample.json"), load("scene_labels.json"), load("synonyms.json"),
                   json.loads((results / "search.json").read_text()))
    report["runs"] = {m: runs(results / f"{m}.jsonl", m) for m in MODELS}
    (results / "scores.json").write_text(json.dumps(report, indent=1) + "\n")

    show = lambda v: " n/a" if v is None else f"{100 * v:5.1f}"
    for variant, result in report["variants"].items():
        print(f"\n{variant}")
        for m in MODELS:
            line = "  ".join(f"{kind} P {show(result[m][kind]['precision'])} R {show(result[m][kind]['recall'])} "
                             f"F1 {show(result[m][kind]['f1'])}" for kind in ("macro", "micro"))
            print(f"  {m:12s} {line}")
        low, high = result["recall_interval"]["difference"]
        print(f"  Rekognition minus Qwen, macro recall: {100 * low:.1f} to {100 * high:.1f} points")
    print("\nDecision:", report["decision"])
    for m, stats in report["runs"].items():
        print(m, stats)


if __name__ == "__main__":
    main()
