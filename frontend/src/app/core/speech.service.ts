import { Injectable, signal } from '@angular/core';

@Injectable({ providedIn: 'root' })
export class SpeechService {
  readonly isListening = signal(false);
  readonly isSpeaking = signal(false);
  readonly interimTranscript = signal('');
  readonly sttSupported = signal(false);
  readonly speakerEnabled = signal(true);
  readonly lastError = signal<string | null>(null);

  private recognition: any = null;
  private availableVoices: SpeechSynthesisVoice[] = [];

  constructor() {
    const win = window as any;
    const SpeechRec = win.SpeechRecognition || win.webkitSpeechRecognition;
    this.sttSupported.set(Boolean(SpeechRec));

    if ('speechSynthesis' in window) {
      const loadVoices = () => {
        this.availableVoices = window.speechSynthesis.getVoices();
      };
      loadVoices();
      window.speechSynthesis.onvoiceschanged = loadVoices;
    }
  }

  startListening(languageCode: string, onFinalResult: (text: string) => void): void {
    const win = window as any;
    const SpeechRec = win.SpeechRecognition || win.webkitSpeechRecognition;
    if (!SpeechRec) {
      this.lastError.set('Browser Speech Recognition is not supported here. Use the live voice-text input below.');
      return;
    }

    this.stopListening();
    this.lastError.set(null);

    const rec = new SpeechRec();
    rec.lang = languageCode || 'en-IN';
    rec.continuous = true;
    rec.interimResults = true;
    rec.maxAlternatives = 1;

    rec.onstart = () => {
      this.isListening.set(true);
    };

    rec.onresult = (event: any) => {
      let interim = '';
      for (let i = event.resultIndex; i < event.results.length; i++) {
        const transcript = event.results[i][0].transcript;
        if (event.results[i].isFinal) {
          const clean = transcript.trim();
          if (clean) {
            onFinalResult(clean);
          }
          this.interimTranscript.set('');
        } else {
          interim += transcript;
        }
      }
      if (interim) {
        this.interimTranscript.set(interim);
      }
    };

    rec.onerror = (err: any) => {
      if (err?.error !== 'aborted' && err?.error !== 'no-speech') {
        this.lastError.set(`Microphone note: ${err.error}`);
      }
      this.isListening.set(false);
    };

    rec.onend = () => {
      this.isListening.set(false);
      this.interimTranscript.set('');
    };

    this.recognition = rec;
    try {
      rec.start();
    } catch {
      this.isListening.set(false);
    }
  }

  stopListening(): void {
    if (this.recognition) {
      try {
        this.recognition.stop();
      } catch {}
      this.recognition = null;
    }
    this.isListening.set(false);
    this.interimTranscript.set('');
  }

  speak(text: string, languageCode: string): void {
    if (!this.speakerEnabled() || !text?.trim() || !('speechSynthesis' in window)) {
      return;
    }
    try {
      window.speechSynthesis.cancel();
      const utterance = new SpeechSynthesisUtterance(text);
      utterance.lang = languageCode || 'en-IN';
      utterance.rate = 0.98;
      utterance.pitch = 1.0;

      const voice = this.pickBestIndicVoice(languageCode);
      if (voice) {
        utterance.voice = voice;
      }

      utterance.onstart = () => this.isSpeaking.set(true);
      utterance.onend = () => this.isSpeaking.set(false);
      utterance.onerror = () => this.isSpeaking.set(false);

      window.speechSynthesis.speak(utterance);
    } catch {
      this.isSpeaking.set(false);
    }
  }

  stopSpeaking(): void {
    if ('speechSynthesis' in window) {
      window.speechSynthesis.cancel();
    }
    this.isSpeaking.set(false);
  }

  private pickBestIndicVoice(langCode: string): SpeechSynthesisVoice | undefined {
    if (!this.availableVoices.length) {
      this.availableVoices = window.speechSynthesis.getVoices();
    }
    const exact = this.availableVoices.find(v => v.lang.toLowerCase() === langCode.toLowerCase());
    if (exact) return exact;
    const prefix = langCode.split('-')[0].toLowerCase();
    return this.availableVoices.find(v => v.lang.toLowerCase().startsWith(prefix))
      ?? this.availableVoices.find(v => v.lang.toLowerCase().includes('in'));
  }
}
