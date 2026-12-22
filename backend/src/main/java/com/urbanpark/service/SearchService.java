package com.urbanpark.service;

import com.urbanpark.dto.SearchResultResponse;
import com.urbanpark.entity.Listing;
import com.urbanpark.entity.enums.VehicleType;
import com.urbanpark.exception.BadRequestException;
import com.urbanpark.repository.ListingDistanceProjection;
import com.urbanpark.repository.ListingRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class SearchService {

    private static final ZoneId IST = ZoneId.of("Asia/Kolkata");

    private final ListingRepository listingRepository;

    @Transactional(readOnly = true)
    public List<SearchResultResponse> search(
            Double lat,
            Double lng,
            LocalDate date,
            LocalTime startTime,
            LocalTime endTime,
            Double radiusKm,
            VehicleType vehicleType) {

        validateParams(lat, lng, date, startTime, endTime, radiusKm);

        double latDelta = radiusKm / 111.0;
        double cosLat = Math.cos(Math.toRadians(lat));
        double lngDelta = cosLat > 1e-6 ? radiusKm / (111.0 * cosLat) : 180.0;

        double minLat = lat - latDelta;
        double maxLat = lat + latDelta;
        double minLng = lng - lngDelta;
        double maxLng = lng + lngDelta;
        double radiusMeters = radiusKm * 1000.0;

        String vehicleTypeStr = vehicleType != null ? vehicleType.name() : "";
        String dayOfWeekStr = date.getDayOfWeek().name();
        LocalDateTime windowStart = LocalDateTime.of(date, startTime);
        LocalDateTime windowEnd = LocalDateTime.of(date, endTime);

        List<ListingDistanceProjection> matches = listingRepository.findNearbyAvailable(
                lat, lng, minLat, maxLat, minLng, maxLng, radiusMeters,
                vehicleTypeStr, dayOfWeekStr, startTime, endTime, windowStart, windowEnd
        );

        if (matches.isEmpty()) {
            return List.of();
        }

        List<Long> ids = matches.stream().map(ListingDistanceProjection::getId).toList();
        Map<Long, Listing> listingMap = listingRepository.findAllByIdInWithOwner(ids).stream()
                .collect(Collectors.toMap(Listing::getId, Function.identity()));

        long durationMinutes = Duration.between(startTime, endTime).toMinutes();
        double durationHours = roundTwoDecimals(durationMinutes / 60.0);
        BigDecimal minutesDecimal = BigDecimal.valueOf(durationMinutes);
        BigDecimal sixty = BigDecimal.valueOf(60);

        List<SearchResultResponse> results = new ArrayList<>(matches.size());
        for (ListingDistanceProjection match : matches) {
            Listing listing = listingMap.get(match.getId());
            if (listing == null) {
                continue;
            }
            double distanceKm = roundTwoDecimals(match.getDistanceMeters() / 1000.0);
            BigDecimal estimatedTotal = listing.getPricePerHour()
                    .multiply(minutesDecimal)
                    .divide(sixty, 2, RoundingMode.HALF_UP);

            results.add(new SearchResultResponse(
                    listing.getId(),
                    listing.getOwner().getId(),
                    listing.getOwner().getName(),
                    listing.getTitle(),
                    listing.getDescription(),
                    listing.getAddress(),
                    listing.getCity(),
                    listing.getLatitude(),
                    listing.getLongitude(),
                    listing.getVehicleType(),
                    listing.getPricePerHour(),
                    listing.getPhotoUrl(),
                    listing.getParkingDetails(),
                    distanceKm,
                    durationHours,
                    estimatedTotal
            ));
        }

        return results;
    }

    private void validateParams(
            Double lat,
            Double lng,
            LocalDate date,
            LocalTime startTime,
            LocalTime endTime,
            Double radiusKm) {

        if (lat == null || lat < -90.0 || lat > 90.0) {
            throw new BadRequestException("Latitude must be between -90 and 90");
        }
        if (lng == null || lng < -180.0 || lng > 180.0) {
            throw new BadRequestException("Longitude must be between -180 and 180");
        }
        if (radiusKm == null || radiusKm < 0.1 || radiusKm > 50.0) {
            throw new BadRequestException("radiusKm must be between 0.1 and 50");
        }
        if (!endTime.isAfter(startTime)) {
            throw new BadRequestException("endTime must be after startTime");
        }
        if (Duration.between(startTime, endTime).toMinutes() < 30) {
            throw new BadRequestException("Parking duration must be at least 30 minutes");
        }

        LocalDate todayIst = LocalDate.now(IST);
        if (date.isBefore(todayIst)) {
            throw new BadRequestException("date must not be in the past");
        }
        if (date.isEqual(todayIst) && startTime.isBefore(LocalTime.now(IST))) {
            throw new BadRequestException("startTime must not be in the past");
        }
    }

    private double roundTwoDecimals(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
