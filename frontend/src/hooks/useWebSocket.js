import { useEffect, useRef, useState } from 'react';
import { Client } from '@stomp/stompjs';
import SockJS from 'sockjs-client';

export function useRealtimeSocket(enabled, onMessage) {
  const [connected, setConnected] = useState(false);
  const handlerRef = useRef(onMessage);
  handlerRef.current = onMessage;

  useEffect(() => {
    if (!enabled) {
      setConnected(false);
      return;
    }

    const client = new Client({
      webSocketFactory: () => new SockJS('/ws'),
      reconnectDelay: 4000,
      heartbeatIncoming: 10000,
      heartbeatOutgoing: 10000,
      onConnect: () => {
        setConnected(true);
        client.subscribe('/topic/alerts', (frame) => {
          try {
            const payload = JSON.parse(frame.body);
            handlerRef.current?.('ALERT', payload);
          } catch {
            // ignore malformed frame
          }
        });
        client.subscribe('/topic/rooms', (frame) => {
          try {
            const payload = JSON.parse(frame.body);
            handlerRef.current?.('ROOM', payload);
          } catch {
            // ignore malformed frame
          }
        });
      },
      onDisconnect: () => setConnected(false),
      onWebSocketClose: () => setConnected(false),
      onStompError: () => setConnected(false),
    });

    client.activate();
    return () => {
      client.deactivate();
      setConnected(false);
    };
  }, [enabled]);

  return connected;
}
