import { useState, useEffect, useRef } from 'react';

const useSpeechRecognition = (onTranscriptChange) => {
  const [isSupported, setIsSupported] = useState(true);
  const [isRecording, setIsRecording] = useState(false);
  const [isPaused, setIsPaused] = useState(false);
  const [status, setStatus] = useState('Idle'); // 'Idle', 'Recording...', 'Paused', 'Finished', or Error Message
  const [transcript, setTranscript] = useState('');
  
  // Audio Playback
  const [audioUrl, setAudioUrl] = useState(null);
  
  // Stats
  const [wordsSpoken, setWordsSpoken] = useState(0);
  const [wpm, setWpm] = useState(0);
  const [pauseCount, setPauseCount] = useState(0);
  const [confidence, setConfidence] = useState(100);

  const recognitionRef = useRef(null);
  const mediaRecorderRef = useRef(null);
  const audioChunksRef = useRef([]);
  const startTimeRef = useRef(null);
  const elapsedMillisRef = useRef(0);
  const lastActiveRef = useRef(null);

  const completedTranscriptRef = useRef('');
  const currentSessionFinalRef = useRef('');
  const errorOccurredRef = useRef(false);

  // Keep latest callbacks/states in refs to avoid re-binding SpeechRecognition event handlers
  const onTranscriptChangeRef = useRef(onTranscriptChange);
  useEffect(() => {
    onTranscriptChangeRef.current = onTranscriptChange;
  }, [onTranscriptChange]);

  const stateRef = useRef({ isRecording, isPaused });
  useEffect(() => {
    stateRef.current = { isRecording, isPaused };
  }, [isRecording, isPaused]);

  // Initialize SpeechRecognition once on mount
  useEffect(() => {
    const SpeechRecognition = window.SpeechRecognition || window.webkitSpeechRecognition;
    if (!SpeechRecognition) {
      console.warn('SpeechRecognition API not found in window object');
      setIsSupported(false);
      setStatus('Voice input is not supported in this browser.');
      return;
    }

    console.log('Initializing SpeechRecognition instance...');
    const rec = new SpeechRecognition();
    rec.continuous = true;
    rec.interimResults = true;
    rec.lang = 'en-US';

    rec.onstart = () => {
      console.log('SpeechRecognition.onstart: Service has started listening');
      errorOccurredRef.current = false;
    };

    rec.onspeechstart = () => {
      console.log('SpeechRecognition.onspeechstart: User has started speaking');
    };

    rec.onspeechend = () => {
      console.log('SpeechRecognition.onspeechend: User has stopped speaking');
    };

    rec.onresult = (event) => {
      console.log('SpeechRecognition.onresult: Received transcript chunk, resultIndex =', event.resultIndex);
      let interimTranscript = '';
      let currentFinalTranscript = '';

      for (let i = 0; i < event.results.length; ++i) {
        if (event.results[i].isFinal) {
          currentFinalTranscript += event.results[i][0].transcript;
          if (event.results[i][0].confidence) {
            setConfidence(Math.round(event.results[i][0].confidence * 100));
          }
        } else {
          interimTranscript += event.results[i][0].transcript;
        }
      }

      currentSessionFinalRef.current = currentFinalTranscript;

      const totalResult = (completedTranscriptRef.current + ' ' + currentFinalTranscript + ' ' + interimTranscript).trim().replace(/\s+/g, ' ');
      console.log('SpeechRecognition.onresult compiled text:', totalResult);
      
      // Update local state and trigger parent callback
      setTranscript(totalResult);
      if (onTranscriptChangeRef.current) {
        onTranscriptChangeRef.current(totalResult);
      }

      // Stats calculation
      const words = totalResult.split(/\s+/).filter(Boolean).length;
      setWordsSpoken(words);

      const now = Date.now();
      if (lastActiveRef.current && now - lastActiveRef.current > 1500) {
        setPauseCount((p) => p + 1);
      }
      lastActiveRef.current = now;

      const totalActiveMillis = elapsedMillisRef.current + (startTimeRef.current ? (now - startTimeRef.current) : 0);
      const minutes = totalActiveMillis / 60000;
      if (minutes > 0.05) {
        setWpm(Math.round(words / minutes));
      } else {
        setWpm(Math.round(words / 0.05));
      }
    };

    rec.onerror = (event) => {
      console.error('SpeechRecognition.onerror event error type:', event.error, 'message:', event.message);
      errorOccurredRef.current = true;
      
      if (event.error === 'network') {
        setStatus('Speech recognition failed: Google/browser speech service is unreachable (Network Error). Please check your connection or use Type Answer mode.');
      } else if (event.error === 'not-allowed') {
        setStatus('Speech recognition failed: Microphone permission denied.');
      } else if (event.error === 'no-speech') {
        // 'no-speech' is non-fatal and fired when there's silence, we don't treat it as terminal error
        errorOccurredRef.current = false;
        console.log('SpeechRecognition: No speech detected recently.');
      } else {
        setStatus(`Speech recognition failed: ${event.error}`);
      }
    };

    rec.onend = () => {
      console.log('SpeechRecognition.onend event called');
      // Access current state via stateRef to prevent stale closures
      const { isRecording: currentRecording, isPaused: currentPaused } = stateRef.current;
      console.log('SpeechRecognition.onend: stateRef check = { isRecording:', currentRecording, ', isPaused:', currentPaused, '}');
      
      // Only attempt restart if we are still recording, not paused, and didn't hit a fatal error
      if (currentRecording && !currentPaused && !errorOccurredRef.current) {
        completedTranscriptRef.current = (completedTranscriptRef.current + ' ' + currentSessionFinalRef.current).trim().replace(/\s+/g, ' ');
        currentSessionFinalRef.current = '';
        try {
          console.log('SpeechRecognition.onend restarting service...');
          rec.start();
        } catch (e) {
          console.error('Failed to restart speech recognition:', e);
        }
      } else {
        console.log('SpeechRecognition.onend: Stopping restart loop because isRecording=false, isPaused=true, or error occurred.');
      }
    };

    recognitionRef.current = rec;

    // Clean up on unmount
    return () => {
      try {
        console.log('Cleaning up SpeechRecognition instance...');
        rec.stop();
      } catch (e) {}
    };
  }, []);

  const startRecording = async (initialText = '') => {
    if (!isSupported) return;
    try {
      console.log('startRecording: Requesting microphone stream...');
      const stream = await navigator.mediaDevices.getUserMedia({ audio: true });
      console.log('startRecording: Microphone stream obtained successfully');
      audioChunksRef.current = [];
      const mediaRecorder = new MediaRecorder(stream);
      
      mediaRecorder.ondataavailable = (event) => {
        if (event.data.size > 0) {
          audioChunksRef.current.push(event.data);
        }
      };

      mediaRecorder.onstop = () => {
        console.log('MediaRecorder stopped. Creating playback URL...');
        const audioBlob = new Blob(audioChunksRef.current, { type: 'audio/webm' });
        const url = URL.createObjectURL(audioBlob);
        setAudioUrl(url);
      };

      mediaRecorderRef.current = mediaRecorder;
      mediaRecorder.start();
      console.log('MediaRecorder started');

      completedTranscriptRef.current = initialText || '';
      currentSessionFinalRef.current = '';
      errorOccurredRef.current = false;

      console.log('Starting SpeechRecognition service...');
      try {
        recognitionRef.current.start();
      } catch (e) {
        console.error('Error starting SpeechRecognition:', e);
      }
      
      setIsRecording(true);
      setIsPaused(false);
      setStatus('Recording...');
      startTimeRef.current = Date.now();
      lastActiveRef.current = Date.now();
      elapsedMillisRef.current = 0;
      setWordsSpoken(0);
      setWpm(0);
      setPauseCount(0);
      setConfidence(100);
      setTranscript(initialText || '');
    } catch (err) {
      console.error('Failed to start recording', err);
      setStatus('Failed to access microphone. Please check permissions.');
    }
  };

  const pauseRecording = () => {
    if (!isRecording || isPaused) return;
    
    console.log('pauseRecording: Stopping SpeechRecognition and pausing MediaRecorder...');
    try {
      recognitionRef.current.stop();
    } catch (e) {}
    if (mediaRecorderRef.current && mediaRecorderRef.current.state === 'recording') {
      mediaRecorderRef.current.pause();
    }
    
    setIsPaused(true);
    setStatus('Paused');
    if (startTimeRef.current) {
      elapsedMillisRef.current += Date.now() - startTimeRef.current;
      startTimeRef.current = null;
    }
  };

  const resumeRecording = () => {
    if (!isRecording || !isPaused) return;

    console.log('resumeRecording: Starting SpeechRecognition and resuming MediaRecorder...');
    errorOccurredRef.current = false;
    try {
      recognitionRef.current.start();
    } catch (e) {}
    if (mediaRecorderRef.current && mediaRecorderRef.current.state === 'paused') {
      mediaRecorderRef.current.resume();
    }

    setIsPaused(false);
    setStatus('Recording...');
    startTimeRef.current = Date.now();
  };

  const stopRecording = () => {
    if (!isRecording) return;

    console.log('stopRecording: Stopping SpeechRecognition and MediaRecorder...');
    try {
      recognitionRef.current.stop();
    } catch (e) {}

    if (mediaRecorderRef.current && mediaRecorderRef.current.state !== 'inactive') {
      mediaRecorderRef.current.stop();
      mediaRecorderRef.current.stream.getTracks().forEach((track) => track.stop());
    }

    setIsRecording(false);
    setIsPaused(false);
    setStatus('Finished');
    if (startTimeRef.current) {
      elapsedMillisRef.current += Date.now() - startTimeRef.current;
      startTimeRef.current = null;
    }
  };

  const clearRecording = () => {
    stopRecording();
    completedTranscriptRef.current = '';
    currentSessionFinalRef.current = '';
    errorOccurredRef.current = false;
    setTranscript('');
    setAudioUrl(null);
    setWordsSpoken(0);
    setWpm(0);
    setPauseCount(0);
    setStatus('Idle');
  };

  const deleteRecording = () => {
    setAudioUrl(null);
  };

  return {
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
  };
};

export default useSpeechRecognition;
