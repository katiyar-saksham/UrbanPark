package com.urbanpark.repository;

import com.urbanpark.entity.Listing;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

public interface ListingRepository extends JpaRepository<Listing, Long> {

    List<Listing> findByOwnerId(Long ownerId);

    @Query(value = """
            SELECT l.id AS id, ST_Distance_Sphere(POINT(l.longitude, l.latitude), POINT(:lng, :lat)) AS distanceMeters
            FROM listings l
            WHERE l.active = TRUE
              AND l.latitude BETWEEN :minLat AND :maxLat
              AND l.longitude BETWEEN :minLng AND :maxLng
              AND ST_Distance_Sphere(POINT(l.longitude, l.latitude), POINT(:lng, :lat)) <= :radiusMeters
              AND (:vehicleType = '' OR l.vehicle_type = :vehicleType)
              AND EXISTS (
                  SELECT 1 FROM availability_rules r
                  WHERE r.listing_id = l.id
                    AND r.day_of_week = :dayOfWeek
                    AND r.start_time <= :startTime
                    AND r.end_time >= :endTime
              )
              AND NOT EXISTS (
                  SELECT 1 FROM bookings b
                  WHERE b.listing_id = l.id
                    AND b.status IN ('PENDING', 'CONFIRMED', 'CHECKED_IN')
                    AND b.start_time < :windowEnd
                    AND b.end_time > :windowStart
              )
            ORDER BY distanceMeters ASC, l.id ASC
            LIMIT 50
            """, nativeQuery = true)
    List<ListingDistanceProjection> findNearbyAvailable(
            @Param("lat") Double lat,
            @Param("lng") Double lng,
            @Param("minLat") Double minLat,
            @Param("maxLat") Double maxLat,
            @Param("minLng") Double minLng,
            @Param("maxLng") Double maxLng,
            @Param("radiusMeters") Double radiusMeters,
            @Param("vehicleType") String vehicleType,
            @Param("dayOfWeek") String dayOfWeek,
            @Param("startTime") LocalTime startTime,
            @Param("endTime") LocalTime endTime,
            @Param("windowStart") LocalDateTime windowStart,
            @Param("windowEnd") LocalDateTime windowEnd
    );

    @Query("SELECT l FROM Listing l JOIN FETCH l.owner WHERE l.id IN :ids")
    List<Listing> findAllByIdInWithOwner(@Param("ids") List<Long> ids);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT l FROM Listing l WHERE l.id = :id")
    Optional<Listing> findByIdForUpdate(@Param("id") Long id);
}
