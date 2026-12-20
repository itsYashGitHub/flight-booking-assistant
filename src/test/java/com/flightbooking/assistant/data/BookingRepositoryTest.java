package com.flightbooking.assistant.data;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
class BookingRepositoryTest {

	@Autowired
	private CustomerRepository customerRepository;

	@Autowired
	private BookingRepository bookingRepository;

	@Test
	void savesAndFindsBookingCaseInsensitively() {
		Customer customer = customerRepository.save(new Customer("Michael", "Johnson"));
		bookingRepository.save(new Booking("103", LocalDate.of(2026, 12, 24), customer, BookingStatus.CONFIRMED,
				"FRA", "JFK", "11A", BookingClass.BUSINESS));

		Optional<Booking> found = bookingRepository
				.findByBookingNumberIgnoreCaseAndCustomerFirstNameIgnoreCaseAndCustomerLastNameIgnoreCase("103",
						"michael", "JOHNSON");

		assertThat(found).isPresent();
		assertThat(found.get().getFrom()).isEqualTo("FRA");
		assertThat(found.get().getTo()).isEqualTo("JFK");
		assertThat(found.get().getBookingClass()).isEqualTo(BookingClass.BUSINESS);
	}

	@Test
	void returnsBookingsOrderedByBookingNumber() {
		Customer alice = customerRepository.save(new Customer("Alice", "Brown"));
		Customer bob = customerRepository.save(new Customer("Bob", "Green"));

		bookingRepository.save(new Booking("105", LocalDate.now().plusDays(4), bob, BookingStatus.CONFIRMED,
				"SFO", "LHR", "2A", BookingClass.ECONOMY));
		bookingRepository.save(new Booking("101", LocalDate.now().plusDays(2), alice, BookingStatus.CONFIRMED,
				"LAX", "CDG", "6A", BookingClass.PREMIUM_ECONOMY));

		List<Booking> all = bookingRepository.findAllByOrderByBookingNumberAsc();

		assertThat(all).extracting(Booking::getBookingNumber).containsExactly("101", "105");
	}
}
