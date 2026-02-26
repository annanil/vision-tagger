import {useState, useEffect} from "react";
import axios from "axios";
import ImageUpload from "./components/ImageUpload";
import ResultCard from "./components/ResultCard";

function App() {
  const [currentUser, setCurrentUser] = useState(null);
  const [usernameInput, setUsernameInput] = useState('');
  const [results, setResults] = useState([]);
  const handleLogin = (e) => {
    e.preventDefault();
    if (usernameInput.trim()) {
      setCurrentUser(usernameInput.trim());
    }
  }

  useEffect(() => {
    if (!currentUser) return;

    axios.get(`http://localhost:8080/api/images/user/${currentUser}`)
    .then(response => {
      const formatted = response.data.map((item) => ({
        image: { storagePath: item.storagePath },
        detectedAt: item.detectedAt,
        labels: item.labels.map(l => ({
          name: l.name,
          confidence: parseFloat(l.confidence),
        }))
      }));
      setResults(formatted);
    })
    .catch(err => console.error("Failed to load history:", err));
  }, [currentUser]);

  if (!currentUser) {
    return (
        <div style={{ textAlign: 'center', marginTop: '100px' }}>
          <h1>VisionTagger</h1>
          <form onSubmit={handleLogin}>
            <input
              type="text"
              placeholder="Enter your username"
              value={usernameInput}
              onChange={(e) => setUsernameInput(e.target.value)}
            />
            <button type="submit">Enter</button>
          </form>
        </div>
    )
  }

  return (
      <div style={{maxWidth: '800px', margin: '0 auto', padding: '10px'}}>
        <h1>VisionTagger</h1>
        <p>Welcome, <strong>{currentUser}</strong>!</p>
        <button onClick={() => setCurrentUser(null)} style={{ margin: '10px' }}>
            Logout
        </button>
        <ImageUpload
            userId={currentUser}
            onUploadSuccess={(newResult) => setResults(prev => [newResult, ...prev])}
        />
        <h2>Results ({results.length})</h2>
        {results.map((result, index) => (
            <ResultCard key={index} result={result} />
        ))}
      </div>
  )
}

export default App;