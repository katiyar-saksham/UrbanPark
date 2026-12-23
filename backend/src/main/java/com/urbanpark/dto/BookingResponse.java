package com.urbanpark.dto;

import com.urbanpark.entity.enums.BookingStatus;
import com.urbanpark.entity.enums.PaymentStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record BookingResponse(
        Long id,
        Long listingId,
        String listingTitle,
        String listingAddress,
        Long driverId,
        String driverName,
        LocalDateTime startTime,
        LocalDateTime endTime,
        BigDecimal totalAmount,
        BookingStatus status,
        PaymentStatus paymentStatus,
        String checkinCode,
        LocalDateTime createdAt
) {
}
