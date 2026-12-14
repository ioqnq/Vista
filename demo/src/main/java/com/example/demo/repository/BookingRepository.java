package com.example.demo.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.example.demo.domain.Booking;

public interface BookingRepository extends JpaRepository<Booking, Long> {
    List<Booking> findByPropertyId(Long propertyId);
    List<Booking> findByEmail(String email);
    boolean existsByPropertyId(Long propertyId);

    boolean existsByEmail(String email);

    @Query("""
        SELECT COUNT(b)
        FROM Booking b
        WHERE b.propertyId = :propertyId
        AND b.checkIn < :checkOut
        AND b.checkOut > :checkIn
        AND LOWER(b.status) IN ('pending', 'paid')
        """)
    long countOverlappingBookings(
            @Param("propertyId") Long propertyId,
            @Param("checkIn") String checkIn,
            @Param("checkOut") String checkOut
    );
}