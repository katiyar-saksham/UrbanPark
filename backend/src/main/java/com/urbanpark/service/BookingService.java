package com.urbanpark.service;

import com.urbanpark.config.AppTime;
import com.urbanpark.dto.BookingRequest;
import com.urbanpark.dto.BookingResponse;
import com.urbanpark.entity.Booking;
import com.urbanpark.entity.Listing;
import com.urbanpark.entity.User;
import com.urbanpark.entity.enums.BookingStatus;
import com.urbanpark.entity.enums.PaymentStatus;
import com.urbanpark.exception.BadRequestException;
import com.urbanpark.exception.ConflictException;
import com.urbanpark.exception.ForbiddenException;
import com.urbanpark.exception.NotFoundException;
import com.urbanpark.repository.AvailabilityRuleRepository;
import com.urbanpark.repository.BookingRepository;
import com.urbanpark.repository.ListingRepository;
import com.urbanpark.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Locale;

@Slf4j
@Service
@RequiredArgsConstructor
public class BookingService {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final List<BookingStatus> ACTIVE_BOOKING_STATUSES =
            List.of(BookingStatus.PENDING, BookingStatus.CONFIRMED, BookingStatus.CHECKED_IN);

    private final BookingRepository bookingRepository;
    private final ListingRepository listingRepository;
    private final AvailabilityRuleRepository availabilityRuleRepository;
    private final UserRepository userRepository;

    @Value("${app.booking.pending-expiry-minutes:30}")
    private long pendingExpiryMinutes = 30;

    @Transactional
    public BookingResponse createBooking(String driverEmail, BookingRequest request) {
        validateWindow(request.date(), request.startTime(), request.endTime());

        // Lock the listing row FIRST. InnoDB REPEATABLE READ starts its snapshot at the first plain SELECT; locking before any plain read guarantees the overlap check below sees every committed booking.
        Listing listing = listingRepository.findByIdForUpdate(request.listingId())
                .filter(l -> Boolean.TRUE.equals(l.getActive()))
                .orElseThrow(() -> new NotFoundException("Listing not found"));

        User driver = userRepository.findByEmail(driverEmail)
                .orElseThrow(() -> new NotFoundException("Driver not found"));

        boolean available = availabilityRuleRepository
                .existsByListingIdAndDayOfWeekAndStartTimeLessThanEqualAndEndTimeGreaterThanEqual(
                        listing.getId(),
                        request.date().getDayOfWeek(),
                        request.startTime(),
                        request.endTime()
                );
        if (!available) {
            throw new ConflictException("Listing is not available in the selected time window");
        }

        LocalDateTime windowStart = LocalDateTime.of(request.date(), request.startTime());
        LocalDateTime windowEnd = LocalDateTime.of(request.date(), request.endTime());

        List<Booking> overlapping = bookingRepository.findOverlappingForUpdate(
                listing.getId(), ACTIVE_BOOKING_STATUSES, windowStart, windowEnd);
        if (!overlapping.isEmpty()) {
            throw new ConflictException("This time slot is already booked");
        }

        long durationMinutes = Duration.between(request.startTime(), request.endTime()).toMinutes();
        BigDecimal totalAmount = listing.getPricePerHour()
                .multiply(BigDecimal.valueOf(durationMinutes))
                .divide(BigDecimal.valueOf(60), 2, RoundingMode.HALF_UP);

        Booking booking = new Booking();
        booking.setListing(listing);
        booking.setDriver(driver);
        booking.setStartTime(windowStart);
        booking.setEndTime(windowEnd);
        booking.setTotalAmount(totalAmount);
        booking.setStatus(BookingStatus.PENDING);
        booking.setPaymentStatus(PaymentStatus.UNPAID);

        Booking saved = bookingRepository.save(booking);
        return toDriverResponse(saved);
    }

    /**
     * Auto-cancels stale PENDING bookings whose createdAt is older than pendingExpiryMinutes.
     * Uses a conditional bulk UPDATE (WHERE status = 'PENDING') so it never races with confirm()/cancel().
     */
    @Scheduled(fixedDelay = 60000)
    @Transactional
    public int expireStalePendingBookings() {
        LocalDateTime cutoff = AppTime.nowDateTime().minusMinutes(pendingExpiryMinutes);
        int expired = bookingRepository.expirePendingBookings(cutoff);
        if (expired > 0) {
            log.info("Auto-expired {} stale PENDING booking(s) older than {} minutes", expired, pendingExpiryMinutes);
        }
        return expired;
    }

