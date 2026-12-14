import React, { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import api from '../api/axios';
import { useAuth } from '../context/AuthContext';

const UploadPage = () => {
  const [resume, setResume] = useState(null);
  const [jdText, setJdText] = useState('');
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const navigate = useNavigate();
  const { logout } = useAuth();

  const handleFileChange = (e) => {
    setResume(e.target.files[0]);
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    if (!resume || !jdText) {
      setError('Please provide both your resume PDF and target Job Description.');
      return;
    }

    setError('');
    setLoading(true);

    const formData = new FormData();
    formData.append('resume', resume);
    formData.append('jdText', jdText);

    try {
      const response = await api.post('/api/sessions/start', formData, {
        headers: {
          'Content-Type': 'multipart/form-data',
        },
      });

      const { sessionId } = response.data;
      navigate(`/interview/${sessionId}`);
    } catch (err) {
      setError(err.response?.data?.message || 'Failed to start interview session.');
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="min-h-screen bg-slate-950 text-slate-100 flex">
      {/* Sidebar */}
      <aside className="w-64 bg-slate-900 border-r border-slate-800 flex flex-col justify-between p-6">
        <div>
          <div className="text-xl font-bold mb-8 tracking-tight bg-gradient-to-r from-violet-500 to-indigo-500 bg-clip-text text-transparent">Smart Coach</div>
          <nav className="space-y-2">
            <button onClick={() => navigate('/dashboard')} className="w-full text-left px-4 py-2.5 rounded-lg text-slate-400 hover:text-white hover:bg-slate-800 transition">Dashboard</button>
            <button onClick={() => navigate('/upload')} className="w-full text-left px-4 py-2.5 rounded-lg bg-indigo-600/10 text-indigo-400 font-medium">New Session</button>
          </nav>
        </div>
        <button onClick={logout} className="w-full text-left px-4 py-2.5 rounded-lg text-red-400 hover:bg-red-500/10 transition">Logout</button>
      </aside>

      {/* Main Content */}
      <main className="flex-grow p-10 max-w-4xl">
        <h1 className="text-3xl font-extrabold mb-2">New Interview Session</h1>
        <p className="text-slate-400 mb-8">Provide details about the target job and upload your resume to generate relevant questions.</p>

        {error && <div className="bg-red-500/10 border border-red-500 text-red-500 rounded-lg p-4 mb-6">{error}</div>}

        <form onSubmit={handleSubmit} className="space-y-6">
          <div className="bg-slate-900 border border-slate-800 rounded-xl p-6">
            <label className="block text-lg font-semibold mb-2">Upload Resume (PDF)</label>
            <p className="text-sm text-slate-400 mb-4">We will parse your skills, tools, and experience automatically.</p>
            <input
              type="file"
              accept="application/pdf"
              onChange={handleFileChange}
              className="block w-full text-sm text-slate-400
                file:mr-4 file:py-2.5 file:px-4
                file:rounded-lg file:border-0
                file:text-sm file:font-semibold
                file:bg-indigo-600 file:text-white
                file:hover:bg-indigo-500
                file:cursor-pointer"
            />
          </div>

          <div className="bg-slate-900 border border-slate-800 rounded-xl p-6">
            <label className="block text-lg font-semibold mb-2">Job Description</label>
            <p className="text-sm text-slate-400 mb-4">Paste the target job description or requirements detail here.</p>
            <textarea
              required
              rows={8}
              value={jdText}
              onChange={(e) => setJdText(e.target.value)}
              placeholder="Requirements: Experience with Java 17, Spring Boot, building REST APIs, dockerization..."
              className="w-full bg-slate-950 border border-slate-800 rounded-lg px-4 py-3 text-slate-100 focus:outline-none focus:border-indigo-500 transition duration-200"
            />
          </div>

          <button
            type="submit"
            disabled={loading}
            className="px-6 py-3 bg-indigo-600 hover:bg-indigo-500 font-semibold rounded-lg shadow-lg hover:shadow-indigo-500/25 transition duration-200 disabled:opacity-50"
          >
            {loading ? 'Initializing Session...' : 'Start Coaching Session'}
          </button>
        </form>
      </main>
    </div>
  );
};

export default UploadPage;
