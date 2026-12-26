import { useState } from "react";
import axios from "axios";

/** Button on an image card that creates an expiring share link for that image. */
function ShareControl({ imageId }) {
  const [open, setOpen] = useState(false);
  const [hours, setHours] = useState(24);
  const [accessCode, setAccessCode] = useState('');
  const [link, setLink] = useState(null);
  const [copied, setCopied] = useState(false);
  const [error, setError] = useState(null);

  const createLink = async (e) => {
    e.preventDefault();
    setError(null);
    setCopied(false);
    const body = { expiresInHours: hours };
    if (accessCode) body.accessCode = accessCode;
    try {
      const { data } = await axios.post(`/api/images/${imageId}/share`, body);
      setLink({
        url: `${window.location.origin}/?share=${data.token}`,
        protected: Boolean(accessCode),
      });
    } catch (err) {
      setError('Could not create a share link. Please try again.');
    }
  };

  const copyLink = async () => {
    try {
      await navigator.clipboard.writeText(link.url);
      setCopied(true);
    } catch (err) {
      setError('Could not copy. Select the link and copy it yourself.');
    }
  };

  if (!open) {
    return <button type="button" onClick={() => setOpen(true)}>Share</button>;
  }

  return (
    <div className="share stack">
      <form onSubmit={createLink} className="row">
        <label>
          Expires in{' '}
          <select value={hours} onChange={e => setHours(Number(e.target.value))}>
            <option value={1}>1 hour</option>
            <option value={24}>24 hours</option>
            <option value={168}>7 days</option>
          </select>
        </label>
        <input
          type="text"
          placeholder="Access code (optional)"
          aria-label="Access code"
          className="grow"
          autoComplete="off"
          value={accessCode}
          onChange={e => setAccessCode(e.target.value)}
        />
        <button type="submit">Create link</button>
        <button type="button" onClick={() => { setOpen(false); setLink(null); setError(null); }}>Close</button>
      </form>
      {link && (
        <div>
          <div className="row">
            <input readOnly aria-label="Share link" value={link.url} onFocus={e => e.target.select()} className="grow" />
            <button type="button" onClick={copyLink}>{copied ? 'Copied' : 'Copy'}</button>
          </div>
          {link.protected && (
            <p className="muted small">
              The visitor also needs the access code.
            </p>
          )}
        </div>
      )}
      {error && <p className="error">{error}</p>}
    </div>
  );
}

export default ShareControl;
