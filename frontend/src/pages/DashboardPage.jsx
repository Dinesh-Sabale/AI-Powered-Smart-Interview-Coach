import React, { useState, useEffect } from 'react';
import { useNavigate } from 'react-router-dom';
import {
  ResponsiveContainer,
  AreaChart,
  Area,
  XAxis,
  YAxis,
  Tooltip,
  BarChart,
  Bar,
  LineChart,
  Line,
  CartesianGrid
} from 'recharts';
import api from '../api/axios';
import { useAuth } from '../context/AuthContext';

const DashboardPage = () => {
  const [sessions, setSessions] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const navigate = useNavigate();
  const { user, logout } = useAuth();

  useEffect(() => {
    const fetchSessions = async () => {
      try {
        const res = await api.get('/api/sessions');
        setSessions(res.data);
      } catch (err) {
        setError('Failed to fetch session history.');
      } finally {
        setLoading(false);
      }
    };
    fetchSessions();
  }, []);

  // Format chart data chronologically (oldest to newest)
  const chartData = [...sessions].reverse().map((s, index) => ({
    name: `Session ${index + 1}`,
    score: s.overallScore || 0,
    matchPercentage: s.matchPercentage || 0,
  }));

  return (
    <div className="min-h-screen bg-slate-950 text-slate-100 flex">
      {/* Sidebar */}
      <aside className="w-64 bg-slate-900 border-r border-slate-800 flex flex-col justify-between p-6">
        <div>
          <div className="text-xl font-bold mb-8 tracking-tight bg-gradient-to-r from-violet-500 to-indigo-500 bg-clip-text text-transparent">Smart Coach</div>
          <nav className="space-y-2">
            <button onClick={() => navigate('/dashboard')} className="w-full text-left px-4 py-2.5 rounded-lg bg-indigo-600/10 text-indigo-400 font-medium">Dashboard</button>
            <button onClick={() => navigate('/upload')} className="w-full text-left px-4 py-2.5 rounded-lg text-slate-400 hover:text-white hover:bg-slate-800 transition">New Session</button>
          </nav>
        </div>
        <button onClick={logout} className="w-full text-left px-4 py-2.5 rounded-lg text-red-400 hover:bg-red-500/10 transition">Logout</button>
      </aside>

      {/* Main Content */}
      <main className="flex-grow p-10 max-w-5xl">
        <header className="flex justify-between items-center mb-8">
          <div>
            <h1 className="text-3xl font-extrabold">Welcome back, {user?.name || 'User'}</h1>
            <p className="text-slate-400">Here are your interview preparation stats and history.</p>
          </div>
          <button
            onClick={() => navigate('/upload')}
            className="px-5 py-2.5 bg-indigo-600 hover:bg-indigo-500 text-white font-semibold rounded-lg shadow-lg hover:shadow-indigo-500/20 transition duration-200"
          >
            Start New Session
          </button>
        </header>

        {error && <div className="bg-red-500/10 border border-red-500 text-red-500 rounded-lg p-4 mb-6">{error}</div>}

        {loading ? (
          <div className="text-slate-400">Loading history...</div>
        ) : sessions.length === 0 ? (
          <div className="bg-slate-900 border border-slate-800 rounded-xl p-8 text-center text-slate-400">
            <p className="mb-4">You have not conducted any coaching sessions yet.</p>
            <button onClick={() => navigate('/upload')} className="text-indigo-400 hover:underline">Start your first session &rarr;</button>
          </div>
        ) : (
          <div className="space-y-8">
            {/* Visual Analytics Charts Section */}
            <div className="grid gap-6 md:grid-cols-3">
              {/* Chart 1: Session Scores */}
              <div className="bg-slate-900 border border-slate-800 rounded-xl p-5">
                <h4 className="font-bold text-sm text-slate-300 mb-4">Session Scores (0-10)</h4>
                <div className="h-48 w-full">
                  <ResponsiveContainer width="100%" height="100%">
                    <BarChart data={chartData}>
                      <XAxis dataKey="name" stroke="#64748B" fontSize={11} tickLine={false} />
                      <YAxis domain={[0, 10]} stroke="#64748B" fontSize={11} tickLine={false} />
                      <Tooltip contentStyle={{ backgroundColor: '#1E293B', border: '1px solid #334155', borderRadius: '8px' }} />
                      <Bar dataKey="score" fill="#6366F1" radius={[4, 4, 0, 0]} />
                    </BarChart>
                  </ResponsiveContainer>
                </div>
              </div>

              {/* Chart 2: Improvement Trend */}
              <div className="bg-slate-900 border border-slate-800 rounded-xl p-5">
                <h4 className="font-bold text-sm text-slate-300 mb-4">Improvement Trend</h4>
                <div className="h-48 w-full">
                  <ResponsiveContainer width="100%" height="100%">
                    <LineChart data={chartData}>
                      <CartesianGrid stroke="#334155" strokeDasharray="3 3" vertical={false} />
                      <XAxis dataKey="name" stroke="#64748B" fontSize={11} tickLine={false} />
                      <YAxis domain={[0, 10]} stroke="#64748B" fontSize={11} tickLine={false} />
                      <Tooltip contentStyle={{ backgroundColor: '#1E293B', border: '1px solid #334155', borderRadius: '8px' }} />
                      <Line type="monotone" dataKey="score" stroke="#8B5CF6" strokeWidth={3} activeDot={{ r: 6 }} />
                    </LineChart>
                  </ResponsiveContainer>
                </div>
              </div>

              {/* Chart 3: Skill Match % */}
              <div className="bg-slate-900 border border-slate-800 rounded-xl p-5">
                <h4 className="font-bold text-sm text-slate-300 mb-4">Skill Match %</h4>
                <div className="h-48 w-full">
                  <ResponsiveContainer width="100%" height="100%">
                    <AreaChart data={chartData}>
                      <XAxis dataKey="name" stroke="#64748B" fontSize={11} tickLine={false} />
                      <YAxis domain={[0, 100]} stroke="#64748B" fontSize={11} tickLine={false} />
                      <Tooltip contentStyle={{ backgroundColor: '#1E293B', border: '1px solid #334155', borderRadius: '8px' }} />
                      <Area type="monotone" dataKey="matchPercentage" stroke="#10B981" fill="#10B981" fillOpacity={0.15} strokeWidth={2} />
                    </AreaChart>
                  </ResponsiveContainer>
                </div>
              </div>
            </div>

            {/* Sessions List */}
            <div className="space-y-4">
              <h3 className="text-xl font-bold">Past Sessions</h3>
              <div className="grid gap-4 md:grid-cols-2">
                {sessions.map((session) => (
                  <div key={session.sessionId} className="bg-slate-900 border border-slate-800 rounded-xl p-6 flex flex-col justify-between hover:border-slate-700 transition">
                    <div>
                      <div className="flex justify-between items-start mb-4">
                        <h4 className="font-bold text-lg text-slate-200 line-clamp-1">Session: {session.sessionId.substring(0, 8)}</h4>
                        <span className="text-xs text-slate-500">{new Date(session.createdAt).toLocaleDateString()}</span>
                      </div>
                      <p className="text-slate-400 text-sm line-clamp-3 mb-6">
                        <strong>JD Focus:</strong> {session.jdText}
                      </p>
                    </div>
                    <div className="flex justify-between items-center pt-4 border-t border-slate-800">
                      <div className="flex items-center space-x-4">
                        <div className="flex flex-col">
                          <span className="text-xl font-extrabold text-indigo-400">{session.overallScore !== null ? `${session.overallScore}/10` : 'N/A'}</span>
                          <span className="text-[10px] uppercase text-slate-500 tracking-wider">Score</span>
                        </div>
                        <div className="flex flex-col">
                          <span className="text-xl font-extrabold text-emerald-400">{session.matchPercentage !== null ? `${session.matchPercentage}%` : '0%'}</span>
                          <span className="text-[10px] uppercase text-slate-500 tracking-wider">Match</span>
                        </div>
                      </div>
                      <div className="space-x-2">
                        <button
                          onClick={() => navigate(`/interview/${session.sessionId}`)}
                          className="px-3.5 py-1.5 bg-slate-800 hover:bg-slate-700 border border-slate-700 text-xs rounded-lg transition"
                        >
                          Interview
                        </button>
                        <button
                          onClick={() => navigate(`/gaps/${session.sessionId}`)}
                          className="px-3.5 py-1.5 bg-indigo-600/10 hover:bg-indigo-600/20 text-indigo-400 text-xs rounded-lg transition"
                        >
                          Skill Gaps
                        </button>
                      </div>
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

export default DashboardPage;
