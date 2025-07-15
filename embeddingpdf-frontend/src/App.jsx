import { useState } from 'react';
import axios from 'axios';
import './App.css';

function App() {
  const [file, setFile] = useState(null);
  const [question, setQuestion] = useState('');
  const [answer, setAnswer] = useState('');
  const [uploadSuccess, setUploadSuccess] = useState(false);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const [conversationId, setConversationId] = useState('');
  const [forceNewId, setForceNewId] = useState(false);
  const [copied, setCopied] = useState(false); // 👈 added

  const handleFileChange = (e) => {
    setFile(e.target.files[0]);
    setUploadSuccess(false);
    setAnswer('');
    setError('');
  };

  const handleUpload = async () => {
    if (!file) {
      setError('Please select a PDF file first.');
      return;
    }

    const formData = new FormData();
    formData.append('file', file);

    try {
      setLoading(true);
      await axios.post('http://localhost:8080/api/pdf/upload', formData, {
        headers: { 'Content-Type': 'multipart/form-data' },
      });
      setUploadSuccess(true);
      setError('');
    } catch (err) {
      setError('Upload failed: ' + (err.response?.data || err.message));
    } finally {
      setLoading(false);
    }
  };

  const handleAsk = async () => {
    if (!uploadSuccess) {
      setError('Please upload a PDF first.');
      return;
    }

    if (!question.trim()) {
      setError('Please enter a question.');
      return;
    }

    try {
      setLoading(true);
      const response = await axios.get('http://localhost:8080/api/pdf/ask', {
        params: {
          question,
          conversationId: conversationId || undefined,
          forceNewId: forceNewId,
        },
      });

      const [idLine, ...responseLines] = response.data.split('\n');
      const extractedId = idLine.split(':')[1].trim();
      const responseText = responseLines.join('\n').replace('Response: ', '').trim();

      setConversationId(extractedId);
      setAnswer(responseText);
      setForceNewId(false);
      setError('');
    } catch (err) {
      setError('Failed to get answer: ' + err.message);
    } finally {
      setLoading(false);
    }
  };

  const handleNewSession = () => {
    setConversationId('');
    setForceNewId(true);
    setAnswer('');
    setQuestion('');
    setError('');
  };

  const handleCopy = async (text) => {
    try {
      await navigator.clipboard.writeText(text);
      setCopied(true);
      setTimeout(() => setCopied(false), 2000);
    } catch (err) {
      console.error('Failed to copy conversation ID:', err);
    }
  };

  return (
    <div className="App">
      <img src="/vite.svg" alt="logo" width={50} style={{ marginBottom: '10px' }} />
      <h1>PDF Q&A System</h1>

      <div className="upload-section">
        <input type="file" accept="application/pdf" onChange={handleFileChange} />
        <button onClick={handleUpload}>Upload PDF</button>
      </div>

      {uploadSuccess && <div className="success-message">✅ PDF uploaded successfully.</div>}
      {error && <div className="error-message">❌ {error}</div>}

      <div className="conversation-controls">
        <input
          type="text"
          placeholder="Enter existing conversation ID (optional)"
          value={conversationId}
          onChange={(e) => setConversationId(e.target.value)}
        />
        <button onClick={handleNewSession}>Start New Session</button>
      </div>

      <div className="question-section">
        <input
          type="text"
          placeholder="Ask a question..."
          value={question}
          onChange={(e) => setQuestion(e.target.value)}
        />
        <button onClick={handleAsk}>Ask</button>
      </div>

      {loading && <p>⏳ Processing your request...</p>}

      {answer && (
        <div className="answer-box">
          <strong>Answer:</strong> {answer}
          {conversationId && (
            <div className="conversation-id">
              <small><strong>Conversation ID:</strong> {conversationId}</small>
              <button className="copy-button" onClick={() => handleCopy(conversationId)}>
                {copied ? '✅ Copied!' : '📋 Copy'}
              </button>
            </div>
          )}
        </div>
      )}
    </div>
  );
}

export default App;
