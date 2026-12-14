import React, { useState, useEffect } from 'react';
import { useParams, useNavigate } from 'react-router-dom';
import api from '../api/axios';
import { useAuth } from '../context/AuthContext';
import useSpeechRecognition from '../hooks/useSpeechRecognition';
import Timer from '../components/Timer';
import Waveform from '../components/Waveform';

const InterviewPage = () => {
  const { sessionId } = useParams();
  const [questions, setQuestions] = useState([]);
  const [currentIndex, setCurrentIndex] = useState(0);
  const [answer, setAnswer] = useState('');
  const [loading, setLoading] = useState(true);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState('');
  const [evaluation, setEvaluation] = useState(null);
  
  // Dual Answer Mode State
  const [mode, setMode] = useState('type'); // 'type' | 'speak'
  
  const navigate = useNavigate();
  const { logout } = useAuth();

  // Instantiate Voice Speech Recognition Hook
  const {
    isSupported,
    isRecording,
    isPaused,
    status,
    transcript,
    audioUrl,
    wordsSpoken,
    wpm,
    pauseCount,
    confidence,
    startRecording,
    pauseRecording,
    resumeRecording,
    stopRecording,
    clearRecording,
    deleteRecording
  } = useSpeechRecognition((newText) => {
    setAnswer(newText);
  });

  useEffect(() => {
    const fetchOrGenerateQuestions = async () => {
      try {
        const res = await api.post('/api/questions/generate', { sessionId });
        setQuestions(res.data);
      } catch (err) {
        setError('Failed to load interview questions.');
      } finally {
        setLoading(false);
      }
    };
    fetchOrGenerateQuestions();
  }, [sessionId]);

  const handleAnswerSubmit = async () => {
    // Stop recording first if submitting while recording
    if (isRecording) {
      stopRecording();
    }
    if (!answer.trim()) return;
    setSubmitting(true);
    setError('');
    setEvaluation(null);

    try {
      const res = await api.post('/api/answers/submit', {
        questionId: questions[currentIndex].id,
        answerText: answer
      });
      setEvaluation(res.data);
    } catch (err) {
      setError('Failed to evaluate answer. Please try again.');
    } finally {
      setSubmitting(false);
    }
  };

  const handleNext = () => {
    setEvaluation(null);
    setAnswer('');
    clearRecording();
    if (currentIndex < questions.length - 1) {
      setCurrentIndex(currentIndex + 1);
    } else {
      navigate(`/gaps/${sessionId}`);
    }
  };

  const clearCurrentAnswer = () => {
    setAnswer('');
    clearRecording();
  };

  const handleTimerUp = () => {
    handleAnswerSubmit();
  };

  if (loading) {
    return (
      <div className="min-h-screen bg-slate-950 text-slate-100 flex items-center justify-center">
        <div className="text-xl animate-pulse">Generating custom interview questions...</div>
      </div>
    );
  }

  const currentQuestion = questions[currentIndex];

  return (
    <div className="min-h-screen bg-slate-950 text-slate-100 flex">
      {/* Sidebar */}
      <aside className="w-64 bg-slate-900/40 border-r border-slate-800/80 backdrop-blur-xl flex flex-col justify-between p-6">
        <div>
          <div className="text-xl font-bold mb-8 tracking-tight bg-gradient-to-r from-violet-400 to-indigo-400 bg-clip-text text-transparent">Smart Coach</div>
          <nav className="space-y-2">
            <button onClick={() => navigate('/dashboard')} className="w-full text-left px-4 py-2.5 rounded-lg text-slate-400 hover:text-white hover:bg-slate-800/50 transition">Dashboard</button>
            <button onClick={() => navigate('/upload')} className="w-full text-left px-4 py-2.5 rounded-lg text-slate-400 hover:text-white hover:bg-slate-800/50 transition">New Session</button>
          </nav>
        </div>
        <button onClick={logout} className="w-full text-left px-4 py-2.5 rounded-lg text-red-400 hover:bg-red-500/10 transition">Logout</button>
      </aside>

      {/* Main Content */}
      <main className="flex-grow p-10 max-w-5xl mx-auto flex flex-col space-y-8">
        {/* Header bar with glassmorphism */}
        <div className="flex justify-between items-center bg-slate-900/40 border border-slate-800/80 backdrop-blur-xl rounded-2xl p-4 shadow-xl">
          <div className="flex flex-col">
            <span className="text-xs font-semibold text-indigo-400 uppercase tracking-widest">Question {currentIndex + 1} of {questions.length}</span>
            <span className="text-sm font-medium text-slate-300 mt-1">{currentQuestion?.category}</span>
          </div>
          <Timer initialMinutes={15} onTimeUp={handleTimerUp} isActive={!evaluation && !loading} />
        </div>

        {/* Question Panel */}
        <div className="bg-slate-900/30 border border-slate-800/55 backdrop-blur-lg rounded-2xl p-8 shadow-2xl relative overflow-hidden">
          <div className="absolute top-0 left-0 w-full h-[2px] bg-gradient-to-r from-violet-500 via-indigo-500 to-cyan-500" />
          <h2 className="text-xl md:text-2xl font-bold text-slate-100 leading-relaxed">
            {currentQuestion?.questionText}
          </h2>
        </div>

        {/* Evaluation Dashboard Card */}
        {evaluation && (
          <div className="bg-slate-900/50 border border-slate-800/80 backdrop-blur-xl rounded-2xl p-8 shadow-2xl space-y-8 animate-fadeIn">
            <div className="flex items-center justify-between border-b border-slate-800/80 pb-6">
              <div>
                <h3 className="text-2xl font-bold bg-gradient-to-r from-violet-400 to-indigo-400 bg-clip-text text-transparent">Evaluation Analysis</h3>
                <p className="text-slate-400 text-sm mt-1">Detailed review of your answer</p>
              </div>
              <div className="flex flex-col items-center bg-slate-900/80 border border-slate-800 rounded-xl px-5 py-3 text-center">
                <div className="text-3xl font-extrabold text-indigo-400">{evaluation.aiScore || evaluation.score || 0}/10</div>
                <div className="text-[10px] text-slate-500 font-semibold uppercase tracking-wider mt-0.5">Overall Score</div>
              </div>
            </div>

            {/* Score Grid */}
            <div className="grid grid-cols-2 md:grid-cols-5 gap-4">
              {[
                { label: 'Technical Accuracy', val: evaluation.technicalAccuracy },
                { label: 'Communication', val: evaluation.communicationScore },
                { label: 'Confidence Score', val: evaluation.confidenceScore },
                { label: 'Grammar Score', val: evaluation.grammarScore },
                { label: 'Completeness', val: evaluation.completeness }
              ].map((item, idx) => (
                <div key={idx} className="bg-slate-950/40 border border-slate-800/60 rounded-xl p-4 flex flex-col justify-between">
                  <span className="text-xs text-slate-400 font-medium leading-tight">{item.label}</span>
                  <div className="flex items-baseline space-x-1 mt-2">
                    <span className="text-xl font-bold text-slate-200">{item.val != null ? item.val : 5}</span>
                    <span className="text-xs text-slate-600">/10</span>
                  </div>
                </div>
              ))}
            </div>

            {/* AI Feedback & Details */}
            <div className="space-y-6">
              <div>
                <h4 className="font-semibold text-slate-200 mb-2 text-sm">Feedback Overview</h4>
                <p className="text-slate-300 leading-relaxed text-sm bg-slate-950/20 border border-slate-800/50 rounded-xl p-4">
                  {evaluation.aiFeedback || evaluation.feedback}
                </p>
              </div>

              {/* Grid of lists */}
              <div className="grid grid-cols-1 md:grid-cols-3 gap-6">
                {/* Keywords Used */}
                <div className="bg-slate-950/30 border border-slate-800/50 rounded-xl p-5">
                  <h5 className="text-xs font-semibold text-emerald-400 uppercase tracking-wider mb-3">Keywords Detected</h5>
                  {evaluation.technicalKeywordsUsed && evaluation.technicalKeywordsUsed.length > 0 ? (
                    <div className="flex flex-wrap gap-2">
                      {evaluation.technicalKeywordsUsed.map((kw, i) => (
                        <span key={i} className="px-2 py-1 bg-emerald-500/10 border border-emerald-500/25 rounded-md text-xs text-emerald-300">{kw}</span>
                      ))}
                    </div>
                  ) : (
                    <span className="text-xs text-slate-500">None detected</span>
                  )}
                </div>

                {/* Missing Concepts */}
                <div className="bg-slate-950/30 border border-slate-800/50 rounded-xl p-5">
                  <h5 className="text-xs font-semibold text-rose-400 uppercase tracking-wider mb-3">Missing Concepts</h5>
                  {evaluation.missingConcepts && evaluation.missingConcepts.length > 0 ? (
                    <ul className="list-disc list-inside space-y-1 text-xs text-rose-300/90">
                      {evaluation.missingConcepts.map((item, i) => (
                        <li key={i}>{item}</li>
                      ))}
                    </ul>
                  ) : (
                    <span className="text-xs text-slate-500">All key concepts covered</span>
                  )}
                </div>

                {/* Improvement Suggestions */}
                <div className="bg-slate-950/30 border border-slate-800/50 rounded-xl p-5">
                  <h5 className="text-xs font-semibold text-indigo-400 uppercase tracking-wider mb-3">Suggestions</h5>
                  {evaluation.improvementSuggestions && evaluation.improvementSuggestions.length > 0 ? (
                    <ul className="list-disc list-inside space-y-1 text-xs text-slate-300">
                      {evaluation.improvementSuggestions.map((item, i) => (
                        <li key={i}>{item}</li>
                      ))}
                    </ul>
                  ) : (
                    <span className="text-xs text-slate-500">No suggestions available</span>
                  )}
                </div>
              </div>
            </div>

            <button
              onClick={handleNext}
              className="w-full md:w-auto px-8 py-3 bg-indigo-600 hover:bg-indigo-500 font-semibold rounded-xl transition duration-200 shadow-lg shadow-indigo-600/30"
            >
              {currentIndex < questions.length - 1 ? 'Next Question' : 'View Skill Gap Analysis'}
            </button>
          </div>
        )}

        {/* Input/Recording Panel */}
        {!evaluation && (
          <div className="bg-slate-900/30 border border-slate-800/55 backdrop-blur-lg rounded-2xl p-8 shadow-2xl space-y-6">
            
            {/* Mode Switcher */}
            <div className="flex justify-between items-center">
              <div className="flex space-x-2 bg-slate-950/60 p-1.5 rounded-xl border border-slate-800/80">
                <button
                  onClick={() => setMode('type')}
                  className={`px-4 py-1.5 text-xs font-medium rounded-lg transition-all duration-200 ${
                    mode === 'type' ? 'bg-indigo-600 text-white shadow-md' : 'text-slate-400 hover:text-slate-200'
                  }`}
                >
                  Type Answer
                </button>
                <button
                  onClick={() => setMode('speak')}
                  className={`px-4 py-1.5 text-xs font-medium rounded-lg transition-all duration-200 ${
                    mode === 'speak' ? 'bg-indigo-600 text-white shadow-md' : 'text-slate-400 hover:text-slate-200'
                  }`}
                >
                  Speak Answer
                </button>
              </div>

              {mode === 'speak' && !isSupported && (
                <span className="text-xs text-rose-400 font-medium">
                  Voice input is not supported in this browser.
                </span>
              )}
            </div>

            {/* Input area */}
            <div className="relative">
              <textarea
                rows={7}
                value={answer}
                onChange={(e) => setAnswer(e.target.value)}
                placeholder={mode === 'speak' ? "Spoken words will automatically appear here..." : "Type your response here..."}
                className="w-full bg-slate-950/40 border border-slate-800/60 rounded-xl px-5 py-4 text-slate-100 placeholder-slate-600 focus:outline-none focus:border-indigo-500/80 transition duration-200 text-base leading-relaxed"
              />
              
              {/* Floating Mic Button beside the textbox for quick activation */}
              {mode === 'speak' && isSupported && (
                <button
                  onClick={isRecording ? stopRecording : () => startRecording(answer)}
                  className={`absolute right-4 bottom-4 p-3 rounded-full transition-all duration-200 shadow-md ${
                    isRecording 
                      ? 'bg-rose-600 hover:bg-rose-500 animate-pulse text-white' 
                      : 'bg-slate-800 hover:bg-slate-700 text-slate-300'
                  }`}
                  title={isRecording ? "Stop Recording" : "Start Voice Recording"}
                >
                  <svg xmlns="http://www.w3.org/2000/svg" className="h-5 w-5" fill="none" viewBox="0 0 24 24" stroke="currentColor">
                    <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M19 11a7 7 0 01-7 7m0 0a7 7 0 01-7-7m7 7v4m0 0H8m4 0h4m-4-8a3 3 0 01-3-3V5a3 3 0 116 0v6a3 3 0 01-3 3z" />
                  </svg>
                </button>
              )}
            </div>

            {/* Speaking / Audio waveform visualization panel */}
            {mode === 'speak' && isSupported && isRecording && (
              <div className="bg-slate-950/30 border border-slate-800/50 rounded-xl p-5 text-center space-y-3">
                <span className="text-xs text-indigo-400 font-semibold uppercase tracking-widest animate-pulse">
                  {isPaused ? 'Paused' : 'Listening...'}
                </span>
                <Waveform isListening={!isPaused} />
              </div>
            )}

            {/* Voice Recording Controls Dashboard */}
            {mode === 'speak' && isSupported && (
              <div className="flex flex-col md:flex-row md:items-center justify-between gap-4 bg-slate-950/40 border border-slate-800/60 rounded-xl p-5 shadow-inner">
                {/* Control Actions */}
                <div className="flex flex-wrap gap-2.5">
                  <button
                    onClick={() => startRecording(answer)}
                    disabled={isRecording}
                    className="flex items-center space-x-1.5 px-4 py-2 bg-indigo-600 hover:bg-indigo-500 disabled:opacity-30 disabled:hover:bg-indigo-600 text-xs font-semibold rounded-lg shadow-sm transition"
                  >
                    <span>🎤 Start</span>
                  </button>

                  <button
                    onClick={pauseRecording}
                    disabled={!isRecording || isPaused}
                    className="flex items-center space-x-1.5 px-4 py-2 bg-slate-800 hover:bg-slate-700 disabled:opacity-30 disabled:hover:bg-slate-800 text-xs font-semibold rounded-lg border border-slate-700 transition"
                  >
                    <span>⏸ Pause</span>
                  </button>

                  <button
                    onClick={resumeRecording}
                    disabled={!isRecording || !isPaused}
                    className="flex items-center space-x-1.5 px-4 py-2 bg-slate-800 hover:bg-slate-700 disabled:opacity-30 disabled:hover:bg-slate-800 text-xs font-semibold rounded-lg border border-slate-700 transition"
                  >
                    <span>▶ Resume</span>
                  </button>

                  <button
                    onClick={stopRecording}
                    disabled={!isRecording}
                    className="flex items-center space-x-1.5 px-4 py-2 bg-rose-600 hover:bg-rose-500 disabled:opacity-30 disabled:hover:bg-rose-600 text-xs font-semibold rounded-lg shadow-sm transition"
                  >
                    <span>⏹ Stop</span>
                  </button>

                  <button
                    onClick={clearCurrentAnswer}
                    className="flex items-center space-x-1.5 px-4 py-2 bg-slate-900 hover:bg-slate-800 text-xs font-semibold rounded-lg border border-slate-800 transition"
                  >
                    <span>🗑 Clear</span>
                  </button>
                </div>

                {/* Status Badge */}
                <div className="flex items-center space-x-2">
                  <span className="text-xs text-slate-500 font-medium">Status:</span>
                  <span className="flex items-center space-x-1 text-xs font-semibold text-slate-300">
                    <span className={`w-2 h-2 rounded-full ${
                      status.startsWith('Recording') ? 'bg-emerald-500 animate-pulse' :
                      status.startsWith('Paused') ? 'bg-amber-500' :
                      status.startsWith('Finished') ? 'bg-slate-500' : 'bg-slate-700'
                    }`} />
                    <span>{status}</span>
                  </span>
                </div>
              </div>
            )}

            {/* Speech Quality Metrics Panel */}
            {mode === 'speak' && isSupported && (wordsSpoken > 0 || status === 'Finished') && (
              <div className="bg-slate-950/20 border border-slate-800/40 rounded-xl p-5 space-y-3">
                <h4 className="text-xs font-bold text-slate-400 uppercase tracking-widest mb-1">Speech Quality Metrics</h4>
                <div className="grid grid-cols-2 md:grid-cols-4 gap-4">
                  <div className="bg-slate-950/40 border border-slate-900 rounded-lg p-3">
                    <div className="text-[10px] text-slate-500 uppercase tracking-wider font-semibold">Words Spoken</div>
                    <div className="text-lg font-bold text-slate-200 mt-1">{wordsSpoken}</div>
                  </div>
                  <div className="bg-slate-950/40 border border-slate-900 rounded-lg p-3">
                    <div className="text-[10px] text-slate-500 uppercase tracking-wider font-semibold">Speaking Speed</div>
                    <div className="text-lg font-bold text-slate-200 mt-1">{wpm} <span className="text-xs text-slate-500">WPM</span></div>
                  </div>
                  <div className="bg-slate-950/40 border border-slate-900 rounded-lg p-3">
                    <div className="text-[10px] text-slate-500 uppercase tracking-wider font-semibold">Pause Count</div>
                    <div className="text-lg font-bold text-slate-200 mt-1">{pauseCount}</div>
                  </div>
                  <div className="bg-slate-950/40 border border-slate-900 rounded-lg p-3">
                    <div className="text-[10px] text-slate-500 uppercase tracking-wider font-semibold">Confidence</div>
                    <div className="text-lg font-bold text-slate-200 mt-1">{confidence}%</div>
                  </div>
                </div>
              </div>
            )}

            {/* Audio Playback Controls */}
            {mode === 'speak' && audioUrl && (
              <div className="flex flex-col md:flex-row md:items-center justify-between gap-4 bg-slate-950/30 border border-slate-800/50 rounded-xl p-5">
                <div className="flex items-center space-x-3">
                  <span className="text-xs font-semibold text-slate-400">Audio playback:</span>
                  <audio src={audioUrl} controls className="h-9 max-w-[240px] md:max-w-xs focus:outline-none" />
                </div>
                <div className="flex items-center space-x-2">
                  <a
                    href={audioUrl}
                    download={`interview-answer-q${currentIndex + 1}.webm`}
                    className="px-3.5 py-1.5 bg-slate-800 hover:bg-slate-700 text-xs font-semibold rounded-lg border border-slate-700 transition"
                  >
                    Download
                  </a>
                  <button
                    onClick={deleteRecording}
                    className="px-3.5 py-1.5 bg-rose-600/10 hover:bg-rose-600/20 text-rose-400 text-xs font-semibold rounded-lg border border-rose-500/20 transition"
                  >
                    Delete
                  </button>
                </div>
              </div>
            )}

            {/* Action buttons */}
            <div className="flex items-center space-x-4">
              <button
                onClick={handleAnswerSubmit}
                disabled={submitting || !answer.trim()}
                className="px-8 py-3 bg-indigo-600 hover:bg-indigo-500 font-semibold rounded-xl shadow-lg shadow-indigo-600/25 transition duration-200 disabled:opacity-40"
              >
                {submitting ? 'Evaluating...' : 'Submit Answer'}
              </button>
              <button
                onClick={clearCurrentAnswer}
                className="px-5 py-3 bg-slate-900 hover:bg-slate-800 border border-slate-800 font-semibold rounded-xl transition duration-200"
              >
                Clear
              </button>
            </div>
          </div>
        )}

        {error && <div className="bg-red-500/10 border border-red-500 text-red-500 rounded-xl p-4 text-sm mt-4">{error}</div>}
      </main>
    </div>
  );
};

export default InterviewPage;
