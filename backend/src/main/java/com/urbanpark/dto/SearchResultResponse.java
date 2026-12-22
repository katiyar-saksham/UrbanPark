package com.urbanpark.dto;

import com.urbanpark.entity.enums.VehicleType;

import java.math.BigDecimal;

public record SearchResultResponse(
        Long id,
        Long ownerId,
        String ownerName,
        String title,
        String description,
        String address,
        String city,
        Double latitude,
        Double longitude,
        VehicleType vehicleType,
        BigDecimal pricePerHour,
        String photoUrl,
        String parkingDetails,
        Double distanceKm,
        Double durationHours,
        BigDecimal estimatedTotal
) {
}
