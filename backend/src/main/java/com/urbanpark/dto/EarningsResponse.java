package com.urbanpark.dto;

import java.math.BigDecimal;

public record EarningsResponse(
        long totalBookings,
        long pendingCount,
        long confirmedCount,
        long checkedInCount,
        long completedCount,
        long cancelledCount,
        BigDecimal grossEarnings,
        BigDecimal platformFee,
        BigDecimal netEarnings
) {
}
