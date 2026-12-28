#!/usr/bin/env python3
"""Build data/review.html, a grid for checking scene_labels.json one scene at a time.

Run from anywhere: python3 -I evaluation/review.py
"""
import json
import pathlib

ROOT = pathlib.Path(__file__).resolve().parent


def main():
    scenes = json.loads((ROOT / "queries.json").read_text())["scene_queries"]
    labels = json.loads((ROOT / "scene_labels.json").read_text())
    # Scenes with the most ticks first: those are the ones that count toward the averages.
    order = sorted(scenes, key=lambda n: -sum(n in v for v in labels.values()))
    page = (ROOT / "review_template.html").read_text()
    for marker, value in (("__LABELS__", labels), ("__SCENES__", {n: scenes[n] for n in order})):
        page = page.replace(marker, json.dumps(value))
    (ROOT / "data" / "review.html").write_text(page)


if __name__ == "__main__":
    main()
