package com.urbanpark.service;

import com.urbanpark.dto.BookingResponse;
import com.urbanpark.dto.EarningsResponse;
import com.urbanpark.entity.Booking;
import com.urbanpark.entity.User;
import com.urbanpark.entity.enums.BookingStatus;
import com.urbanpark.exception.NotFoundException;
import com.urbanpark.repository.BookingRepository;
import com.urbanpark.repository.StatusCountProjection;
import com.urbanpark.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class OwnerService {

    private final BookingRepository bookingRepository;
    private final UserRepository userRepository;
    private final BookingService bookingService;

    @Value("${app.commission-percent}")
    private int commissionPercent;

    @Transactional(readOnly = true)
    public List<BookingResponse> getBookings(String ownerEmail, BookingStatus status) {
        User owner = userRepository.findByEmail(ownerEmail)
                .orElseThrow(() -> new NotFoundException("Owner not found"));

        List<Booking> bookings = (status == null)
                ? bookingRepository.findByOwnerWithDetails(owner.getId())
                : bookingRepository.findByOwnerAndStatusWithDetails(owner.getId(), status);

        return bookings.stream()
                .map(bookingService::toOwnerResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public EarningsResponse getEarnings(String ownerEmail) {
        User owner = userRepository.findByEmail(ownerEmail)
                .orElseThrow(() -> new NotFoundException("Owner not found"));

        Map<BookingStatus, Long> counts = new EnumMap<>(BookingStatus.class);
        for (StatusCountProjection row : bookingRepository.countByStatusForOwner(owner.getId())) {
            counts.put(row.getStatus(), row.getCnt());
        }

        long pendingCount = counts.getOrDefault(BookingStatus.PENDING, 0L);
        long confirmedCount = counts.getOrDefault(BookingStatus.CONFIRMED, 0L);
        long checkedInCount = counts.getOrDefault(BookingStatus.CHECKED_IN, 0L);
        long completedCount = counts.getOrDefault(BookingStatus.COMPLETED, 0L);
        long cancelledCount = counts.getOrDefault(BookingStatus.CANCELLED, 0L);
        long totalBookings = pendingCount + confirmedCount + checkedInCount + completedCount + cancelledCount;

        BigDecimal grossEarnings = bookingRepository.sumPaidCompletedForOwner(owner.getId())
                .setScale(2, RoundingMode.HALF_UP);
        BigDecimal platformFee = grossEarnings
                .multiply(BigDecimal.valueOf(commissionPercent))
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        BigDecimal netEarnings = grossEarnings.subtract(platformFee)
                .setScale(2, RoundingMode.HALF_UP);

        return new EarningsResponse(
                totalBookings,
                pendingCount,
                confirmedCount,
                checkedInCount,
                completedCount,
                cancelledCount,
                grossEarnings,
                platformFee,
                netEarnings
        );
    }
}
