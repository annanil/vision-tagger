import { useState, useEffect, useCallback } from "react";
import axios from "axios";

/** What a visitor sees when opening a share link. No account needed. */
function SharedImage({ token }) {
  const [image, setImage] = useState(null);
  const [needsCode, setNeedsCode] = useState(false);
  const [code, setCode] = useState('');
  const [error, setError] = useState(null);

  const load = useCallback(async (accessCode) => {
    setError(null);
    try {
      const { data } = await axios.get(`/api/share/${encodeURIComponent(token)}`,
        accessCode ? { params: { code: accessCode } } : undefined);
      setImage(data);
    } catch (err) {
      const status = err.response?.status;
      if (status === 403) {
        setNeedsCode(true);
        if (accessCode) setError('That access code is not right.');
      } else if (status === 410) {
        setError('This share link has expired.');
      } else if (status === 404) {
        setError('This share link does not exist.');
      } else {
        setError('Could not load the shared image. Please try again later.');
      }
    }
  }, [token]);

  useEffect(() => { load(); }, [load]);

  const handleSubmit = (e) => {
    e.preventDefault();
    load(code);
  };

  return (
    <div style={{ maxWidth: '600px', margin: '40px auto', padding: '16px' }}>
      <h1>VisionTagger</h1>
      {!image && needsCode && (
        <form onSubmit={handleSubmit} style={{ display: 'flex', gap: '8px' }}>
          <input
            type="password" placeholder="Access code" aria-label="Access code" required
            value={code} onChange={e => setCode(e.target.value)}
          />
          <button type="submit">View</button>
        </form>
      )}
      {error && <p style={{ color: 'red' }}>{error}</p>}
      {image && (
        <>
          <img src={image.imageUrl} alt={image.description || 'Shared'} style={{ width: '100%', borderRadius: '4px' }} />
          {image.description && <p>{image.description}</p>}
          <ul>
            {image.labels.map((label, index) => (
              <li key={index}>
                {label.name}
                {label.confidence && ` — ${Number(label.confidence).toFixed(1)}%`}
              </li>
            ))}
          </ul>
        </>
      )}
    </div>
  );
}

export default SharedImage;
