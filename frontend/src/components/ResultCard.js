import { useState, useEffect } from "react";
import axios from "axios";
import ShareControl from "./ShareControl";

function ResultCard({ result }) {
  const [imageUrl, setImageUrl] = useState(null);

  useEffect(() => {
    const key = result.image.storagePath;
    axios.get(`/api/images/presign?key=${encodeURIComponent(key)}`)
      .then(response => setImageUrl(response.data))
      .catch(err => console.error("Failed to get image URL:", err));
  }, [result.image.storagePath]);

  const rawKey = result.image.storagePath.split('/').pop();
  const filename = rawKey.substring(rawKey.indexOf('_') + 1);

  // The server sends local time without a zone; keep it as is if the browser can't read it.
  const uploaded = new Date(result.detectedAt);
  const uploadedText = Number.isNaN(uploaded.getTime())
    ? result.detectedAt
    : uploaded.toLocaleString(undefined, { dateStyle: 'medium', timeStyle: 'short' });

  return (
    <article className="card">
      {imageUrl && <img className="card-image" src={imageUrl} alt={filename} />}
      <div className="card-body">
        <h3>{filename}</h3>
        {result.description && <p className="muted small">{result.description}</p>}
        <p className="muted small">{uploadedText}</p>
        <ul className="tags">
          {result.labels.map((label, index) => (
            <li key={index}>
              {label.name}
              {Number.isFinite(label.confidence) && ` — ${label.confidence.toFixed(1)}%`}
            </li>
          ))}
        </ul>
        {result.imageId && <ShareControl imageId={result.imageId} />}
      </div>
    </article>
  );
}

export default ResultCard;
