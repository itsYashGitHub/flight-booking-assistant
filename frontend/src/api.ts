import type { BookingDetails } from './types';

export async function fetchBookings(): Promise<BookingDetails[]> {
  const response = await fetch('/api/bookings');
  if (!response.ok) {
    throw new Error(`Failed to load bookings (${response.status})`);
  }
  return response.json();
}

export async function updateSeat(
  bookingNumber: string,
  firstName: string,
  lastName: string,
  seatNumber: string
): Promise<BookingDetails> {
  const response = await fetch(`/api/bookings/${encodeURIComponent(bookingNumber)}/seat`, {
    method: 'PATCH',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ firstName, lastName, seatNumber }),
  });
  if (!response.ok) {
    const err = await response.json().catch(() => ({}));
    throw new Error(err.error || `Failed to update seat (${response.status})`);
  }
  return response.json();
}

export interface StreamHandlers {
  onToken: (text: string) => void;
  onSeatPicker: (booking: BookingDetails) => void;
  onError: (message: string) => void;
  onDone: () => void;
}

export async function streamChat(
  chatId: string,
  message: string,
  handlers: StreamHandlers,
  signal?: AbortSignal
): Promise<void> {
  const response = await fetch('/api/chat', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      Accept: 'text/event-stream',
    },
    body: JSON.stringify({ chatId, message }),
    signal,
  });

  if (!response.ok || !response.body) {
    throw new Error(`Chat request failed (${response.status})`);
  }

  const reader = response.body.getReader();
  const decoder = new TextDecoder();
  let buffer = '';

  const processBlock = (block: string) => {
    const lines = block.split(/\r?\n/);
    let eventName = 'message';
    const dataLines: string[] = [];

    for (const line of lines) {
      if (line.startsWith('event:')) {
        eventName = line.slice(6).trim();
      } else if (line.startsWith('data:')) {
        dataLines.push(line.slice(5).trimStart());
      }
    }

    if (dataLines.length === 0) return;
    const rawData = dataLines.join('\n');

    try {
      const payload = JSON.parse(rawData);
      if (eventName === 'token' && typeof payload.text === 'string') {
        handlers.onToken(payload.text);
      } else if (eventName === 'seat_picker') {
        handlers.onSeatPicker(payload as BookingDetails);
      } else if (eventName === 'error') {
        handlers.onError(payload.message || 'Something went wrong.');
      } else if (eventName === 'done') {
        handlers.onDone();
      }
    } catch {
      if (eventName === 'token') {
        handlers.onToken(rawData);
      }
    }
  };

  while (true) {
    const { value, done } = await reader.read();
    if (done) break;

    buffer += decoder.decode(value, { stream: true });
    const parts = buffer.split(/\r?\n\r?\n/);
    buffer = parts.pop() ?? '';

    for (const part of parts) {
      if (part.trim()) {
        processBlock(part);
      }
    }
  }

  if (buffer.trim()) {
    processBlock(buffer);
  }
}
