package com.flightbooking.assistant.controller;

import com.flightbooking.assistant.data.BookingDetails;
import com.flightbooking.assistant.services.FlightBookingService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/bookings")
public class BookingController {

	private final FlightBookingService flightBookingService;

	public BookingController(FlightBookingService flightBookingService) {
		this.flightBookingService = flightBookingService;
	}

	@GetMapping
	public List<BookingDetails> getBookings() {
		return flightBookingService.getBookings();
	}

	@PatchMapping("/{bookingNumber}/seat")
	public ResponseEntity<?> updateSeat(@PathVariable String bookingNumber,
			@Valid @RequestBody SeatChangeRequest request) {
		try {
			BookingDetails updated = flightBookingService.changeSeat(bookingNumber, request.firstName(),
					request.lastName(), request.seatNumber().toUpperCase());
			return ResponseEntity.ok(updated);
		} catch (IllegalArgumentException e) {
			return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
		}
	}

	public record SeatChangeRequest(
			@NotBlank String firstName,
			@NotBlank String lastName,
			@NotBlank @Pattern(regexp = "^([1-9]|1[0-2])[A-Fa-f]$", message = "Seat must be between 1A and 12F")
			String seatNumber) {
	}
}
