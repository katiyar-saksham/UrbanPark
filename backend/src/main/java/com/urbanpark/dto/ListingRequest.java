package com.urbanpark.dto;

import com.urbanpark.entity.enums.VehicleType;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public record ListingRequest(
        @NotBlank(message = "Title is required")
        @Size(max = 150, message = "Title must be at most 150 characters")
        String title,

        @Size(max = 500, message = "Description must be at most 500 characters")
        String description,

        @NotBlank(message = "Address is required")
        @Size(max = 255, message = "Address must be at most 255 characters")
        String address,

        @NotBlank(message = "City is required")
        @Size(max = 80, message = "City must be at most 80 characters")
        String city,

        @NotNull(message = "Latitude is required")
        @DecimalMin(value = "-90.0", message = "Latitude must be between -90 and 90")
        @DecimalMax(value = "90.0", message = "Latitude must be between -90 and 90")
        Double latitude,

        @NotNull(message = "Longitude is required")
        @DecimalMin(value = "-180.0", message = "Longitude must be between -180 and 180")
        @DecimalMax(value = "180.0", message = "Longitude must be between -180 and 180")
        Double longitude,

        @NotNull(message = "Vehicle type is required")
        VehicleType vehicleType,

        @NotNull(message = "Price per hour is required")
        @DecimalMin(value = "1.00", message = "Price per hour must be at least 1")
        @DecimalMax(value = "99999.00", message = "Price per hour must be at most 99999")
        BigDecimal pricePerHour,

        @Size(max = 500, message = "Photo URL must be at most 500 characters")
        String photoUrl,

        @Size(max = 200, message = "Parking details must be at most 200 characters")
        String parkingDetails
) {
}
