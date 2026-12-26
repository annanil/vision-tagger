import {useState} from "react";
import axios from "axios";

const API = '/api';

function ImageUpload({onUploadSuccess}) {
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