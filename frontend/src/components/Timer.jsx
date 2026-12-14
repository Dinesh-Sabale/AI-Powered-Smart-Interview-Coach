import React, { useEffect, useState } from 'react';

const Timer = ({ initialMinutes = 15, onTimeUp, isActive }) => {
  const [secondsLeft, setSecondsLeft] = useState(initialMinutes * 60);

  useEffect(() => {
    setSecondsLeft(initialMinutes * 60);
  }, [initialMinutes]);

  useEffect(() => {
    if (!isActive) return;

    if (secondsLeft <= 0) {
      if (onTimeUp) {
        onTimeUp();
      }
      return;
    }

    const interval = setInterval(() => {
      setSecondsLeft((prev) => prev - 1);
    }, 1000);

    return () => clearInterval(interval);
  }, [secondsLeft, isActive, onTimeUp]);

  const formatTime = () => {
    const minutes = Math.floor(secondsLeft / 60);
    const seconds = secondsLeft % 60;
    return `${minutes.toString().padStart(2, '0')}:${seconds.toString().padStart(2, '0')}`;
  };

  const isLowTime = secondsLeft < 60;

  return (
    <div className={`flex items-center space-x-2 px-4 py-2 rounded-xl bg-slate-900/60 border ${isLowTime ? 'border-red-500/50 text-red-400' : 'border-slate-800/80 text-indigo-400'} backdrop-blur-md shadow-lg transition-all duration-300 font-mono text-lg font-bold`}>
      <span className={`w-2.5 h-2.5 rounded-full ${isLowTime ? 'bg-red-500 animate-pulse' : 'bg-indigo-500 animate-pulse'}`} />
      <span>{formatTime()}</span>
    </div>
  );
};

export default Timer;
