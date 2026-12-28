# What does local photo tagging give up against a cloud service?

Vision Tagger can tag photos with a local model (Qwen3-VL 4B on Ollama, CPU) or with Amazon Rekognition. This compares
the two through the app's own search, on 150 photos from COCO val2017 and 22 queries. The queries, the measure and the
decision rule were written before either model ran ([PROTOCOL.md](PROTOCOL.md)).

## Result

| As the app searches | Local | Rekognition |
|---|---|---|
| Recall, average per query (the primary measure) | 76.0% | 73.7% |
| Recall, all matches pooled | 63.7% | 77.6% |
| Precision, average per query | 87.4% | 91.1% |
| Median time per photo | 30.6 s | 0.25 s |
| Failed photos | 8 of 150 | 0 |
| List price per 1,000 photos | $0 | about $1 |

**Decision: local stays the default, and cloud is documented as the accuracy upgrade.** Rekognition minus local, in
average recall, is between -8.8 and +4.6 points (95% paired bootstrap), below the 10 points set in advance. Neither
model returned anything for the three queries with no matching photo (giraffe, elephant, zebra).

## Three findings

These were found by looking at the results, so treat them as explanations, not as further tests.

**1. Most local misses come from wording and crashes.** Local search missed 107 of 295 matches.

| Why | Matches missed |
|---|---|
| Saved under another listed word ("woman" for "person") | 48 |
| No listed word anywhere in the answer | 24 |
| The photo failed to upload | 22 |
| Mentioned, but cut by the limit of 10 labels | 13 |

`person` alone is 40 of the 48: searching it finds 12 of 72 photos, or 52 counting synonyms. It also explains the gap
in pooled recall. Without `person`, pooled recall is 78.9% local against 70.9% Rekognition.

The 24 overstate what the model did not see. The synonym list, fixed in advance, lacks words such as "boys",
"players", "officers" and "rider". Counting listed synonyms and leaving out failed photos, the local model named 90%
of small objects (2-10% of the picture), 91% of medium and 97% of large ones.

**2. The local model server crashed.** 8 photos failed when the model process was killed, and Docker reported the
container out of memory. All 8 succeeded when retried separately; the retry is not part of the scores. The likely
cause, a growing prompt cache, has not been tested.

**3. Search matches parts of words.** Requiring whole words (plurals allowed) cuts false positives from 32 to 18
locally and from 31 to 22 for Rekognition, with recall down less than one point.

Rekognition fails differently: its misses are mostly scenes (`street`, `water`, `mountain`, `night`) and `umbrella`,
which it did not name within its 10 labels at 70% confidence.

## Limits

- 150 photos and one run of each model. Treat differences of a few points as noise.
- One person labelled the scenes. COCO's object annotations miss some objects.
- The protocol said false positives would be read through. That has not been done against the photos.
- Timings are for a CPU inside Docker on one laptop.

## Files and rerunning

The comparison ran on the app at commit `f4fa0c8`, with Rekognition and S3 support still in it (tag
`v1-cloud-eval`). Raw answers and scores are in [results](results); [results/errors.json](results/errors.json) lists
every miss. The commands to rerun are in [PROTOCOL.md](PROTOCOL.md). To recompute the numbers from the saved answers:

```bash
python3 -I evaluation/score.py
```

```bash
python3 -I evaluation/errors.py
```

The object-size figures need the COCO annotations in `evaluation/data/annotations/`.

## Credit

Photos and object annotations: [COCO](https://cocodataset.org) val2017. The photos are not stored in this repository.
