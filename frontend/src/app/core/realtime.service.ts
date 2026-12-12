import { Injectable, signal } from '@angular/core';
import { Client, IMessage, StompSubscription } from '@stomp/stompjs';

@Injectable({ providedIn: 'root' })
export class RealtimeService {
  readonly connected = signal(false);
  private client: Client;
  private pendingSubs: Array<{ destination: string; callback: (body: any) => void; active?: StompSubscription }> = [];

  constructor() {
    this.client = new Client({
      brokerURL: 'ws://localhost:8080/ws-native',
      reconnectDelay: 3000,
      heartbeatIncoming: 10000,
      heartbeatOutgoing: 10000,
      onConnect: () => {
        this.connected.set(true);
        for (const sub of this.pendingSubs) {
          if (!sub.active) {
            sub.active = this.client.subscribe(sub.destination, (msg: IMessage) => {
              this.safeDispatch(msg, sub.callback);
            });
          }
        }
      },
      onDisconnect: () => {
        this.connected.set(false);
        this.pendingSubs.forEach(s => (s.active = undefined));
      },
      onWebSocketClose: () => {
        this.connected.set(false);
        this.pendingSubs.forEach(s => (s.active = undefined));
      }
    });
    this.client.activate();
  }

  subscribe(destination: string, callback: (payload: any) => void): () => void {
    const entry: { destination: string; callback: (body: any) => void; active?: StompSubscription } = {
      destination,
      callback
    };
    this.pendingSubs.push(entry);

    if (this.client.connected) {
      entry.active = this.client.subscribe(destination, (msg: IMessage) => {
        this.safeDispatch(msg, callback);
      });
    }

    return () => {
      try {
        entry.active?.unsubscribe();
      } catch {}
      this.pendingSubs = this.pendingSubs.filter(s => s !== entry);
    };
  }

  publish(destination: string, payload: any): void {
    if (!this.client.connected) return;
    this.client.publish({
      destination,
      body: JSON.stringify(payload)
    });
  }

  private safeDispatch(msg: IMessage, callback: (payload: any) => void): void {
    try {
      callback(JSON.parse(msg.body));
    } catch {
      callback(msg.body);
    }
  }
}
