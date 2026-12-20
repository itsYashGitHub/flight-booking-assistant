import { useCallback, useEffect, useState } from 'react';
import { fetchBookings, streamChat, updateSeat } from './api';
import { BookingsTable } from './components/BookingsTable';
import { ChatPanel } from './components/ChatPanel';
import { SeatSelectorModal } from './components/SeatSelectorModal';
import type { BookingDetails, ChatMessage } from './types';

function createId(): string {
  return crypto.randomUUID?.() ?? `${Date.now()}-${Math.random().toString(36).slice(2)}`;
}

export function App() {
  const [chatId, setChatId] = useState<string>(() => createId());
  const [messages, setMessages] = useState<ChatMessage[]>([]);
  const [streaming, setStreaming] = useState(false);

  const [bookings, setBookings] = useState<BookingDetails[]>([]);
  const [bookingsLoading, setBookingsLoading] = useState(true);
  const [bookingsError, setBookingsError] = useState<string | null>(null);

  const [seatPickerBooking, setSeatPickerBooking] = useState<BookingDetails | null>(null);

  const loadBookings = useCallback(async () => {
    setBookingsLoading(true);
    setBookingsError(null);
    try {
      const data = await fetchBookings();
      setBookings(data);
    } catch (e) {
      setBookingsError(e instanceof Error ? e.message : 'Unable to load bookings');
    } finally {
      setBookingsLoading(false);
    }
  }, []);

  useEffect(() => {
    loadBookings();
  }, [loadBookings]);

  const handleSend = useCallback(
    async (text: string) => {
      const userMsg: ChatMessage = { id: createId(), role: 'user', content: text };
      const assistantId = createId();

      setMessages((prev) => [...prev, userMsg]);
      setStreaming(true);

      let assistantCreated = false;

      try {
        await streamChat(chatId, text, {
          onToken: (token) => {
            if (!assistantCreated) {
              assistantCreated = true;
              setMessages((prev) => [
                ...prev,
                { id: assistantId, role: 'assistant', content: token },
              ]);
            } else {
              setMessages((prev) =>
                prev.map((m) =>
                  m.id === assistantId ? { ...m, content: m.content + token } : m
                )
              );
            }
          },
          onSeatPicker: (booking) => {
            setSeatPickerBooking(booking);
          },
          onError: (errMsg) => {
            setMessages((prev) => [
              ...prev,
              { id: createId(), role: 'error', content: `Error: ${errMsg}` },
            ]);
          },
          onDone: () => {
            loadBookings();
          },
        });
      } catch (e) {
        setMessages((prev) => [
          ...prev,
          {
            id: createId(),
            role: 'error',
            content: e instanceof Error ? e.message : 'Failed to connect to chat server.',
          },
        ]);
      } finally {
        setStreaming(false);
      }
    },
    [chatId, loadBookings]
  );

  const handleSeatConfirm = async (seatNumber: string) => {
    if (!seatPickerBooking) return;
    const updated = await updateSeat(
      seatPickerBooking.bookingNumber,
      seatPickerBooking.firstName,
      seatPickerBooking.lastName,
      seatNumber
    );
    setBookings((prev) =>
      prev.map((b) => (b.bookingNumber === updated.bookingNumber ? updated : b))
    );
    setSeatPickerBooking(null);
    setMessages((prev) => [
      ...prev,
      {
        id: createId(),
        role: 'assistant',
        content: `Seat for booking **#${updated.bookingNumber}** (${updated.firstName} ${updated.lastName}) has been updated to **${updated.seatNumber}**.`,
      },
    ]);
  };

  const handleNewChat = () => {
    setChatId(createId());
    setMessages([]);
  };

  return (
    <div className="app-shell">
      <main className="workspace">
        <ChatPanel
          messages={messages}
          streaming={streaming}
          onSend={handleSend}
          onNewChat={handleNewChat}
        />
        <BookingsTable
          bookings={bookings}
          loading={bookingsLoading}
          error={bookingsError}
          onRefresh={loadBookings}
          onSelectSeat={setSeatPickerBooking}
        />
      </main>

      {seatPickerBooking && (
        <SeatSelectorModal
          booking={seatPickerBooking}
          onConfirm={handleSeatConfirm}
          onClose={() => setSeatPickerBooking(null)}
        />
      )}
    </div>
  );
}
