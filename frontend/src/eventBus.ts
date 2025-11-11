import { ref } from 'vue';

type Callback = (...args: any[]) => void;

const listeners = new Map<string, Callback[]>();

export const useEventBus = () => {
  const on = (event: string, callback: Callback) => {
    if (!listeners.has(event)) {
      listeners.set(event, []);
    }
    listeners.get(event)!.push(callback);
  };

  const off = (event: string, callback: Callback) => {
    const callbacks = listeners.get(event);
    if (callbacks) {
      const index = callbacks.indexOf(callback);
      if (index !== -1) {
        callbacks.splice(index, 1);
      }
    }
  };

  const emit = (event: string, ...args: any[]) => {
    const callbacks = listeners.get(event);
    if (callbacks) {
      callbacks.forEach((callback) => {
        callback(...args);
      });
    }
  };

  return { on, off, emit };
};
