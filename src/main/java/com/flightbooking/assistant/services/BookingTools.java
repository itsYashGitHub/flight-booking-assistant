package com.flightbooking.assistant.services;

import com.flightbooking.assistant.data.BookingDetails;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.core.NestedExceptionUtils;
import org.springframework.stereotype.Service;

@Service
public class BookingTools {

	private static final Logger logger = LoggerFactory.getLogger(BookingTools.class);

	private final FlightBookingService flightBookingService;

	public BookingTools(FlightBookingService flightBookingService) {
		this.flightBookingService = flightBookingService;
	}

	@Tool(description = "Get booking details")
	public BookingDetails getBookingDetails(String bookingNumber, String firstName, String lastName) {
		try {
			return flightBookingService.getBookingDetails(bookingNumber, firstName, lastName);
		} catch (Exception e) {
			logger.warn("Booking details: {}", NestedExceptionUtils.getMostSpecificCause(e).getMessage());
			return new BookingDetails(bookingNumber, firstName, lastName, null, null, null, null, null, null);
		}
	}

	@Tool(description = "Change booking dates and route (airport codes)")
	public void changeBooking(String bookingNumber, String firstName, String lastName, String newDate, String from,
			String to) {
		flightBookingService.changeBooking(bookingNumber, firstName, lastName, newDate, from, to);
	}

	@Tool(description = "Cancel a flight booking")
	public void cancelBooking(String bookingNumber, String firstName, String lastName) {
		flightBookingService.cancelBooking(bookingNumber, firstName, lastName);
	}

	@Tool(description = "Change the seat number directly when the user specifies an exact seat like 4B or 12A")
	public BookingDetails changeSeat(String bookingNumber, String firstName, String lastName, String newSeatNumber) {
		return flightBookingService.changeSeat(bookingNumber, firstName, lastName, newSeatNumber.toUpperCase());
	}
}
