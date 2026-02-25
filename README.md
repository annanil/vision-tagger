# VisionTagger

A full-stack AI-powered image tagging application. Upload a photo; AWS Rekognition identifies what's in it; results persist to DynamoDB and are displayed with the original image.

## Architecture

```
React (port 3000)
    │
    │  POST /api/images/upload (multipart)
    │  GET  /api/images/user/{userId}
    │  GET  /api/images/presign?key=...
    ▼
Spring Boot REST API (port 8080)
    │              │               │
    ▼              ▼               ▼
  AWS S3     AWS Rekognition   AWS DynamoDB
(file store)  (DetectLabels)  (results store)
```

On upload: file → S3 → Rekognition → DynamoDB → JSON response to React
On login: DynamoDB history → REST → React
On display: Spring generates S3 presigned URL → browser fetches image directly from S3

## Tech Stack

| Layer      | Technology                          |
|------------|-------------------------------------|
| Backend    | Java 17, Spring Boot 4.0.3, Maven   |
| Frontend   | React (JavaScript), Axios           |
| Storage    | AWS S3 (objects), AWS DynamoDB (metadata) |
| AI         | AWS Rekognition (DetectLabels API)  |
| AWS SDK    | AWS SDK for Java v2 (BOM 2.29.0)    |

## AWS Services Detail

| Service      | How it's used |
|--------------|---------------|
| S3           | Stores uploaded images. Key pattern: `{userId}/{uuid}_{filename}`. Bucket is private; access via presigned URLs only. |
| Rekognition  | `DetectLabels` call with S3Object reference — Rekognition reads directly from S3, never through the app server. |
| DynamoDB     | Table `visiontagger-results`. PK: `userId` (String), SK: `imageId` (String). PAY_PER_REQUEST billing. |

## API Endpoints

| Method | Path                          | Description                                      |
|--------|-------------------------------|--------------------------------------------------|
| POST   | `/api/images/upload`          | Upload image, analyze, persist. Returns `DetectionResult` JSON. |
| GET    | `/api/images/user/{userId}`   | Fetch user's full analysis history from DynamoDB. |
| GET    | `/api/images/presign?key=...` | Generate 15-minute presigned S3 URL for image display. |

## Project Structure

```
vision-tagger/
├── src/main/java/com/cs5004/visiontagger/
│   ├── config/
│   │   └── AwsConfig.java          # @Bean factories for S3Client, RekognitionClient,
│   │                               #   DynamoDbClient, S3Presigner
│   ├── controller/
│   │   └── ImageController.java    # REST endpoints, CORS config
│   ├── service/
│   │   ├── ImageService.java       # Orchestration: upload → analyze → persist → presign
│   │   ├── RekognitionService.java # Implements ImageAnalyzerService (Strategy pattern)
│   │   └── DynamoDbService.java    # PutItem / Query operations
│   ├── model/
│   │   ├── Image.java              # Immutable; holds uploaderId, storagePath, UUID id
│   │   ├── Label.java              # Immutable value object: name + confidence (0–100)
│   │   └── DetectionResult.java    # Immutable; aggregates Image + List<Label>
│   └── interfaces/
│       └── ImageAnalyzerService.java  # Strategy interface: detect(Image) → DetectionResult
├── src/main/resources/
│   └── application.properties      # aws.region, aws.s3.bucket
└── frontend/
    └── src/
        ├── App.js                  # Login state, history fetch (useEffect), results state
        └── components/
            ├── ImageUpload.js      # File picker, FormData POST, success callback
            └── ResultCard.js       # Presigned URL fetch (useEffect), image + labels display
```

## Setup

### Prerequisites
- Java 17+
- Node.js 18+
- AWS CLI configured (`aws configure`) with credentials that have access to S3, Rekognition, and DynamoDB

### 1. Create AWS Resources

```bash
# S3 bucket (private by default — do NOT enable public access)
aws s3 mb s3://visiontagger-uploads --region us-east-1

# DynamoDB table
aws dynamodb create-table \
  --table-name visiontagger-results \
  --attribute-definitions \
    AttributeName=userId,AttributeType=S \
    AttributeName=imageId,AttributeType=S \
  --key-schema \
    AttributeName=userId,KeyType=HASH \
    AttributeName=imageId,KeyType=RANGE \
  --billing-mode PAY_PER_REQUEST \
  --region us-east-1
```

### 2. Configure application.properties

```properties
aws.region=us-east-1
aws.s3.bucket=visiontagger-uploads
```

### 3. Run

```bash
# Terminal 1 — Spring Boot backend
mvn spring-boot:run

# Terminal 2 — React frontend
cd frontend
npm install
npm start
```

Open http://localhost:3000. Enter any username to log in.

## Design Decisions

**DynamoDB key design:** `userId` (PK) + `imageId` (SK) enables a `Query` call (not `Scan`) to fetch all images for a user. Query is O(items returned); Scan is O(table size). This access pattern stays fast regardless of how large the table grows.

**Presigned URL pattern:** The S3 bucket has no public access. The backend generates a signed URL valid for 15 minutes using `S3Presigner`. The browser then fetches the image *directly from S3* — the Spring Boot server is not in the data path for image reads. This is the standard pattern for scalable media delivery without proxying large objects through your API tier.

**Strategy pattern:** `ImageAnalyzerService` is an interface; `RekognitionService` implements it. `ImageService` depends on the interface, not the concrete class. Swapping to a different AI provider (e.g., Google Vision API) requires only a new implementation — no changes to `ImageService` or the controller.

**Immutable models:** `Image`, `Label`, and `DetectionResult` are all `final` with no setters. Once constructed, they cannot be modified. This eliminates a class of bugs where shared objects are mutated unexpectedly.
