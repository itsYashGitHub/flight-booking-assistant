# Flight Booking Assistant

An AI-powered airline customer support assistant built with **Spring Boot**, **Spring AI**, **Google Gemini**, **Chroma**, **H2 / Spring Data JPA**, and **React**.

## Features

- **RAG with Deduplication**: Answers policy questions (fees, cancellation rules, refunds) from [terms-of-service.txt](src/main/resources/rag/terms-of-service.txt) indexed in **Chroma**, using deterministic chunk IDs and metadata checks so documents are only embedded once.
- **Tool Calling (`@Tool`)**: Looks up flight bookings, updates dates/routes (enforcing a 24-hour cutoff), cancels flights (enforcing a 48-hour cutoff), updates seats directly, or opens an interactive **React seat selector modal** over Server-Sent Events (SSE).
- **Persistent Database (H2 + JPA)**: Stores customers and bookings in a file-backed **H2** database via **Spring Data JPA** (persists across restarts, with built-in console at `/h2-console`).
- **React Streaming Chat UI**: Built with **React 18**, **TypeScript**, and **Vite**, featuring token-by-token streaming responses, Markdown rendering, starter prompt chips, live booking filtering, and an interactive 12-row seat map.
- **Unit & Repository Tests**: JUnit 5 + Mockito tests for business rules (`FlightBookingServiceTest`) and `@DataJpaTest` checks for JPA/H2 queries (`BookingRepositoryTest`).

## Tech Stack

- **Backend**: Java 21, Spring Boot 3.5, Spring Web, Spring Data JPA, H2 Database
- **AI & RAG**: Spring AI 1.1.8 (`spring-ai-starter-model-google-genai`, `spring-ai-starter-model-google-genai-embedding`), Gemini (`gemini-3.5-flash-lite` & `gemini-embedding-001`), Chroma 1.0.0
- **Frontend**: React 18, TypeScript, Vite 6, `react-markdown`
- **Testing**: JUnit 5, Mockito, AssertJ, Spring Data JPA slice tests
- **Build & Infra**: Maven, npm, Docker Compose

## Prerequisites

- **Java 21**
- **Node.js 18+** & **npm**
- **Docker** (for Chroma)
- **Gemini API key** from [Google AI Studio](https://aistudio.google.com/)

## Running Locally

1. **Configure your Gemini API key** — copy `.env.example` to `.env` and add your key (`.env` is gitignored and loaded automatically by Spring Boot):

   ```bash
   cp .env.example .env
   ```

   ```properties
   GEMINI_API_KEY=your-gemini-api-key-here
   ```

2. **Start Chroma**:

   ```bash
   docker compose up -d
   ```

3. **Run the Spring Boot backend** (port `8081`):

   ```bash
   ./mvnw spring-boot:run
   ```

   *(On Windows PowerShell, use `.\mvnw.cmd spring-boot:run`.)*

4. **Run the React frontend** (in a second terminal, port `5173` proxying `/api` to `8081`):

   ```bash
   npm install
   npm run dev
   ```

5. Open **http://localhost:5173** (H2 Console: **http://localhost:8081/h2-console** with JDBC URL `jdbc:h2:file:./data/flightdb`, user `sa`, blank password).

### Single-server build (serve React from Spring Boot)

```bash
npm run build
./mvnw spring-boot:run
```

Then open **http://localhost:8081**.

## Running Tests

```bash
./mvnw test
```

## Example Prompts

- *"What are the cancellation fees for Economy vs Business?"*
- *"Check booking 103 for Michael Johnson."*
- *"I want to change my seat on booking 102."*
- *"Cancel booking 101."* (blocked by the 48-hour policy)
- *"Move booking 104 to next week."*

## Credits

Originally inspired by the Spring AI flight booking demo and Marcus Hellberg's `java-ai-playground`.
