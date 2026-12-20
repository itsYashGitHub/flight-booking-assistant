package com.flightbooking.assistant.controller;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.flightbooking.assistant.data.BookingDetails;
import com.flightbooking.assistant.services.CustomerSupportAssistant;
import com.flightbooking.assistant.services.FlightBookingService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.http.MediaType;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Sinks;

import java.util.Map;

@RestController
@RequestMapping("/api/chat")
public class ChatController {

	private static final Logger logger = LoggerFactory.getLogger(ChatController.class);

	private final CustomerSupportAssistant assistant;
	private final FlightBookingService flightBookingService;
	private final ObjectMapper objectMapper;

	public ChatController(CustomerSupportAssistant assistant, FlightBookingService flightBookingService,
			ObjectMapper objectMapper) {
		this.assistant = assistant;
		this.flightBookingService = flightBookingService;
		this.objectMapper = objectMapper;
	}

	@PostMapping(produces = MediaType.TEXT_EVENT_STREAM_VALUE)
	public Flux<ServerSentEvent<String>> chat(@Valid @RequestBody ChatRequest request) {
		Sinks.Many<ServerSentEvent<String>> uiEvents = Sinks.many().unicast().onBackpressureBuffer();
		SeatPickerTool seatPickerTool = new SeatPickerTool(flightBookingService, uiEvents, objectMapper);

		Flux<ServerSentEvent<String>> tokenStream = assistant
				.chat(request.chatId(), request.message(), seatPickerTool)
				.map(token -> ServerSentEvent.<String>builder()
						.event("token")
						.data(toJson(Map.of("text", token)))
						.build())
				.doOnComplete(uiEvents::tryEmitComplete)
				.doOnError(error -> {
					logger.error("Chat stream failed", error);
					uiEvents.tryEmitComplete();
				})
				.onErrorResume(error -> Flux.just(ServerSentEvent.<String>builder()
						.event("error")
						.data(toJson(Map.of("message", error.getMessage() != null ? error.getMessage() : "Unexpected error")))
						.build()));

		return Flux.merge(tokenStream, uiEvents.asFlux())
				.concatWithValues(ServerSentEvent.<String>builder().event("done").data("{}").build());
	}

	private String toJson(Object value) {
		try {
			return objectMapper.writeValueAsString(value);
		} catch (JsonProcessingException e) {
			return "{}";
		}
	}

	public record ChatRequest(@NotBlank String chatId, @NotBlank String message) {
	}

	public class SeatPickerTool {

		private final FlightBookingService bookingService;
		private final Sinks.Many<ServerSentEvent<String>> uiEvents;
		private final ObjectMapper mapper;

		public SeatPickerTool(FlightBookingService bookingService, Sinks.Many<ServerSentEvent<String>> uiEvents,
				ObjectMapper mapper) {
			this.bookingService = bookingService;
			this.uiEvents = uiEvents;
			this.mapper = mapper;
		}

		@Tool(description = "Open the interactive visual seat selector popup so the user can pick a new seat. Use this whenever a user wants to change or pick a seat without specifying an exact seat number.")
		public String requestSeatSelection(String bookingNumber, String firstName, String lastName) {
			BookingDetails booking = bookingService.getBookingDetails(bookingNumber, firstName, lastName);
			try {
				uiEvents.tryEmitNext(ServerSentEvent.<String>builder()
						.event("seat_picker")
						.data(mapper.writeValueAsString(booking))
						.build());
			} catch (JsonProcessingException e) {
				logger.warn("Failed to serialize seat_picker event", e);
			}
			return "An interactive seat selector popup has been opened for booking " + bookingNumber
					+ " (passenger: " + firstName + " " + lastName + ", current seat: " + booking.seatNumber()
					+ "). Tell the user to choose their preferred seat from the popup.";
		}
	}
}
