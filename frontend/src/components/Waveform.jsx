import React from 'react';

const Waveform = ({ isListening }) => {
  return (
    <div className="flex items-end justify-center space-x-1.5 h-16 w-full max-w-xs mx-auto py-2">
      {[1, 2, 3, 4, 5, 6, 7, 8, 9, 10].map((bar) => {
        // Assign different animation delays for organic look
        const delay = (bar * 0.15).toFixed(2);
        const heightClass = isListening ? 'animate-bounce' : 'h-1.5';
        
        return (
          <div
            key={bar}
            style={{
              animationDelay: `${delay}s`,
              animationDuration: '0.8s'
            }}
            className={`w-1.5 bg-gradient-to-t from-violet-600 to-indigo-400 rounded-full transition-all duration-300 ${
              isListening ? 'h-full opacity-80' : 'h-2 opacity-30'
            }`}
          />
        );
      })}
    </div>
  );
};

export default Waveform;
