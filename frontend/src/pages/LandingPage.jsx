import React from 'react';
import { Link } from 'react-router-dom';

const LandingPage = () => {
  return (
    <div className="min-h-screen bg-slate-950 text-slate-100 flex flex-col justify-between">
      <header className="max-w-7xl mx-auto w-full px-6 py-6 flex items-center justify-between">
        <div className="flex items-center space-x-2 text-xl font-bold tracking-tight">
          <span className="bg-gradient-to-r from-violet-500 to-indigo-500 bg-clip-text text-transparent">Smart</span>
          <span>Interview Coach</span>
        </div>
        <div className="space-x-4">
          <Link to="/login" className="px-4 py-2 text-slate-300 hover:text-white transition duration-200">Login</Link>
          <Link to="/register" className="px-5 py-2 bg-indigo-600 hover:bg-indigo-500 rounded-lg text-white font-medium shadow-lg hover:shadow-indigo-500/20 transition duration-200">Register</Link>
        </div>
      </header>

      <main className="max-w-4xl mx-auto px-6 py-20 text-center flex-grow flex flex-col justify-center items-center">
        <h1 className="text-5xl md:text-6xl font-extrabold tracking-tight mb-6">
          Nail Your Next Interview with <br />
          <span className="bg-gradient-to-r from-violet-400 to-indigo-400 bg-clip-text text-transparent">AI-Powered Mock Coaching</span>
        </h1>
        <p className="text-lg text-slate-400 max-w-2xl mb-8 leading-relaxed">
          Upload your resume, paste the target job description, generate tailored technical questions, and receive detailed scoring and skill gap insights from our advanced AI engine.
        </p>
        <div className="flex flex-col sm:flex-row space-y-4 sm:space-y-0 sm:space-x-4">
          <Link to="/register" className="px-8 py-3.5 bg-gradient-to-r from-violet-600 to-indigo-600 hover:from-violet-500 hover:to-indigo-500 text-white font-semibold rounded-xl shadow-xl hover:shadow-indigo-500/25 transition duration-200">
            Get Started Free
          </Link>
        </div>
      </main>

      <footer className="border-t border-slate-900 py-8 text-center text-sm text-slate-600">
        &copy; {new Date().getFullYear()} AI-Powered Smart Interview Coach. All rights reserved.
      </footer>
    </div>
  );
};

export default LandingPage;
