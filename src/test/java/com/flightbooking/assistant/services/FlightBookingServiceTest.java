package com.flightbooking.assistant.services;

import com.flightbooking.assistant.data.Booking;
import com.flightbooking.assistant.data.BookingClass;
import com.flightbooking.assistant.data.BookingDetails;
import com.flightbooking.assistant.data.BookingRepository;
import com.flightbooking.assistant.data.BookingStatus;
import com.flightbooking.assistant.data.Customer;
import com.flightbooking.assistant.data.CustomerRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FlightBookingServiceTest {

	@Mock
	private BookingRepository bookingRepository;

	@Mock
	private CustomerRepository customerRepository;

	@InjectMocks
	private FlightBookingService service;

	private Booking sampleBooking(LocalDate date) {
		Customer customer = new Customer("John", "Doe");
		return new Booking("101", date, customer, BookingStatus.CONFIRMED, "LAX", "JFK", "4A", BookingClass.ECONOMY);
	}

	@Test
	void getBookingsReturnsMappedDetails() {
		Booking booking = sampleBooking(LocalDate.now().plusDays(5));
		when(bookingRepository.findAllByOrderByBookingNumberAsc()).thenReturn(List.of(booking));

		List<BookingDetails> result = service.getBookings();

		assertThat(result).hasSize(1);
		assertThat(result.getFirst().bookingNumber()).isEqualTo("101");
		assertThat(result.getFirst().firstName()).isEqualTo("John");
		assertThat(result.getFirst().from()).isEqualTo("LAX");
		assertThat(result.getFirst().to()).isEqualTo("JFK");
		assertThat(result.getFirst().seatNumber()).isEqualTo("4A");
	}

	@Test
	void getBookingDetailsThrowsWhenNotFound() {
		when(bookingRepository
				.findByBookingNumberIgnoreCaseAndCustomerFirstNameIgnoreCaseAndCustomerLastNameIgnoreCase("999", "No",
						"Body"))
				.thenReturn(Optional.empty());

		assertThatThrownBy(() -> service.getBookingDetails("999", "No", "Body"))
				.isInstanceOf(IllegalArgumentException.class)
				.hasMessage("Booking not found");
	}

	@Test
	void changeBookingUpdatesDateAndRouteWhenAllowed() {
		Booking booking = sampleBooking(LocalDate.now().plusDays(3));
		when(bookingRepository
				.findByBookingNumberIgnoreCaseAndCustomerFirstNameIgnoreCaseAndCustomerLastNameIgnoreCase("101", "John",
						"Doe"))
				.thenReturn(Optional.of(booking));

		LocalDate targetDate = LocalDate.now().plusDays(10);
		service.changeBooking("101", "John", "Doe", targetDate.toString(), "SFO", "LHR");

		assertThat(booking.getDate()).isEqualTo(targetDate);
		assertThat(booking.getFrom()).isEqualTo("SFO");
		assertThat(booking.getTo()).isEqualTo("LHR");
		verify(bookingRepository).save(booking);
	}

	@Test
	void changeBookingThrowsWithin24Hours() {
		Booking booking = sampleBooking(LocalDate.now());
		when(bookingRepository
				.findByBookingNumberIgnoreCaseAndCustomerFirstNameIgnoreCaseAndCustomerLastNameIgnoreCase("101", "John",
						"Doe"))
				.thenReturn(Optional.of(booking));

		assertThatThrownBy(() -> service.changeBooking("101", "John", "Doe", LocalDate.now().plusDays(5).toString(),
				"SFO", "LHR"))
				.isInstanceOf(IllegalArgumentException.class)
				.hasMessageContaining("24 hours");
		verify(bookingRepository, never()).save(any());
	}

	@Test
	void cancelBookingMarksCancelledWhenMoreThan48HoursAway() {
		Booking booking = sampleBooking(LocalDate.now().plusDays(4));
		when(bookingRepository
				.findByBookingNumberIgnoreCaseAndCustomerFirstNameIgnoreCaseAndCustomerLastNameIgnoreCase("101", "John",
						"Doe"))
				.thenReturn(Optional.of(booking));

		service.cancelBooking("101", "John", "Doe");

		assertThat(booking.getBookingStatus()).isEqualTo(BookingStatus.CANCELLED);
		verify(bookingRepository).save(booking);
	}

	@Test
	void cancelBookingThrowsWithin48Hours() {
		Booking booking = sampleBooking(LocalDate.now().plusDays(1));
		when(bookingRepository
				.findByBookingNumberIgnoreCaseAndCustomerFirstNameIgnoreCaseAndCustomerLastNameIgnoreCase("101", "John",
						"Doe"))
				.thenReturn(Optional.of(booking));

		assertThatThrownBy(() -> service.cancelBooking("101", "John", "Doe"))
				.isInstanceOf(IllegalArgumentException.class)
				.hasMessageContaining("48 hours");
		assertThat(booking.getBookingStatus()).isEqualTo(BookingStatus.CONFIRMED);
		verify(bookingRepository, never()).save(any());
	}

	@Test
	void changeSeatUpdatesSeatNumberAndReturnsDetails() {
		Booking booking = sampleBooking(LocalDate.now().plusDays(3));
		when(bookingRepository
				.findByBookingNumberIgnoreCaseAndCustomerFirstNameIgnoreCaseAndCustomerLastNameIgnoreCase("101", "John",
						"Doe"))
				.thenReturn(Optional.of(booking));
		when(bookingRepository.save(booking)).thenReturn(booking);

		BookingDetails updated = service.changeSeat("101", "John", "Doe", "9C");

		assertThat(updated.seatNumber()).isEqualTo("9C");
		verify(bookingRepository).save(booking);
	}

	@Test
	void seedDemoDataSkipsWhenAlreadyPopulated() {
		when(bookingRepository.count()).thenReturn(5L);

		service.seedDemoDataIfEmpty();

		verify(customerRepository, never()).save(any());
		verify(bookingRepository, never()).save(any());
	}

	@Test
	void seedDemoDataCreatesFiveDistinctRouteBookings() {
		when(bookingRepository.count()).thenReturn(0L);
		when(customerRepository.save(any(Customer.class))).thenAnswer(inv -> inv.getArgument(0));
		when(bookingRepository.save(any(Booking.class))).thenAnswer(inv -> {
			Booking b = inv.getArgument(0);
			assertThat(b.getFrom()).isNotEqualTo(b.getTo());
			int row = Integer.parseInt(b.getSeatNumber().replaceAll("[^0-9]", ""));
			assertThat(row).isBetween(1, 12);
			return b;
		});

		service.seedDemoDataIfEmpty();

		verify(customerRepository, times(5)).save(any(Customer.class));
		verify(bookingRepository, times(5)).save(any(Booking.class));
	}
}
