# VisionTagger

Private photo search that runs on your own machine. Upload photos, a local vision model tags them, and you search by
what is in the picture. No photo is sent to a cloud service.

This is a study project built to answer one question: what do you give up by tagging photos locally instead of using a
cloud service? [The evaluation](evaluation/README.md) compares the local model with Amazon Rekognition on 150 photos.
For real photo libraries, mature tools such as Immich and PhotoPrism already do this well.

## Where it fails

- **The model server can run out of memory** in a long batch of uploads. 8 of 150 failed in the evaluation; all
  succeeded on retry.
- **Search misses related words.** Searching "person" found 12 of 72 photos with people, because the model often writes
  "man" or "woman".
- **Search matches parts of words.** "car" also matches "carpet".
- **Tagging is slow on a CPU:** about 31 seconds a photo on the test laptop.
- **Not hardened for real use:** no HTTPS, no encryption of stored photos, no limit on password guesses.

## Run it

Only Docker is needed.

```bash
docker compose up --build
```

Then open http://localhost:8080.

The first start takes a while: Docker builds the frontend and backend, then downloads the Qwen3-VL model (about
3.3 GB). Later starts reuse both. Ports 8080 and 11434 must be free, so stop a locally running Ollama first.

A private signing secret is generated on the first start and kept in a Docker volume. To use your own, put
`JWT_SECRET=...` (at least 32 characters) in a `.env` file, which is not committed.

## How it works

- **Upload:** only JPEG and PNG, identified by their first bytes, up to 10 MB. The same photo uploaded twice by one
  user returns the saved result. If tagging fails, the stored file is removed.
- **Tagging:** the model's answer is split into at most 10 distinct labels.
- **Search:** finds photos whose labels or description contain the text you type.
- **Access:** you log in with a password (stored with BCrypt). Photos are visible only to their owner, through signed
  links that expire after 15 minutes.

The model and the file storage each sit behind a Java interface, so tests can replace them with stand-ins.

## Develop

Needs Java 17, Maven, Node 18 or later, PostgreSQL 16 and [Ollama](https://ollama.com).

```bash
createdb visiontagger
psql visiontagger -c "CREATE USER visiontagger WITH PASSWORD 'visiontagger';"
psql visiontagger -c "GRANT ALL PRIVILEGES ON DATABASE visiontagger TO visiontagger;"
ollama pull qwen3-vl:4b-instruct
```

Start the backend (port 8080). Keep the same secret to stay logged in across restarts.

```bash
export JWT_SECRET=$(openssl rand -hex 32)
mvn spring-boot:run
```

Start the frontend (port 3000) in a second terminal.

```bash
cd frontend && npm install && npm start
```

Tests: `mvn verify` (needs PostgreSQL) and `npm test` in `frontend/`.

## Configuration

| Property | Default | Description |
|---|---|---|
| `ollama.base-url` | `http://localhost:11434` | Ollama server URL |
| `ollama.model` | `qwen3-vl:4b-instruct` | Vision model. Docker Compose downloads this default |
| `storage.local.path` | `./data/images` | Where photos are kept |
| `jwt.secret` | none, required | Signing secret, at least 32 characters. Set `JWT_SECRET`; Docker Compose generates one |
| `jwt.expiry-hours` | `24` | Login lifetime |

## API

| Method | Endpoint | Access | Description |
|---|---|---|---|
| POST | `/api/auth/register` | Public | `{username, email?, password}`, returns `{token, userId}` |
| POST | `/api/auth/login` | Public | `{username, password}`, returns `{token, userId}` |
| POST | `/api/images/upload` | Login | Upload and tag a photo (multipart) |
| GET | `/api/images/history` | Login | Your photos |
| GET | `/api/images/search?q=` | Login | Search your photos |
| GET | `/api/images/presign?key=` | Login | Get a signed link to your photo |
| GET | `/api/images/file/**` | Signed link | The photo itself |

## Built with

Java 17, Spring Boot 4, Spring Security, PostgreSQL 16, React 19, Ollama with Qwen3-VL 4B, Docker Compose.

An earlier version also offered Amazon Rekognition, S3 storage and share links. It is kept at tag `v1-cloud-eval`.