    @Transactional(readOnly = true)
    public List<BookingResponse> getMine(String driverEmail) {
        User driver = userRepository.findByEmail(driverEmail)
                .orElseThrow(() -> new NotFoundException("Driver not found"));
        return bookingRepository.findByDriverWithDetails(driver.getId()).stream()
                .map(this::toDriverResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public BookingResponse getById(Long id, String userEmail) {
        Booking booking = bookingRepository.findByIdWithDetails(id)
                .orElseThrow(() -> new NotFoundException("Booking not found"));

        User currentUser = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new NotFoundException("User not found"));

        boolean isDriver = booking.getDriver().getId().equals(currentUser.getId());
        boolean isOwner = booking.getListing().getOwner().getId().equals(currentUser.getId());
        if (!isDriver && !isOwner) {
            throw new ForbiddenException("You do not have access to this booking");
        }

        return isDriver ? toDriverResponse(booking) : toOwnerResponse(booking);
    }

    @Transactional
    public BookingResponse confirm(Long id, String userEmail) {
        // Lock the booking row first so two simultaneous transitions on the same booking run one after the other.
        Booking booking = bookingRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new NotFoundException("Booking not found"));

        User currentUser = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new NotFoundException("User not found"));

        if (!booking.getListing().getOwner().getId().equals(currentUser.getId())) {
            throw new ForbiddenException("Only the listing owner can confirm this booking");
        }
        if (booking.getStatus() != BookingStatus.PENDING) {
            throw new ConflictException("Only PENDING bookings can be confirmed");
        }
        if (!AppTime.nowDateTime().isBefore(booking.getStartTime())) {
            throw new ConflictException("Cannot confirm a booking after its start time");
        }

