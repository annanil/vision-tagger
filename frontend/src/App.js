import { useState, useEffect } from "react";
import axios from "axios";
import ImageUpload from "./components/ImageUpload";
import ResultCard from "./components/ResultCard";
import SharedImage from "./components/SharedImage";

// Attach JWT to every request automatically
axios.interceptors.request.use(config => {
  const token = localStorage.getItem('vt_token');
  if (token) config.headers['Authorization'] = `Bearer ${token}`;
  return config;
});

function App() {
  const [currentUser, setCurrentUser] = useState(() => {
    const stored = localStorage.getItem('vt_user');
    return stored ? JSON.parse(stored) : null;
  });
  const [results, setResults] = useState([]);
  const [searchQuery, setSearchQuery] = useState('');
  const [isSearching, setIsSearching] = useState(false);
  const [authMode, setAuthMode] = useState('login'); // 'login' | 'register'
  const [form, setForm] = useState({ username: '', email: '', password: '' });
  const [authError, setAuthError] = useState('');

  useEffect(() => {
    if (!currentUser) return;
    axios.get('/api/images/history')
      .then(response => setResults(formatResults(response.data)))
      .catch(err => console.error("Failed to load history:", err));
  }, [currentUser]);

  const handleAuth = async (e) => {
    e.preventDefault();
    setAuthError('');
    const endpoint = authMode === 'login' ? '/api/auth/login' : '/api/auth/register';
    try {
      const { data } = await axios.post(endpoint, form);
      localStorage.setItem('vt_token', data.token);
      localStorage.setItem('vt_user', JSON.stringify({ userId: data.userId, username: data.username }));
      setCurrentUser({ userId: data.userId, username: data.username });
    } catch (err) {
      setAuthError(err.response?.data?.error || 'Authentication failed');
    }
  };

  const handleLogout = () => {
    localStorage.removeItem('vt_token');
    localStorage.removeItem('vt_user');
    setCurrentUser(null);
    setResults([]);
    setSearchQuery('');
    setIsSearching(false);
  };

  const handleSearch = async (e) => {
    e.preventDefault();
    if (!searchQuery.trim()) { handleClearSearch(); return; }
    setIsSearching(true);
    try {
      const { data } = await axios.get('/api/images/search', {
        params: { q: searchQuery.trim() }
      });
      setResults(formatResults(data));
    } catch (err) {
      console.error("Search failed:", err);
    }
  };

  const handleClearSearch = async () => {
    setSearchQuery('');
    setIsSearching(false);
    try {
      const { data } = await axios.get('/api/images/history');
      setResults(formatResults(data));
    } catch (err) {
      console.error("Failed to reload history:", err);
    }
  };

  const formatResults = (data) => data.map((item) => ({
    imageId: item.imageId,
    image: { storagePath: item.storagePath },
    description: item.description,
    detectedAt: item.detectedAt,
    labels: item.labels.map(l => ({
      name: l.name,
      confidence: parseFloat(l.confidence),
    }))
  }));

  const shareToken = new URLSearchParams(window.location.search).get('share');
  if (shareToken) return <SharedImage token={shareToken} />;

  if (!currentUser) {
    return (
      <div style={{ textAlign: 'center', marginTop: '80px', maxWidth: '360px', margin: '80px auto' }}>
        <h1>VisionTagger</h1>
        <p style={{ color: '#666' }}>Privacy-first self-hosted image search</p>

        <div style={{ marginBottom: '16px' }}>
          <button onClick={() => setAuthMode('login')}
            style={{ marginRight: '8px', fontWeight: authMode === 'login' ? 'bold' : 'normal' }}>
            Login
          </button>
          <button onClick={() => setAuthMode('register')}
            style={{ fontWeight: authMode === 'register' ? 'bold' : 'normal' }}>
            Register
          </button>
        </div>

        <form onSubmit={handleAuth} style={{ display: 'flex', flexDirection: 'column', gap: '8px' }}>
          <input
            type="text" placeholder="Username" required
            value={form.username}
            onChange={e => setForm(f => ({ ...f, username: e.target.value }))}
          />
          {authMode === 'register' && (
            <input
              type="email" placeholder="Email (optional)"
              value={form.email}
              onChange={e => setForm(f => ({ ...f, email: e.target.value }))}
            />
          )}
          <input
            type="password" placeholder="Password" required
            value={form.password}
            onChange={e => setForm(f => ({ ...f, password: e.target.value }))}
          />
          <button type="submit">{authMode === 'login' ? 'Login' : 'Register'}</button>
        </form>
        {authError && <p style={{ color: 'red', marginTop: '8px' }}>{authError}</p>}
      </div>
    );
  }

  return (
    <div style={{ maxWidth: '800px', margin: '0 auto', padding: '16px' }}>
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
        <h1 style={{ margin: 0 }}>VisionTagger</h1>
        <div>
          <span style={{ color: '#666', marginRight: '12px' }}>{currentUser.username}</span>
          <button onClick={handleLogout}>Logout</button>
        </div>
      </div>

      <ImageUpload
        onUploadSuccess={handleClearSearch}
      />

      <form onSubmit={handleSearch} style={{ display: 'flex', gap: '8px', margin: '16px 0' }}>
        <input
          type="text"
          placeholder="Search by label or description..."
          value={searchQuery}
          onChange={(e) => setSearchQuery(e.target.value)}
          style={{ flex: 1, padding: '6px 10px' }}
        />
        <button type="submit">Search</button>
        {isSearching && <button type="button" onClick={handleClearSearch}>Clear</button>}
      </form>

      <h2 style={{ marginTop: 0 }}>
        {isSearching
          ? `Results for "${searchQuery}" (${results.length})`
          : `All images (${results.length})`}
      </h2>

      {results.length === 0 && (
        <p style={{ color: '#888' }}>
          {isSearching ? 'No images matched your search.' : 'No images yet. Upload one above.'}
        </p>
      )}

      {results.map((result) => (
        <ResultCard key={result.imageId} result={result} />
      ))}
    </div>
  );
}

export default App;
