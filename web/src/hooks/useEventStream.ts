import { useEffect, useRef, useState } from 'react';

export type StreamMode = 'connecting' | 'live' | 'polling';

interface EventStreamOptions<T> {
  url: string;
  eventName: string;
  onMessage: (data: T) => void;
  enabled?: boolean;
  maxFailures?: number;
  retryDelayMs?: number;
}

export function useEventStream<T>({
  url,
  eventName,
  onMessage,
  enabled = true,
  maxFailures = 3,
  retryDelayMs = 1_000,
}: EventStreamOptions<T>): StreamMode {
  const [mode, setMode] = useState<StreamMode>('connecting');
  const handler = useRef(onMessage);

  useEffect(() => {
    handler.current = onMessage;
  }, [onMessage]);

  useEffect(() => {
    if (!enabled) {
      return undefined;
    }
    let source: EventSource | null = null;
    let retryTimer: ReturnType<typeof setTimeout> | undefined;
    let failures = 0;
    let stopped = false;

    const connect = () => {
      setMode('connecting');
      source = new EventSource(url);
      source.addEventListener('open', () => {
        failures = 0;
        setMode('live');
      });
      source.addEventListener(eventName, (event) => {
        handler.current(JSON.parse((event as MessageEvent<string>).data) as T);
      });
      source.addEventListener('error', () => {
        source?.close();
        failures += 1;
        if (stopped) {
          return;
        }
        if (failures >= maxFailures) {
          setMode('polling');
          return;
        }
        setMode('connecting');
        retryTimer = setTimeout(connect, retryDelayMs * failures);
      });
    };

    connect();
    return () => {
      stopped = true;
      clearTimeout(retryTimer);
      source?.close();
    };
  }, [url, eventName, enabled, maxFailures, retryDelayMs]);

  return mode;
}
