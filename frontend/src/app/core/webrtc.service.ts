import { Injectable, inject, signal } from '@angular/core';
import { RealtimeService } from './realtime.service';

@Injectable({ providedIn: 'root' })
export class WebRtcService {
  private realtime = inject(RealtimeService);

  readonly connectionState = signal<'idle' | 'connecting' | 'connected' | 'simulated'>('idle');
  readonly micMuted = signal(false);
  readonly rawAudioDucked = signal(true);

  private pc: RTCPeerConnection | null = null;
  private localStream: MediaStream | null = null;
  private remoteAudioEl: HTMLAudioElement | null = null;
  private unsubSignal: (() => void) | null = null;
  private peerId = 'peer-' + Math.random().toString(36).slice(2, 8);

  async joinSession(sessionCode: string, isInitiator: boolean): Promise<void> {
    this.leaveSession();
    this.connectionState.set('connecting');

    try {
      if (navigator.mediaDevices?.getUserMedia) {
        this.localStream = await navigator.mediaDevices.getUserMedia({ audio: true, video: false });
      }
    } catch {
      // Allow call overlay to work cleanly even when no physical microphone is attached
      this.connectionState.set('simulated');
    }

    try {
      this.pc = new RTCPeerConnection({
        iceServers: [{ urls: 'stun:stun.l.google.com:19302' }]
      });

      if (this.localStream) {
        this.localStream.getTracks().forEach(track => this.pc?.addTrack(track, this.localStream!));
      }

      this.pc.ontrack = (event) => {
        if (!this.remoteAudioEl) {
          this.remoteAudioEl = new Audio();
          this.remoteAudioEl.autoplay = true;
        }
        this.remoteAudioEl.srcObject = event.streams[0];
        this.remoteAudioEl.volume = this.rawAudioDucked() ? 0.12 : 0.9;
        this.connectionState.set('connected');
      };

      this.pc.onicecandidate = (event) => {
        if (event.candidate) {
          this.realtime.publish(`/app/signal/${sessionCode}`, {
            type: 'ICE_CANDIDATE',
            senderId: this.peerId,
            candidate: event.candidate
          });
        }
      };

      this.pc.onconnectionstatechange = () => {
        const state = this.pc?.connectionState;
        if (state === 'connected') this.connectionState.set('connected');
      };

      this.unsubSignal = this.realtime.subscribe(`/topic/signal/${sessionCode}`, async (msg: any) => {
        if (!msg || msg.senderId === this.peerId || !this.pc) return;
        try {
          if (msg.type === 'OFFER' && msg.sdp) {
            await this.pc.setRemoteDescription(new RTCSessionDescription(msg.sdp));
            const answer = await this.pc.createAnswer();
            await this.pc.setLocalDescription(answer);
            this.realtime.publish(`/app/signal/${sessionCode}`, {
              type: 'ANSWER',
              senderId: this.peerId,
              sdp: answer
            });
          } else if (msg.type === 'ANSWER' && msg.sdp) {
            await this.pc.setRemoteDescription(new RTCSessionDescription(msg.sdp));
          } else if (msg.type === 'ICE_CANDIDATE' && msg.candidate) {
            await this.pc.addIceCandidate(new RTCIceCandidate(msg.candidate));
          }
        } catch {}
      });

      if (isInitiator) {
        const offer = await this.pc.createOffer({ offerToReceiveAudio: true });
        await this.pc.setLocalDescription(offer);
        this.realtime.publish(`/app/signal/${sessionCode}`, {
          type: 'OFFER',
          senderId: this.peerId,
          sdp: offer
        });
      }

      // If no second browser tab joins within 1.8s, mark WebRTC bridge ready in AI Voice Bridge mode
      setTimeout(() => {
        if (this.connectionState() === 'connecting') {
          this.connectionState.set('simulated');
        }
      }, 1800);
    } catch {
      this.connectionState.set('simulated');
    }
  }

  toggleMute(): void {
    const next = !this.micMuted();
    this.micMuted.set(next);
    this.localStream?.getAudioTracks().forEach(t => (t.enabled = !next));
  }

  toggleDucking(): void {
    const next = !this.rawAudioDucked();
    this.rawAudioDucked.set(next);
    if (this.remoteAudioEl) {
      this.remoteAudioEl.volume = next ? 0.12 : 0.9;
    }
  }

  leaveSession(): void {
    this.unsubSignal?.();
    this.unsubSignal = null;
    if (this.pc) {
      try { this.pc.close(); } catch {}
      this.pc = null;
    }
    if (this.localStream) {
      this.localStream.getTracks().forEach(t => t.stop());
      this.localStream = null;
    }
    if (this.remoteAudioEl) {
      this.remoteAudioEl.pause();
      this.remoteAudioEl.srcObject = null;
      this.remoteAudioEl = null;
    }
    this.micMuted.set(false);
    this.connectionState.set('idle');
  }
}
