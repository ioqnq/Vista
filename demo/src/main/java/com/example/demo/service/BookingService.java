package com.example.demo.service;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.demo.domain.Booking;
import com.example.demo.domain.BookingForm;
import com.example.demo.domain.Property;
import com.example.demo.repository.BookingRepository;
import com.example.demo.repository.PropertyRepository;

@Service
public class BookingService {

    private final BookingRepository bookingRepository;
    private final PropertyService propertyService;
    private final PropertyRepository propertyRepository;

    public BookingService(
            BookingRepository bookingRepository,
            PropertyService propertyService,
            PropertyRepository propertyRepository) {

        this.bookingRepository = bookingRepository;
        this.propertyService = propertyService;
        this.propertyRepository = propertyRepository;
    }

    public List<Booking> getAllBookings() {
        return bookingRepository.findAll();
    }

    public List<Booking> getBookingsForProperty(Long propertyId) {
        return bookingRepository.findByPropertyId(propertyId);
    }

    public List<Booking> getBookingsForUser(String email) {
        return bookingRepository.findByEmail(email);
    }

    public Booking getBookingById(Long id) {
        return bookingRepository.findById(id).orElse(null);
    }

    public void validateBookingSelection(
            Property property,
            String checkIn,
            String checkOut,
            int guests) {

        if (property == null) {
            throw new IllegalArgumentException("Property not found");
        }

        if (checkIn == null || checkOut == null ||
                checkIn.isBlank() || checkOut.isBlank()) {

            throw new IllegalArgumentException(
                    "Please select check-in and check-out dates"
            );
        }

        final LocalDate from;
        final LocalDate to;

        try {
            from = LocalDate.parse(checkIn);
            to = LocalDate.parse(checkOut);
        } catch (DateTimeParseException ex) {
            throw new IllegalArgumentException(
                    "Invalid date format", ex
            );
        }

        if (from.isBefore(LocalDate.now())) {
            throw new IllegalArgumentException(
                    "Check-in cannot be in the past"
            );
        }

        if (!to.isAfter(from)) {
            throw new IllegalArgumentException(
                    "Check-out must be after check-in"
            );
        }

        if (guests < 1 || guests > property.getMaxGuests()) {
            throw new IllegalArgumentException(
                    "Number of guests must be between 1 and "
                    + property.getMaxGuests()
            );
        }

        if (property.getAvailableFrom() != null &&
                from.isBefore(property.getAvailableFrom())) {

            throw new IllegalArgumentException(
                    "The property is not available from this date"
            );
        }

        if (property.getAvailableTo() != null &&
                to.isAfter(property.getAvailableTo())) {

            throw new IllegalArgumentException(
                    "The property is not available until this check-out date"
            );
        }

        if (bookingRepository.countOverlappingBookings(
                property.getId(),
                checkIn,
                checkOut) > 0) {

            throw new IllegalArgumentException(
                    "This property is already booked for the selected dates. "
                    + "Choose another period."
            );
        }
    }

    @Transactional
    public Booking createBooking(
            BookingForm form,
            String loggedInUserEmail) {

        if (form.getPropertyId() == null) {
            throw new IllegalArgumentException("Property not found");
        }

        Property property = propertyRepository
                .findByIdForUpdate(form.getPropertyId())
                .orElseThrow(() ->
                        new IllegalArgumentException("Property not found")
                );

        if (loggedInUserEmail == null ||
                loggedInUserEmail.isBlank()) {

            throw new IllegalArgumentException(
                    "Please sign in first"
            );
        }

        // HOST cannot reserve their own property
        if (property.getHostEmail() != null &&
                property.getHostEmail()
                        .equalsIgnoreCase(loggedInUserEmail)) {

            throw new IllegalArgumentException(
                    "You cannot book your own property"
            );
        }

        // Check dates, guests and overlapping bookings
        validateBookingSelection(
                property,
                form.getCheckIn(),
                form.getCheckOut(),
                form.getGuests()
        );

        long nights = calculateNights(
                form.getCheckIn(),
                form.getCheckOut()
        );

        double totalPrice =
                property.getPricePerNight() * nights;

        Booking booking = new Booking();

        booking.setPropertyId(property.getId());
        booking.setPropertyName(property.getName());
        booking.setGuestFirstName(form.getFirstName());
        booking.setGuestLastName(form.getLastName());
        booking.setEmail(loggedInUserEmail);
        booking.setPhone(form.getPhone());
        booking.setCheckIn(form.getCheckIn());
        booking.setCheckOut(form.getCheckOut());
        booking.setGuests(form.getGuests());
        booking.setTotalPrice(totalPrice);
        booking.setStatus("Pending");

        return bookingRepository.save(booking);
    }

    public void markAsPaid(Long bookingId) {
        Booking booking = bookingRepository.findById(bookingId).orElse(null);

        if (booking == null) {
            throw new RuntimeException("Booking not found");
        }

        booking.setStatus("Paid");
        bookingRepository.save(booking);
    }

    public long calculateNights(String checkIn, String checkOut) {
        LocalDate start = LocalDate.parse(checkIn);
        LocalDate end = LocalDate.parse(checkOut);

        return ChronoUnit.DAYS.between(start, end);
    }

    public List<Booking> getBookingsForUserWithProperty(String email) {
        List<Booking> bookings = bookingRepository.findByEmail(email);

        for (Booking booking : bookings) {
            Property property = propertyService.getPropertyById(booking.getPropertyId());
            booking.setProperty(property);
        }

        return bookings;
    }

    public void deleteBookingForUser(Long bookingId, String email) {
        Booking booking = bookingRepository.findById(bookingId).orElse(null);

        if (booking == null) {
            throw new RuntimeException("Booking not found");
        }

        if (email == null || !booking.getEmail().equals(email)) {
            throw new RuntimeException("Unauthorized");
        }

        bookingRepository.delete(booking);
    }
}