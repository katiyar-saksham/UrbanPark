package com.urbanpark.dto;

import com.urbanpark.entity.enums.VehicleType;

import java.math.BigDecimal;

public record ListingResponse(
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
        Boolean active
) {
}
