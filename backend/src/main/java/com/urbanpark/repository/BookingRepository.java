package com.urbanpark.repository;

import com.urbanpark.entity.Booking;
import com.urbanpark.entity.enums.BookingStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT b FROM Booking b WHERE b.id = :id")
    Optional<Booking> findByIdForUpdate(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT b FROM Booking b WHERE b.listing.id = :listingId AND b.status IN :statuses AND b.startTime < :end AND b.endTime > :start")
    List<Booking> findOverlappingForUpdate(
            @Param("listingId") Long listingId,
            @Param("statuses") List<BookingStatus> statuses,
            @Param("start") LocalDateTime start,
            @Param("end") LocalDateTime end);

    @Query("SELECT b FROM Booking b JOIN FETCH b.listing JOIN FETCH b.driver WHERE b.driver.id = :driverId ORDER BY b.startTime DESC")
    List<Booking> findByDriverWithDetails(@Param("driverId") Long driverId);

    @Query("SELECT b FROM Booking b JOIN FETCH b.listing l JOIN FETCH l.owner JOIN FETCH b.driver WHERE b.id = :id")
    Optional<Booking> findByIdWithDetails(@Param("id") Long id);

    @Query("SELECT b FROM Booking b JOIN FETCH b.listing l JOIN FETCH l.owner JOIN FETCH b.driver WHERE l.owner.id = :ownerId ORDER BY b.startTime DESC")
    List<Booking> findByOwnerWithDetails(@Param("ownerId") Long ownerId);

    @Query("SELECT b FROM Booking b JOIN FETCH b.listing l JOIN FETCH l.owner JOIN FETCH b.driver WHERE l.owner.id = :ownerId AND b.status = :status ORDER BY b.startTime DESC")
    List<Booking> findByOwnerAndStatusWithDetails(
            @Param("ownerId") Long ownerId,
            @Param("status") BookingStatus status);

    @Query("SELECT b.status AS status, COUNT(b) AS cnt FROM Booking b WHERE b.listing.owner.id = :ownerId GROUP BY b.status")
    List<StatusCountProjection> countByStatusForOwner(@Param("ownerId") Long ownerId);

    @Query("SELECT COALESCE(SUM(b.totalAmount), 0) FROM Booking b WHERE b.listing.owner.id = :ownerId AND b.status = com.urbanpark.entity.enums.BookingStatus.COMPLETED AND b.paymentStatus = com.urbanpark.entity.enums.PaymentStatus.PAID")
    BigDecimal sumPaidCompletedForOwner(@Param("ownerId") Long ownerId);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE Booking b SET b.status = com.urbanpark.entity.enums.BookingStatus.CANCELLED WHERE b.status = com.urbanpark.entity.enums.BookingStatus.PENDING AND b.createdAt < :cutoff")
    int expirePendingBookings(@Param("cutoff") LocalDateTime cutoff);
}
