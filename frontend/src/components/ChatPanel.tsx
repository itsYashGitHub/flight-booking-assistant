import { useEffect, useRef, useState } from 'react';
import ReactMarkdown from 'react-markdown';
import type { ChatMessage } from '../types';

const SUGGESTIONS = [
  'What are the cancellation fees for Economy vs Business?',
  'Check booking 103 for Michael Johnson.',
  'I want to change my seat on booking 102.',
];

interface ChatPanelProps {
  messages: ChatMessage[];
  streaming: boolean;
  onSend: (text: string) => void;
  onNewChat: () => void;
}

export function ChatPanel({ messages, streaming, onSend, onNewChat }: ChatPanelProps) {
  const [input, setInput] = useState('');
  const endRef = useRef<HTMLDivElement | null>(null);

  useEffect(() => {
    endRef.current?.scrollIntoView({ behavior: 'smooth' });
  }, [messages, streaming]);

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    const trimmed = input.trim();
    if (!trimmed || streaming) return;
    onSend(trimmed);
    setInput('');
  };

  return (
    <section className="panel chat-panel">
      <div className="panel-header">
        <div className="brand">
          <div className="brand-badge" aria-hidden="true">✈</div>
          <div>
            <h2>Funnair Assistant</h2>
            <p className="panel-subtitle">Gemini · Chroma RAG · Tool Calling</p>
          </div>
        </div>
        <button className="btn secondary small" onClick={onNewChat} disabled={streaming}>
          New Chat
        </button>
      </div>

      <div className="chat-messages">
        {messages.length === 0 ? (
          <div className="chat-empty">
            <div className="chat-empty-icon">✈</div>
            <h3>How can I help with your flight?</h3>
            <p>
              Ask about Funnair policies, check or change bookings, cancel flights, or pick a new seat.
            </p>
            <div className="suggestions">
              {SUGGESTIONS.map((prompt) => (
                <button
                  key={prompt}
                  type="button"
                  className="suggestion-chip"
                  onClick={() => onSend(prompt)}
                >
                  {prompt}
                </button>
              ))}
            </div>
          </div>
        ) : (
          messages.map((msg) => (
            <div key={msg.id} className={`message-row ${msg.role}`}>
              <div className="message-bubble">
                {msg.role === 'assistant' ? (
                  <ReactMarkdown>{msg.content || '…'}</ReactMarkdown>
                ) : (
                  <p>{msg.content}</p>
                )}
              </div>
            </div>
          ))
        )}
        {streaming && messages[messages.length - 1]?.role !== 'assistant' && (
          <div className="message-row assistant">
            <div className="message-bubble typing">
              <span />
              <span />
              <span />
            </div>
          </div>
        )}
        <div ref={endRef} />
      </div>

      <form className="chat-composer" onSubmit={handleSubmit}>
        <input
          type="text"
          value={input}
          onChange={(e) => setInput(e.target.value)}
          placeholder="Message Funnair Assistant…"
          disabled={streaming}
        />
        <button type="submit" className="btn primary" disabled={streaming || !input.trim()}>
          {streaming ? 'Sending…' : 'Send'}
        </button>
      </form>
    </section>
  );
}