        booking.setStatus(BookingStatus.CONFIRMED);
        Booking saved = bookingRepository.save(booking);
        return toOwnerResponse(saved);
    }

    @Transactional
    public BookingResponse cancel(Long id, String userEmail) {
        // Lock the booking row first so two simultaneous transitions on the same booking run one after the other.
        Booking booking = bookingRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new NotFoundException("Booking not found"));

        User currentUser = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new NotFoundException("User not found"));

        boolean isDriver = booking.getDriver().getId().equals(currentUser.getId());
        boolean isOwner = booking.getListing().getOwner().getId().equals(currentUser.getId());
        if (!isDriver && !isOwner) {
            throw new ForbiddenException("Only the driver or listing owner can cancel this booking");
        }
        if (booking.getStatus() != BookingStatus.PENDING && booking.getStatus() != BookingStatus.CONFIRMED) {
            throw new ConflictException("Only PENDING or CONFIRMED bookings can be cancelled");
        }
        LocalDateTime now = AppTime.nowDateTime();
        boolean beforeStart = now.isBefore(booking.getStartTime());
        boolean ownerNoShowAfterEnd = isOwner
                && booking.getStatus() == BookingStatus.CONFIRMED
                && now.isAfter(booking.getEndTime());
        if (!beforeStart && !ownerNoShowAfterEnd) {
            throw new ConflictException("Cannot cancel a booking after its start time");
        }

        booking.setStatus(BookingStatus.CANCELLED);
        if (booking.getPaymentStatus() == PaymentStatus.PAID) {
            booking.setPaymentStatus(PaymentStatus.REFUNDED);
        }
        booking.setCheckinCode(null);

        Booking saved = bookingRepository.save(booking);
        return isDriver ? toDriverResponse(saved) : toOwnerResponse(saved);
    }

    @Transactional(noRollbackFor = BadRequestException.class)
    public BookingResponse checkIn(Long id, String userEmail, String code) {
        // Lock the booking row first so concurrent check-in attempts serialize on checkinAttempts and status.
        Booking booking = bookingRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new NotFoundException("Booking not found"));

        User currentUser = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new NotFoundException("User not found"));

        if (!booking.getListing().getOwner().getId().equals(currentUser.getId())) {
            throw new ForbiddenException("Only the listing owner can check in this booking");
        }
        if (booking.getStatus() != BookingStatus.CONFIRMED) {
            throw new ConflictException("Only CONFIRMED bookings can be checked in");
        }
        if (booking.getPaymentStatus() != PaymentStatus.PAID) {
            throw new ConflictException("Only PAID bookings can be checked in");
        }

        LocalDateTime now = AppTime.nowDateTime();
        LocalDateTime windowStart = booking.getStartTime().minusMinutes(15);
        if (now.isBefore(windowStart) || now.isAfter(booking.getEndTime())) {
            throw new ConflictException("Check-in is allowed from 15 minutes before start time until end time");
        }

        if (booking.getCheckinAttempts() >= 5) {
            throw new ConflictException("Maximum check-in attempts exceeded");
        }

        String expected = booking.getCheckinCode();
        boolean matches = expected != null
                && MessageDigest.isEqual(
                        expected.getBytes(StandardCharsets.UTF_8),
                        code.getBytes(StandardCharsets.UTF_8));
        if (!matches) {
            int attempts = booking.getCheckinAttempts() + 1;
            booking.setCheckinAttempts(attempts);
            bookingRepository.save(booking);
            int remaining = 5 - attempts;
            String msg = remaining > 0
                    ? "Invalid check-in code (" + remaining + (remaining == 1 ? " attempt" : " attempts") + " remaining)"
                    : "Invalid check-in code. Maximum check-in attempts reached";
            throw new BadRequestException(msg);
        }

        booking.setStatus(BookingStatus.CHECKED_IN);
        Booking saved = bookingRepository.save(booking);
        return toOwnerResponse(saved);
    }

    @Transactional
    public BookingResponse complete(Long id, String userEmail) {
        // Lock the booking row first so two simultaneous transitions on the same booking run one after the other.
        Booking booking = bookingRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new NotFoundException("Booking not found"));

        User currentUser = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new NotFoundException("User not found"));

        if (!booking.getListing().getOwner().getId().equals(currentUser.getId())) {
            throw new ForbiddenException("Only the listing owner can complete this booking");
        }
        if (booking.getStatus() != BookingStatus.CONFIRMED) {
            throw new ConflictException("Only CONFIRMED bookings can be completed");
        }
        if (booking.getPaymentStatus() != PaymentStatus.PAID) {
            throw new ConflictException("Only PAID bookings can be completed");
        }
        if (AppTime.nowDateTime().isBefore(booking.getStartTime())) {
            throw new ConflictException("Cannot complete a booking before its start time");
        }

        booking.setStatus(BookingStatus.COMPLETED);
        Booking saved = bookingRepository.save(booking);
        return toOwnerResponse(saved);
    }

    @Transactional
    public BookingResponse pay(Long id, String userEmail) {
        // Lock the booking row first so two simultaneous transitions on the same booking run one after the other.
        Booking booking = bookingRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new NotFoundException("Booking not found"));

        User currentUser = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new NotFoundException("User not found"));

        if (!booking.getDriver().getId().equals(currentUser.getId())) {
            throw new ForbiddenException("Only the booking's driver can pay for this booking");
        }
        if (booking.getStatus() != BookingStatus.CONFIRMED) {
            throw new ConflictException("Only CONFIRMED bookings can be paid");
        }
        if (booking.getPaymentStatus() != PaymentStatus.UNPAID) {
            throw new ConflictException("Booking is already paid");
        }

        booking.setPaymentStatus(PaymentStatus.PAID);
        booking.setCheckinCode(String.format(Locale.ROOT, "%06d", SECURE_RANDOM.nextInt(1_000_000)));
        Booking saved = bookingRepository.save(booking);
        return toDriverResponse(saved);
    }

    private void validateWindow(LocalDate date, LocalTime startTime, LocalTime endTime) {
        if (!endTime.isAfter(startTime)) {
            throw new BadRequestException("endTime must be after startTime");
        }
        if (Duration.between(startTime, endTime).toMinutes() < 30) {
            throw new BadRequestException("Parking duration must be at least 30 minutes");
        }
        LocalDate todayIst = AppTime.nowDate();
        if (date.isBefore(todayIst)) {
            throw new BadRequestException("date must not be in the past");
        }
        if (date.isEqual(todayIst) && startTime.isBefore(AppTime.nowTime())) {
            throw new BadRequestException("startTime must not be in the past");
        }
    }

    public BookingResponse toDriverResponse(Booking booking) {
        String visibleCode = (booking.getStatus() == BookingStatus.CONFIRMED
                && booking.getPaymentStatus() == PaymentStatus.PAID)
                ? booking.getCheckinCode()
                : null;
        return toResponse(booking, visibleCode);
    }

    public BookingResponse toOwnerResponse(Booking booking) {
        return toResponse(booking, null);
    }

    private BookingResponse toResponse(Booking booking, String checkinCode) {
        return new BookingResponse(
                booking.getId(),
                booking.getListing().getId(),
                booking.getListing().getTitle(),
                booking.getListing().getAddress(),
                booking.getDriver().getId(),
                booking.getDriver().getName(),
                booking.getStartTime(),
                booking.getEndTime(),
                booking.getTotalAmount(),
                booking.getStatus(),
                booking.getPaymentStatus(),
                checkinCode,
                booking.getCreatedAt()
        );
    }
}
