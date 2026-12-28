# Qwen3-VL vs Amazon Rekognition: evaluation protocol

Written before either model has run on these images. Later changes are listed at the end with their reason.

## Question and decision rule

Is local tagging close enough to cloud tagging to stay the default?

The primary measure is **macro-averaged recall of search, as the app searches**, over the object and scene queries.
Let D = Rekognition recall minus Qwen3-VL recall, with a 95% confidence interval (paired bootstrap over images,
10,000 resamples, same seed as the sample).

| Result | Decision |
|---|---|
| The whole interval is below 10 points | Local stays the default; cloud is documented as the accuracy upgrade |
| The whole interval is above 10 points | Local stays the default (it needs no AWS account), and the README states the gap plainly |
| The interval includes 10 points | Inconclusive, and reported as such |

Precision, speed and cost are reported beside this. A macro precision gap over 10 points is also stated in the README.

## Images

150 images from COCO val2017, chosen by `sample.py` with the seed in `queries.json` and listed in `sample.json`.
The images are not committed. COCO annotations are CC BY 4.0 (https://cocodataset.org); each image keeps its
Flickr licence.

## Queries and answers

- **Object queries (18).** An image is a positive if the object's annotated area is at least 2% of the image.
  Each query has at least 10 positives. `cake` and `clock` were dropped to fit that into 150 images. If the object is annotated but smaller, the image is ignored for that query:
  returning it counts neither for nor against.
- **Absent queries (3).** Objects COCO annotates in none of the sampled images. Every result is a false positive.
  They are reported separately and are not part of the averages.
- **Scene queries (8).** Labelled by a person with `label.html`, using the definitions in `queries.json`,
  before either model runs. A scene with fewer than 5 positives is reported but left out of the averages.

The sample is enriched so each object has enough positives, so precision applies to this set, not to a typical
photo library.

## Scoring

1. **As the app searches (primary):** labels are produced by the app's label parsing and searched with the real
   `ImageRepository.search` query. Descriptions are left empty.
2. **With synonyms:** a hit if any word or phrase listed in `synonyms.json` appears as whole words in a label.
   This shows what the model saw, apart from how search matches it.
3. **Whole-word search (secondary, proposed fix):** the app's search changed to match whole words, to measure
   what partial matching costs ("car" also matches "carpet").

Reported per model: macro and micro precision, recall and F1, per-query positive counts, confidence intervals,
failure rate, and the share of raw answers with repeated labels. A failed or timed-out image counts as having
no labels.

## Configuration

Both models get the original file bytes, without resizing. One run each.

| Setting | Value |
|---|---|
| App commit | f4fa0c8 |
| Qwen3-VL | `qwen3-vl:4b-instruct`, digest 84f7ed8042fa, Ollama 0.33.3, CPU inside Docker |
| Prompt and options | as in `OllamaVisionService` (`num_predict` 256, `temperature` 0.2, `repeat_penalty` 1.1) |
| Rekognition | `DetectLabels` on image bytes, us-east-2, `MaxLabels` 10, `MinConfidence` 70, at most 5 requests a second |

Each run also records the Rekognition label model version and the time per image. Raw responses are committed.

## Limits

150 images is small, COCO's object list is narrow, one person labels the scenes, and timings apply to CPU inside
Docker. COCO's annotations miss some objects, so false positives are read through and discussed, without changing
scores. The scene labels were reviewed once (`review.py`) before either model ran, with no changes.

## Changes after writing

Added with the scripts, before either model ran:

- A query that returns nothing has no precision: it is left out of the precision average, and the number of such
  queries is reported. Its recall and F1 are 0.
- Whole-word search still matches a plural (`s` or `es`).
- A Qwen timeout is 300 seconds, as in the app.

## Running it

```bash
python3 -I evaluation/run_qwen.py
mvn test -Dtest=EvaluationRekognitionRun -Deval.rekognition=true    # uses the vision-tagger AWS profile
mvn test -Dtest=EvaluationSearchRun -Deval.search=true              # needs the database
python3 -I evaluation/score.py
```
