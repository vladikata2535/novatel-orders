import { act, renderHook } from '@testing-library/react';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { useEventStream } from './useEventStream';

class FakeEventSource {
  static instances: FakeEventSource[] = [];

  readonly url: string;
  closed = false;
  private readonly listeners = new Map<string, ((event: Event) => void)[]>();

  constructor(url: string) {
    this.url = url;
    FakeEventSource.instances.push(this);
  }

  addEventListener(type: string, listener: (event: Event) => void) {
    this.listeners.set(type, [...(this.listeners.get(type) ?? []), listener]);
  }

  close() {
    this.closed = true;
  }

  emit(type: string, data?: string) {
    const event = data === undefined ? new Event(type) : new MessageEvent(type, { data });
    this.listeners.get(type)?.forEach((listener) => listener(event));
  }

  static latest(): FakeEventSource {
    const latest = FakeEventSource.instances.at(-1);
    if (!latest) {
      throw new Error('No EventSource was opened');
    }
    return latest;
  }
}

describe('useEventStream', () => {
  beforeEach(() => {
    vi.useFakeTimers();
    FakeEventSource.instances = [];
    vi.stubGlobal('EventSource', FakeEventSource);
  });

  afterEach(() => {
    vi.useRealTimers();
    vi.unstubAllGlobals();
  });

  it('goes live when the stream opens and delivers parsed messages', () => {
    const onMessage = vi.fn();
    const { result } = renderHook(() =>
      useEventStream<{ status: string }>({ url: '/stream', eventName: 'order', onMessage }),
    );
    expect(result.current).toBe('connecting');

    act(() => {
      FakeEventSource.latest().emit('open');
      FakeEventSource.latest().emit('order', '{"status":"PAID"}');
    });

    expect(result.current).toBe('live');
    expect(onMessage).toHaveBeenCalledWith({ status: 'PAID' });
  });

  it('reconnects after an error with a growing delay', () => {
    renderHook(() => useEventStream({ url: '/stream', eventName: 'order', onMessage: vi.fn() }));
    const first = FakeEventSource.latest();

    act(() => first.emit('error'));
    expect(first.closed).toBe(true);
    expect(FakeEventSource.instances).toHaveLength(1);

    act(() => vi.advanceTimersByTime(1_000));
    expect(FakeEventSource.instances).toHaveLength(2);

    act(() => FakeEventSource.latest().emit('error'));
    act(() => vi.advanceTimersByTime(1_999));
    expect(FakeEventSource.instances).toHaveLength(2);
    act(() => vi.advanceTimersByTime(1));
    expect(FakeEventSource.instances).toHaveLength(3);
  });

  it('falls back to polling after repeated failures', () => {
    const { result } = renderHook(() =>
      useEventStream({ url: '/stream', eventName: 'order', onMessage: vi.fn(), maxFailures: 2 }),
    );

    act(() => FakeEventSource.latest().emit('error'));
    act(() => vi.advanceTimersByTime(1_000));
    act(() => FakeEventSource.latest().emit('error'));

    expect(result.current).toBe('polling');
    act(() => vi.advanceTimersByTime(10_000));
    expect(FakeEventSource.instances).toHaveLength(2);
  });

  it('a successful reconnect resets the failure count', () => {
    const { result } = renderHook(() =>
      useEventStream({ url: '/stream', eventName: 'order', onMessage: vi.fn(), maxFailures: 2 }),
    );

    act(() => FakeEventSource.latest().emit('error'));
    act(() => vi.advanceTimersByTime(1_000));
    act(() => FakeEventSource.latest().emit('open'));
    act(() => FakeEventSource.latest().emit('error'));

    expect(result.current).toBe('connecting');
    expect(FakeEventSource.latest().closed).toBe(true);
  });

  it('closes the stream when the component unmounts', () => {
    const { unmount } = renderHook(() =>
      useEventStream({ url: '/stream', eventName: 'order', onMessage: vi.fn() }),
    );

    unmount();

    expect(FakeEventSource.latest().closed).toBe(true);
  });
});
