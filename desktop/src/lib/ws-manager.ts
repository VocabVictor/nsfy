import { get } from 'svelte/store';
import { handleIncomingNotification } from './message-notifications';
import { connectStateSocket } from './stores/state-sync-client';
import { connectSocket, type SocketConnection } from './socket-client';
import {
  topics, addMessage, setConnected, advancedPreferences, serverToken, normalizeServerUrl,
} from './stores/nsfy';

export function createTopicConnectionManager(hasNotifyPermission: () => boolean) {
  const sockets = new Map<string, SocketConnection>();
  const stateSockets = new Map<string, SocketConnection>();

  async function connectTopicState(server: string, name: string) {
    const key = `${server}/${name}`;
    if (stateSockets.has(key)) return;
    const socket = await connectStateSocket(server, name, () => {
      stateSockets.delete(key);
      setTimeout(() => {
        if (navigator.onLine && get(topics).some(t => t.server === server && t.name === name)) {
          void connectTopicState(server, name);
        }
      }, 5000);
    });
    stateSockets.set(key, socket);
  }

  async function connectTopic(server: string, name: string) {
    const key = `${server}/${name}`;
    void connectTopicState(server, name);
    if (sockets.has(key)) return;
    try {
      const base = normalizeServerUrl(server);
      const url = base.replace(/^http/, 'ws') + `/${name}/ws`;
      const ws = await connectSocket(url, get(advancedPreferences).proxyMode === 'direct', serverToken(server), {
        open: () => setConnected(name, server, true),
        close: () => {
          setConnected(name, server, false);
          sockets.delete(key);
          setTimeout(() => {
            if (navigator.onLine && get(topics).some(t => t.server === server && t.name === name)) {
              void connectTopic(server, name);
            }
          }, 5000);
        },
        error: () => setConnected(name, server, false),
        message: text => {
          try {
            const msg = JSON.parse(text);
            if (!Array.isArray(msg.category)) msg.category = [];
            if (typeof msg.popup !== 'boolean') msg.popup = msg.priority >= 4;
            if (typeof msg.bypassDnd !== 'boolean') msg.bypassDnd = false;
            const viewed = document.visibilityState === 'visible' && document.hasFocus();
            const inserted = addMessage(name, server, msg, viewed);
            handleIncomingNotification(name, server, msg, hasNotifyPermission(), inserted);
          } catch {}
        },
      });
      sockets.set(key, ws);
    } catch {}
  }

  function disconnectTopic(server: string, name: string) {
    const key = `${server}/${name}`;
    sockets.get(key)?.close();
    stateSockets.get(key)?.close();
    sockets.delete(key);
    stateSockets.delete(key);
  }

  function disconnectAll() {
    sockets.forEach(ws => ws.close());
    stateSockets.forEach(ws => ws.close());
    sockets.clear();
    stateSockets.clear();
  }

  return { connectTopic, disconnectTopic, disconnectAll };
}
