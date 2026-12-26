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

  return (
    <div style={{ border: '1px solid #eee', padding: '15px', marginBottom: '10px', borderRadius: '6px' }}>
      {imageUrl && (
        <img
          src={imageUrl}
          alt={filename}
          style={{ width: '100%', maxHeight: '250px', objectFit: 'cover', borderRadius: '4px', marginBottom: '10px' }}
        />
      )}
      <h3 style={{ margin: '0 0 4px 0' }}>{filename}</h3>
      {result.description && (
        <p style={{ color: '#555', fontSize: '13px', margin: '0 0 6px 0' }}>{result.description}</p>
      )}
      <p style={{ color: '#aaa', fontSize: '12px', margin: '0 0 10px 0' }}>{result.detectedAt}</p>
      <ul style={{ margin: 0, paddingLeft: '20px' }}>
        {result.labels.map((label, index) => (
          <li key={index}>
            {label.name}
            {Number.isFinite(label.confidence) && ` — ${label.confidence.toFixed(1)}%`}
          </li>
        ))}
      </ul>
      {result.imageId && <ShareControl imageId={result.imageId} />}
    </div>
  );
}

export default ResultCard;
