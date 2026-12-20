package com.flightbooking.assistant.services;

import com.flightbooking.assistant.data.Booking;
import com.flightbooking.assistant.data.BookingClass;
import com.flightbooking.assistant.data.BookingDetails;
import com.flightbooking.assistant.data.BookingRepository;
import com.flightbooking.assistant.data.BookingStatus;
import com.flightbooking.assistant.data.Customer;
import com.flightbooking.assistant.data.CustomerRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Random;

@Service
public class FlightBookingService {

	private final BookingRepository bookingRepository;
	private final CustomerRepository customerRepository;

	public FlightBookingService(BookingRepository bookingRepository, CustomerRepository customerRepository) {
		this.bookingRepository = bookingRepository;
		this.customerRepository = customerRepository;
	}

	@Transactional
	public void seedDemoDataIfEmpty() {
		if (bookingRepository.count() > 0) {
			return;
		}

		List<String> firstNames = List.of("John", "Jane", "Michael", "Sarah", "Robert");
		List<String> lastNames = List.of("Doe", "Smith", "Johnson", "Williams", "Taylor");
		List<String> airportCodes = List.of("LAX", "SFO", "JFK", "LHR", "CDG", "ARN", "HEL", "TXL", "MUC", "FRA",
				"MAD", "FUN", "SJC");
		Random random = new Random();

		for (int i = 0; i < 5; i++) {
			Customer customer = customerRepository.save(new Customer(firstNames.get(i), lastNames.get(i)));

			String from = airportCodes.get(random.nextInt(airportCodes.size()));
			String to;
			do {
				to = airportCodes.get(random.nextInt(airportCodes.size()));
			} while (to.equals(from));

			String seatNumber = (random.nextInt(12) + 1) + "A";
			BookingClass bookingClass = BookingClass.values()[random.nextInt(BookingClass.values().length)];
			LocalDate date = LocalDate.now().plusDays(2L * i);

			Booking booking = new Booking("10" + (i + 1), date, customer, BookingStatus.CONFIRMED, from, to,
					seatNumber, bookingClass);
			bookingRepository.save(booking);
		}
	}

	@Transactional(readOnly = true)
	public List<BookingDetails> getBookings() {
		return bookingRepository.findAllByOrderByBookingNumberAsc().stream().map(this::toBookingDetails).toList();
	}

	private Booking findBooking(String bookingNumber, String firstName, String lastName) {
		return bookingRepository
				.findByBookingNumberIgnoreCaseAndCustomerFirstNameIgnoreCaseAndCustomerLastNameIgnoreCase(
						bookingNumber, firstName, lastName)
				.orElseThrow(() -> new IllegalArgumentException("Booking not found"));
	}

	@Transactional(readOnly = true)
	public BookingDetails getBookingDetails(String bookingNumber, String firstName, String lastName) {
		return toBookingDetails(findBooking(bookingNumber, firstName, lastName));
	}

	@Transactional
	public void changeBooking(String bookingNumber, String firstName, String lastName, String newDate, String from,
			String to) {
		Booking booking = findBooking(bookingNumber, firstName, lastName);
		if (booking.getDate().isBefore(LocalDate.now().plusDays(1))) {
			throw new IllegalArgumentException("Booking cannot be changed within 24 hours of the start date.");
		}
		booking.setDate(LocalDate.parse(newDate));
		booking.setFrom(from);
		booking.setTo(to);
		bookingRepository.save(booking);
	}

	@Transactional
	public void cancelBooking(String bookingNumber, String firstName, String lastName) {
		Booking booking = findBooking(bookingNumber, firstName, lastName);
		if (booking.getDate().isBefore(LocalDate.now().plusDays(2))) {
			throw new IllegalArgumentException("Booking cannot be cancelled within 48 hours of the start date.");
		}
		booking.setBookingStatus(BookingStatus.CANCELLED);
		bookingRepository.save(booking);
	}

	@Transactional
	public BookingDetails changeSeat(String bookingNumber, String firstName, String lastName, String seatNumber) {
		Booking booking = findBooking(bookingNumber, firstName, lastName);
		booking.setSeatNumber(seatNumber);
		return toBookingDetails(bookingRepository.save(booking));
	}

	private BookingDetails toBookingDetails(Booking booking) {
		return new BookingDetails(booking.getBookingNumber(), booking.getCustomer().getFirstName(),
				booking.getCustomer().getLastName(), booking.getDate(), booking.getBookingStatus(), booking.getFrom(),
				booking.getTo(), booking.getSeatNumber(), booking.getBookingClass().toString());
	}
}
