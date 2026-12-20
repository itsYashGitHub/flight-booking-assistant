package com.flightbooking.assistant.data;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BookingRepository extends JpaRepository<Booking, String> {

	List<Booking> findAllByOrderByBookingNumberAsc();

	Optional<Booking> findByBookingNumberIgnoreCaseAndCustomerFirstNameIgnoreCaseAndCustomerLastNameIgnoreCase(
			String bookingNumber, String firstName, String lastName);
}
