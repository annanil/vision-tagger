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
    <div className="narrow shared">
      <h1>VisionTagger</h1>
      {!image && needsCode && (
        <form onSubmit={handleSubmit} className="panel row">
          <input
            type="password" placeholder="Access code" aria-label="Access code" required className="grow"
            value={code} onChange={e => setCode(e.target.value)}
          />
          <button type="submit">View</button>
        </form>
      )}
      {error && <p className="error">{error}</p>}
      {image && (
        <div className="panel">
          <img src={image.imageUrl} alt={image.description || 'Shared'} />
          {image.description && <p>{image.description}</p>}
          <ul className="tags">
            {image.labels.map((label, index) => (
              <li key={index}>
                {label.name}
                {label.confidence && ` — ${Number(label.confidence).toFixed(1)}%`}
              </li>
            ))}
          </ul>
        </div>
      )}
    </div>
  );
}

export default SharedImage;
