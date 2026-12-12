package com.example.demo.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.example.demo.domain.Review;

public interface ReviewRepository
        extends JpaRepository<Review, Long> {

    List<Review> findByPropertyIdOrderByCreatedAtDescIdDesc(
            Long propertyId
    );

    boolean existsByBookingId(Long bookingId);

    void deleteByPropertyId(Long propertyId);

    @Query("""
        SELECT AVG(r.rating)
        FROM Review r
        WHERE r.propertyId = :propertyId
        """)
    Double getAverageRating(
            @Param("propertyId") Long propertyId
    );
}