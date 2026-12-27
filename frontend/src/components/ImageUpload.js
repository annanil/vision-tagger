import {useState} from "react";
import axios from "axios";

const API = '/api';

function ImageUpload({onUploadSuccess}) {
  const [selectedFile, setSelectedFile] = useState(null);
  const [description, setDescription] = useState('');
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState(null);
  const [dragging, setDragging] = useState(false);

  const handleFileChange = (e) => {
    setSelectedFile(e.target.files[0]);
  }

  const handleDrop = (e) => {
    e.preventDefault();
    setDragging(false);
    const file = e.dataTransfer.files[0];
    if (file && ['image/jpeg', 'image/png'].includes(file.type)) {
      setError(null);
      setSelectedFile(file);
    } else {
      setError('Please drop a JPEG or PNG image.');
    }
  }

  const handleSubmit = async (e) => {
    e.preventDefault();
    if (!selectedFile) {
      return;
    }

    const formData = new FormData();
    formData.append('file', selectedFile);
    formData.append('description', description);

    try {
      setLoading(true);
      setError(null);
      const response = await axios.post(`${API}/images/upload`, formData);
      onUploadSuccess(response.data);
      setSelectedFile(null);
      setDescription('');
      e.target.reset();
    } catch (err) {
      if (!err.response) {
        setError('Cannot reach the server. Is the backend running on port 8080?');
      } else if (err.response.status === 413) {
        setError('Image is too large. Please choose a smaller file.');
      } else if (err.response.status === 422) {
        setError('Unsupported format. Please upload a JPEG or PNG.');
      } else if (err.response.status === 503) {
        setError('The image analysis service is not available. Please try again later.');
      } else if (err.response.status === 500) {
        setError('Analysis failed on the server. Check the backend logs.');
      } else {
        setError(`Upload failed (${err.response.status}). Please try again.`);
      }
    } finally {
      setLoading(false);
    }
  }

  return (
    <div className="panel">
      <form onSubmit={handleSubmit} className="stack">
        <label
          className={dragging ? 'dropzone dragging' : 'dropzone'}
          onDragOver={(e) => { e.preventDefault(); setDragging(true); }}
          onDragLeave={() => setDragging(false)}
          onDrop={handleDrop}
        >
          <input type="file" accept="image/jpeg,image/png" className="visually-hidden" onChange={handleFileChange} />
          <strong>{selectedFile ? selectedFile.name : 'Drop an image here, or click to choose'}</strong>
          <div className="muted small">
            {selectedFile ? 'Click or drop to pick a different one' : 'JPEG or PNG, up to 10 MB'}
          </div>
        </label>
        <div className="row">
          <input
            type="text"
            className="grow"
            placeholder="Description (optional)"
            value={description}
            onChange={(e) => setDescription(e.target.value)}
          />
          <button type="submit" disabled={!selectedFile || loading}>
            {loading && <span className="spinner" aria-hidden="true" />}
            {loading ? 'Analyzing...' : 'Upload & Analyze'}
          </button>
        </div>
      </form>
      {error && <p className="error">{error}</p>}
    </div>
  );
}

export default ImageUpload;
