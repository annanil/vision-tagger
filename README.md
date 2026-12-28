# VisionTagger

A privacy-first self-hosted image search engine. Upload images, get AI-generated content labels, search your library by what's in the photos — not filenames. Runs entirely on your own server.

---

## The Problem

Google Photos and iCloud require sending your images to a third-party cloud for analysis. Clinics, journalists, legal teams, and NGOs with sensitive photo archives cannot do that. There is no simple, open-source, self-hostable alternative.

VisionTagger fills that gap: content-based image search that runs on your hardware, with a single config flag to switch between a local AI model (air-gapped) and AWS Rekognition (high accuracy).

---

## Features

- **Swappable AI backends** — `image.analyzer=ollama` (local, air-gapped) or `rekognition` (AWS, high accuracy)
- **Swappable storage** — `storage.backend=local` (disk volume) or `s3` (AWS S3)
- **Content search** — "outdoor mountain" finds images tagged Hiking, Nature, Landscape
- **Deduplication** — SHA-256 hash check; same image uploaded twice returns cached result, zero AI cost
- **JWT authentication** — stateless token auth, BCrypt passwords, multi-user
- **Secure share links** — expiring URLs with optional access codes, accessible without login
- **One-command deploy** — `docker compose up` starts app + PostgreSQL + Ollama, no AWS account needed

---

## Quick Start

### Docker Compose (zero AWS required)

Only Docker is needed.

```bash
docker compose up --build
```

Then open http://localhost:8080.

The first start takes a while: Docker builds the frontend and backend, then downloads the Qwen3-VL model (about 3.3 GB). Later starts reuse both.

A private signing secret is generated on the first start and kept in a Docker volume. To use your own, put `JWT_SECRET=...` (at least 32 characters) in a `.env` file, which is not committed.

Ports 8080 and 11434 must be free, so stop a locally running Ollama first.

### Local Development

**Prerequisites:** Java 17, Maven, Node 18+, PostgreSQL 16, [Ollama](https://ollama.com)

```bash
# 1. Create the database
createdb visiontagger
psql visiontagger -c "CREATE USER visiontagger WITH PASSWORD 'visiontagger';"
psql visiontagger -c "GRANT ALL PRIVILEGES ON DATABASE visiontagger TO visiontagger;"

# 2. Pull the vision model
ollama pull qwen3-vl:4b-instruct

# 3. Start the backend (Terminal 1)
export JWT_SECRET=$(openssl rand -hex 32)   # keep the same value to stay logged in across restarts
mvn spring-boot:run

# 4. Start the frontend (Terminal 2)
cd frontend && npm install && npm start
```

Backend: `http://localhost:8080` — Frontend dev server: `http://localhost:3000`

---

## Configuration

Edit `src/main/resources/application.properties` or override with environment variables:

| Property | Default | Description |
|---|---|---|
| `image.analyzer` | `ollama` | `ollama` or `rekognition` |
| `storage.backend` | `local` | `local` or `s3` |
| `ollama.base-url` | `http://localhost:11434` | Ollama server URL |
| `ollama.model` | `qwen3-vl:4b-instruct` | Ollama vision model. Docker Compose downloads this default |
| `storage.local.path` | `./data/images` | Disk path for local storage |
| `jwt.secret` | *(none, required)* | Private signing secret, at least 32 characters. Set `JWT_SECRET`; Docker Compose generates one if unset |
| `jwt.expiry-hours` | `24` | Token lifetime |
| `aws.s3.bucket` | `visiontagger-uploads` | Required only when `storage.backend=s3` |

**To switch to cloud mode**, set both:
```properties
image.analyzer=rekognition
storage.backend=s3
```
AWS credentials are read from the standard provider chain (`~/.aws/credentials` or environment variables).

---

## API Reference

| Method | Endpoint | Auth | Description |
|---|---|---|---|
| POST | `/api/auth/register` | Public | Register: `{username, email?, password}` → `{token, userId}` |
| POST | `/api/auth/login` | Public | Login: `{username, password}` → `{token, userId}` |
| POST | `/api/images/upload` | JWT | Upload + analyze image (multipart) |
| GET | `/api/images/user/{userId}` | JWT | Full image history |
| GET | `/api/images/search?userId=&q=` | JWT | Search by label or description |
| GET | `/api/images/presign?key=` | JWT | Get display URL (presigned S3 or local serve) |
| GET | `/api/images/file/**` | JWT | Serve locally-stored image bytes |
| POST | `/api/images/{id}/share` | JWT | Create share link: `{expiresInHours, accessCode?}` |
| GET | `/api/share/{token}?code=` | Public | Access shared image |

---

## Tech Stack

| Layer | Technology |
|---|---|
| Backend | Spring Boot 4.0.3, Java 17, Maven |
| Database | PostgreSQL 16, Spring Data JPA / Hibernate |
| AI — local | Ollama + Qwen3-VL 4B (vision-language model) |
| AI — cloud | AWS Rekognition (`DetectLabels`) |
| Storage — local | Local disk / Docker volume |
| Storage — cloud | AWS S3 + presigned URLs |
| Auth | Spring Security 6, JJWT 0.12.6, BCrypt |
| Frontend | React 19, Axios |
| Infrastructure | Docker Compose |

---

## Project Structure

```
src/main/java/com/cs5004/visiontagger/
├── config/         AwsConfig, AnalyzerConfig, StorageConfig, SecurityConfig, AppConfig
├── controller/     ImageController, AuthController, ShareController
├── filter/         JwtAuthFilter
├── model/          ImageRecord, LabelRecord, UserAccount, ShareLink  (JPA entities)
│                   Image, Label, DetectionResult                      (domain objects)
├── repository/     ImageRepository, UserRepository, ShareLinkRepository
└── service/        ImageService, OllamaVisionService, RekognitionService,
                    LocalDiskStorageService, S3StorageService,
                    JwtService, UserService

frontend/src/
├── App.js                  Auth flow, search bar, history list
└── components/
    ├── ImageUpload.js       File picker + upload form
    └── ResultCard.js        Image display + label list
```
