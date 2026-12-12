package com.example.demo.service;

import java.time.LocalDate;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.demo.domain.Booking;
import com.example.demo.domain.Property;
import com.example.demo.domain.Review;
import com.example.demo.repository.BookingRepository;
import com.example.demo.repository.PropertyRepository;
import com.example.demo.repository.ReviewRepository;

@Service
public class ReviewService {

    private final ReviewRepository reviewRepository;
    private final BookingRepository bookingRepository;
    private final PropertyRepository propertyRepository;

    public ReviewService(
            ReviewRepository reviewRepository,
            BookingRepository bookingRepository,
            PropertyRepository propertyRepository) {

        this.reviewRepository = reviewRepository;
        this.bookingRepository = bookingRepository;
        this.propertyRepository = propertyRepository;
    }

    public List<Review> getReviews(Long propertyId) {
        return reviewRepository
                .findByPropertyIdOrderByCreatedAtDescIdDesc(propertyId);
    }

    public Double getAverageRating(Long propertyId) {
        return reviewRepository.getAverageRating(propertyId);
    }

    public boolean hasReview(Long bookingId) {
        return reviewRepository.existsByBookingId(bookingId);
    }

    public boolean canReview(Booking booking, String email) {

        if (booking == null || email == null) {
            return false;
        }

        if (!booking.getEmail().equals(email)) {
            return false;
        }

        if (!"PAID".equalsIgnoreCase(booking.getStatus())) {
            return false;
        }

        LocalDate checkOut = LocalDate.parse(booking.getCheckOut());

        if (checkOut.isAfter(LocalDate.now())) {
            return false;
        }

        return !hasReview(booking.getId());
    }

    @Transactional
    public void addReview(
            Long bookingId,
            String email,
            int rating,
            String comment) {

        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Booking not found"));

        if (email == null || !booking.getEmail().equals(email)) {
            throw new IllegalArgumentException(
                    "You cannot review another user's booking");
        }

        if (!"PAID".equalsIgnoreCase(booking.getStatus())) {
            throw new IllegalArgumentException(
                    "Only paid bookings can be reviewed");
        }

        LocalDate checkOut = LocalDate.parse(booking.getCheckOut());

        if (checkOut.isAfter(LocalDate.now())) {
            throw new IllegalArgumentException(
                    "You can leave a review after your stay");
        }

        if (reviewRepository.existsByBookingId(bookingId)) {
            throw new IllegalArgumentException(
                    "You already reviewed this booking");
        }

        if (rating < 1 || rating > 5) {
            throw new IllegalArgumentException(
                    "Rating must be between 1 and 5");
        }

        if (comment == null || comment.isBlank()) {
            throw new IllegalArgumentException(
                    "Please write a comment");
        }

        comment = comment.trim();

        if (comment.length() > 2000) {
            throw new IllegalArgumentException(
                    "Comment is too long");
        }

        Property property = propertyRepository
                .findById(booking.getPropertyId())
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Property not found"));

        Review review = new Review(
                booking.getId(),
                property.getId(),
                booking.getGuestFirstName(),
                rating,
                comment
        );

        reviewRepository.saveAndFlush(review);

        // Update the property's average rating
        Double average = reviewRepository
                .getAverageRating(property.getId());

        property.setRating(average == null ? 0.0 : average);

        propertyRepository.save(property);
    }
}