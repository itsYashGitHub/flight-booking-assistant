export type BookingStatus = 'CONFIRMED' | 'CANCELLED' | 'COMPLETED';

export interface BookingDetails {
  bookingNumber: string;
  firstName: string;
  lastName: string;
  date: string | null;
  bookingStatus: BookingStatus | null;
  from: string | null;
  to: string | null;
  seatNumber: string | null;
  bookingClass: string | null;
}

export interface ChatMessage {
  id: string;
  role: 'user' | 'assistant' | 'error';
  content: string;
}
