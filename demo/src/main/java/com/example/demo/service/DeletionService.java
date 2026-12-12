
package com.example.demo.service;

import java.util.List;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.demo.domain.Property;
import com.example.demo.domain.User;
import com.example.demo.repository.BookingRepository;
import com.example.demo.repository.PropertyRepository;
import com.example.demo.repository.ReviewRepository;
import com.example.demo.repository.UserRepository;

@Service
public class DeletionService {

    private final UserRepository userRepository;
    private final PropertyRepository propertyRepository;
    private final BookingRepository bookingRepository;
    private final PasswordEncoder passwordEncoder;
    private final ReviewRepository reviewRepository;

    public DeletionService(
            UserRepository userRepository,
            PropertyRepository propertyRepository,
            BookingRepository bookingRepository,
            PasswordEncoder passwordEncoder,
            ReviewRepository reviewRepository) {

        this.userRepository = userRepository;
        this.propertyRepository = propertyRepository;
        this.bookingRepository = bookingRepository;
        this.passwordEncoder = passwordEncoder;
        this.reviewRepository = reviewRepository;
    }

    // Delete a property owned by the logged-in HOST
    @Transactional
    public void deleteProperty(Long propertyId, String email) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new IllegalArgumentException("User not found"));

        if (!"HOST".equalsIgnoreCase(user.getRole())) {
            throw new IllegalArgumentException(
                    "Only hosts can delete properties");
        }

        Property property = propertyRepository.findById(propertyId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Property not found"));

        // A host can delete only their own property
        if (!email.equals(property.getHostEmail())) {
            throw new IllegalArgumentException(
                    "You cannot delete another host's property");
        }

        // Do not remove properties with existing reservations
        if (bookingRepository.existsByPropertyId(propertyId)) {
            throw new IllegalArgumentException(
                    "This property has bookings and cannot be deleted");
        }

        reviewRepository.deleteByPropertyId(propertyId);

        propertyRepository.delete(property);
    }

    // Delete the logged-in user's account
    @Transactional
    public void deleteAccount(String email, String password) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new IllegalArgumentException("User not found"));

        // Confirm the user's password
        if (password == null ||
                !passwordEncoder.matches(password, user.getPassword())) {
            throw new IllegalArgumentException("Incorrect password");
        }

        // Do not delete user accounts with booking records
        if (bookingRepository.existsByEmail(email)) {
            throw new IllegalArgumentException(
                    "You must resolve your bookings before deleting your account");
        }

        // Find properties owned by this user (if HOST)
        List<Property> properties =
                propertyRepository.findByHostEmail(email);

        // Check all properties before deleting anything
        for (Property property : properties) {

            if (bookingRepository.existsByPropertyId(property.getId())) {
                throw new IllegalArgumentException(
                        "Your properties have bookings. " +
                        "Resolve them before deleting your account");
            }
        }

        for (Property property : properties) {
            reviewRepository.deleteByPropertyId(property.getId());
        }

        // Delete owned properties and their image records
        propertyRepository.deleteAll(properties);

        // Delete user account
        userRepository.delete(user);
    }
}
