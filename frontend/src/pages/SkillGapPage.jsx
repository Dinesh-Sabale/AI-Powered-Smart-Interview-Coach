import React, { useState, useEffect } from 'react';
import { useParams, useNavigate } from 'react-router-dom';
import api from '../api/axios';
import { useAuth } from '../context/AuthContext';

const SkillGapPage = () => {
  const { sessionId } = useParams();
  const [data, setData] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const navigate = useNavigate();
  const { logout } = useAuth();

  useEffect(() => {
    const fetchSkillGaps = async () => {
      try {
        const res = await api.get(`/api/gaps/${sessionId}`);
        setData(res.data);
      } catch (err) {
        setError('Failed to load skill gap analysis.');
      } finally {
        setLoading(false);
      }
    };
    fetchSkillGaps();
  }, [sessionId]);

  if (loading) {
    return (
      <div className="min-h-screen bg-slate-950 text-slate-100 flex items-center justify-center">
        <div className="text-xl">Analyzing skill match and generating recommendations...</div>
      </div>
    );
  }

  return (
    <div className="min-h-screen bg-slate-950 text-slate-100 flex">
      {/* Sidebar */}
      <aside className="w-64 bg-slate-900 border-r border-slate-800 flex flex-col justify-between p-6">
        <div>
          <div className="text-xl font-bold mb-8 tracking-tight bg-gradient-to-r from-violet-500 to-indigo-500 bg-clip-text text-transparent">Smart Coach</div>
          <nav className="space-y-2">
            <button onClick={() => navigate('/dashboard')} className="w-full text-left px-4 py-2.5 rounded-lg text-slate-400 hover:text-white hover:bg-slate-800 transition">Dashboard</button>
            <button onClick={() => navigate('/upload')} className="w-full text-left px-4 py-2.5 rounded-lg text-slate-400 hover:text-white hover:bg-slate-800 transition">New Session</button>
          </nav>
        </div>
        <button onClick={logout} className="w-full text-left px-4 py-2.5 rounded-lg text-red-400 hover:bg-red-500/10 transition">Logout</button>
      </aside>

      {/* Main Content */}
      <main className="flex-grow p-10 max-w-4xl">
        <header className="flex justify-between items-center mb-8">
          <div>
            <h1 className="text-3xl font-extrabold">Skill Gap Analysis</h1>
            <p className="text-slate-400">Match summary and educational resources for missing skills.</p>
          </div>
          <button
            onClick={() => navigate('/dashboard')}
            className="px-5 py-2.5 bg-slate-800 hover:bg-slate-700 border border-slate-700 text-white font-semibold rounded-lg transition"
          >
            Back to Dashboard
          </button>
        </header>

        {error && <div className="bg-red-500/10 border border-red-500 text-red-500 rounded-lg p-4 mb-6">{error}</div>}

        {data && (
          <div className="space-y-8">
            {/* Match Percentage Card */}
            <div className="bg-slate-900 border border-slate-800 rounded-xl p-8 flex items-center space-x-6">
              <div className="relative flex items-center justify-center">
                <div className="w-24 h-24 rounded-full border-4 border-indigo-600/20 flex items-center justify-center">
                  <span className="text-3xl font-black text-indigo-400">{data.matchPercentage}%</span>
                </div>
              </div>
              <div>
                <h3 className="text-xl font-bold">Resume Match Score</h3>
                <p className="text-slate-400 text-sm mt-1 leading-relaxed">
                  This score is calculated by matching the technical stack, concepts, and requirements in the Job Description against details extracted from your Resume.
                </p>
              </div>
            </div>

            {/* Gaps List */}
            <div className="space-y-4">
              <h3 className="text-xl font-bold">Skills Assessment</h3>
              <div className="bg-slate-900 border border-slate-800 rounded-xl divide-y divide-slate-800 overflow-hidden">
                {data.skillGaps.map((gap) => (
                  <div key={gap.id} className="p-5 flex items-center justify-between">
                    <div>
                      <h4 className="font-bold text-slate-200">{gap.skillName}</h4>
                      {gap.resourceUrl && (
                        <a
                          href={gap.resourceUrl}
                          target="_blank"
                          rel="noopener noreferrer"
                          className="text-xs text-indigo-400 hover:underline mt-1 inline-block"
                        >
                          Recommended Learning Resource &rarr;
                        </a>
                      )}
                    </div>
                    <div className="flex items-center space-x-2">
                      {gap.inResume ? (
                        <span className="px-3 py-1 bg-green-500/10 border border-green-500/20 text-green-400 text-xs font-semibold rounded-full">
                          In Resume
                        </span>
                      ) : (
                        <span className="px-3 py-1 bg-amber-500/10 border border-amber-500/20 text-amber-400 text-xs font-semibold rounded-full">
                          Missing Skill
                        </span>
                      )}
                    </div>
                  </div>
                ))}
              </div>
            </div>
          </div>
        )}
      </main>
    </div>
  );
};

export default SkillGapPage;
