import {useState} from "react";
import axios from "axios";

const API = 'http://localhost:8080/api';

function ImageUpload({userId, onUploadSuccess}) {
  const [selectedFile, setSelectedFile] = useState(null);
  const [description, setDescription] = useState('');
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState(null);

  const handleFileChange = (e) => {
    setSelectedFile(e.target.files[0]);
  }

  const handleSubmit = async (e) => {
    e.preventDefault();
    if (!selectedFile) {
      return;
    }

    const formData = new FormData();
    formData.append('file', selectedFile);
    formData.append('userId', userId);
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
      setError('Upload failed. Is the backend running?');
    } finally {
      setLoading(false);
    }
  }

  return (
      <div style={{
        border: '1px solid #ccc',
        padding: '20px',
        marginBottom: '20px'
      }}>
        <h2>Upload Image</h2>
        <form onSubmit={handleSubmit}>
          <div>
            <input type="file" accept="image/*" onChange={handleFileChange}/>
          </div>
          <div style={{marginTop: '10px'}}>
            <input
                type="text"
                placeholder="Description (optional)"
                value={description}
                onChange={(e) => setDescription(e.target.value)}
            />
          </div>
          <button
              type="submit"
              disabled={!selectedFile || loading}
              style={{marginTop: '10px'}}
          >
            {loading ? 'Analyzing...' : 'Upload & Analyze'}
          </button>
        </form>
        {error && <p style={{color: 'red'}}>{error}</p>}
      </div>
  );
}

export default ImageUpload;