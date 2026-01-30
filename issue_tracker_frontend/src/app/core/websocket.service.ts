import { Injectable } from '@angular/core';
import { Client, IMessage, StompSubscription } from '@stomp/stompjs';
import SockJS from 'sockjs-client';
import { BehaviorSubject } from 'rxjs';

@Injectable({ providedIn: 'root' })
export class WebsocketService {
  private client: Client | null = null;
  private connected$ = new BehaviorSubject(false);

  connect(): void {
    if (this.client) {
      return;
    }
    const client = new Client({
      webSocketFactory: () => new SockJS('/ws'),
      reconnectDelay: 5000,
      heartbeatIncoming: 10000,
      heartbeatOutgoing: 10000
    });

    client.onConnect = () => {
      this.connected$.next(true);
    };

    client.onDisconnect = () => {
      this.connected$.next(false);
    };

    client.activate();
    this.client = client;
  }

  disconnect(): void {
    this.client?.deactivate();
    this.client = null;
    this.connected$.next(false);
  }

  subscribe(topic: string, handler: (message: IMessage) => void): StompSubscription | null {
    if (!this.client) {
      this.connect();
    }
    if (!this.client || !this.client.connected) {
      const sub = this.connected$.subscribe((connected) => {
        if (connected && this.client) {
          this.client.subscribe(topic, handler);
          sub.unsubscribe();
        }
      });
      return null;
    }
    return this.client.subscribe(topic, handler);
  }
}
