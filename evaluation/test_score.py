#!/usr/bin/env python3
"""Check the scoring arithmetic on a made-up case: python3 evaluation/test_score.py"""
import pathlib
import sys
import unittest

sys.path.insert(0, str(pathlib.Path(__file__).resolve().parent))
import score  # noqa: E402

CONFIG = {"seed": 1, "object_queries": ["car"], "absent_queries": ["zebra"],
          "scene_queries": {"water": "", "beach": ""}}
SAMPLE = [{"file": f"{i}.jpg", "positive": ["car"] if i < 4 else [], "ignore": ["car"] if i == 4 else []}
          for i in range(10)]
SCENES = {f"{i}.jpg": ["water"] if i < 5 else [] for i in range(10)}
SYNONYMS = {"car": ["car", "cars", "sedan"], "zebra": ["zebra"], "water": ["water"], "beach": ["beach"]}


def model(labels, hits):
    return {"labels": {f"{i}.jpg": labels.get(i, []) for i in range(10)},
            "hits": {q: [f"{i}.jpg" for i in hits.get(q, [])] for q in SYNONYMS}}


class ScoreTest(unittest.TestCase):
    def setUp(self):
        # Qwen: "car" finds two cars, the ignored image and a carpet. Rekognition finds all four.
        qwen = model({0: ["Car"], 1: ["Cars"], 2: ["Sedan"], 4: ["Car"], 5: ["Carpet"]}, {"car": [0, 1, 4, 5]})
        rekognition = model({i: ["Car"] for i in range(4)}, {"car": [0, 1, 2, 3]})
        self.report = score.score(CONFIG, SAMPLE, SCENES, SYNONYMS, {"qwen": qwen, "rekognition": rekognition})

    def car(self, variant, name="qwen"):
        return self.report["variants"][variant][name]["per_query"]["car"]

    def test_ignored_images_count_neither_way_and_partial_words_are_false_positives(self):
        row = self.car("as_searched")
        self.assertEqual((row["returned"], row["correct"]), (3, 2))
        self.assertEqual(row["recall"], 0.5)

    def test_whole_words_drop_the_carpet_and_synonyms_add_the_sedan(self):
        self.assertEqual((self.car("whole_word")["returned"], self.car("whole_word")["correct"]), (2, 2))
        self.assertEqual(self.car("synonyms")["correct"], 3)

    def test_rare_scenes_are_left_out_of_the_average(self):
        self.assertEqual(self.report["queries_averaged"], ["car", "water"])
        self.assertEqual(self.report["scenes_left_out"], ["beach"])

    def test_interval_surrounds_the_measured_difference(self):
        result = self.report["variants"]["as_searched"]
        low, high = result["recall_interval"]["difference"]
        measured = result["rekognition"]["macro"]["recall"] - result["qwen"]["macro"]["recall"]
        self.assertTrue(low <= measured <= high)

    def test_each_side_of_the_margin_has_its_own_decision(self):
        self.assertTrue(score.decision([0.0, 0.05]).startswith("Local stays the default; cloud"))
        self.assertIn("states the gap", score.decision([0.12, 0.2]))
        self.assertTrue(score.decision([0.05, 0.15]).startswith("Inconclusive"))


if __name__ == "__main__":
    unittest.main()
