#!/usr/bin/env python3
"""Choose the evaluation images from COCO val2017, download them and build the labelling page.

Needs data/annotations/instances_val2017.json. Run from anywhere: python3 -I evaluation/sample.py
"""
import collections
import hashlib
import json
import pathlib
import random
import urllib.request

ROOT = pathlib.Path(__file__).resolve().parent
DATA = ROOT / "data"
BASE = "https://s3.amazonaws.com/images.cocodataset.org/val2017/"


def choose(config, coco):
    names = {c["id"]: c["name"] for c in coco["categories"]}
    images = {i["id"]: i for i in coco["images"]}
    area = collections.defaultdict(float)
    for a in coco["annotations"]:
        image = images[a["image_id"]]
        area[a["image_id"], names[a["category_id"]]] += a["area"] / (image["width"] * image["height"])
    present = collections.defaultdict(set)
    for image_id, name in area:
        present[image_id].add(name)

    threshold = config["min_area_fraction"]
    positive = lambda image_id, name: area.get((image_id, name), 0) >= threshold
    pool = [i for i in sorted(images) if not present[i] & set(config["absent_queries"])]
    rng = random.Random(config["seed"])
    rng.shuffle(pool)

    chosen = []
    taken = set()
    # Rarest first, so that common objects are mostly covered by images already chosen.
    for name in sorted(config["object_queries"], key=lambda n: (sum(positive(i, n) for i in pool), n)):
        have = sum(positive(i, name) for i in chosen)
        for i in pool:
            if have >= config["min_positives"]:
                break
            if i not in taken and positive(i, name):
                chosen.append(i)
                taken.add(i)
                have += 1
        assert have >= config["min_positives"], f"not enough images for {name}"
    assert len(chosen) <= config["images"], f"{len(chosen)} images needed; cut queries"
    chosen += [i for i in pool if i not in taken][: config["images"] - len(chosen)]

    return [
        {
            "id": i,
            "file": images[i]["file_name"],
            "positive": sorted(n for n in config["object_queries"] if positive(i, n)),
            "ignore": sorted(n for n in config["object_queries"] if n in present[i] and not positive(i, n)),
        }
        for i in sorted(chosen)
    ]


def main():
    config = json.loads((ROOT / "queries.json").read_text())
    coco = json.loads((DATA / "annotations" / "instances_val2017.json").read_text())
    sample = choose(config, coco)

    folder = DATA / "images"
    folder.mkdir(parents=True, exist_ok=True)
    for entry in sample:
        # The name comes from a downloaded file, so keep it to a plain file name.
        assert pathlib.Path(entry["file"]).name == entry["file"] and entry["file"].endswith(".jpg")
        path = folder / entry["file"]
        if not path.exists():
            with urllib.request.urlopen(BASE + entry["file"], timeout=60) as response:
                path.write_bytes(response.read())
        content = path.read_bytes()
        assert content.startswith(b"\xff\xd8\xff"), f"{path.name} is not a JPEG"
        entry["sha256"] = hashlib.sha256(content).hexdigest()

    (ROOT / "sample.json").write_text("[\n" + ",\n".join(json.dumps(e) for e in sample) + "\n]\n")

    order = [e["file"] for e in sample]
    random.Random(config["seed"]).shuffle(order)
    page = (ROOT / "label_template.html").read_text()
    page = page.replace("__FILES__", json.dumps(order)).replace("__SCENES__", json.dumps(config["scene_queries"]))
    (DATA / "label.html").write_text(page)

    print(f"{len(sample)} images")
    for name in config["object_queries"]:
        print(f"{name} {sum(name in e['positive'] for e in sample)}", end="; ")
    print()


if __name__ == "__main__":
    main()
