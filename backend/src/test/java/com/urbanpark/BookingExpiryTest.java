package com.urbanpark;

import com.urbanpark.dto.BookingRequest;
import com.urbanpark.entity.AvailabilityRule;
import com.urbanpark.entity.Booking;
import com.urbanpark.entity.Listing;
import com.urbanpark.entity.User;
import com.urbanpark.entity.enums.BookingStatus;
import com.urbanpark.entity.enums.PaymentStatus;
import com.urbanpark.entity.enums.Role;
import com.urbanpark.entity.enums.VehicleType;
import com.urbanpark.repository.AvailabilityRuleRepository;
import com.urbanpark.repository.BookingRepository;
import com.urbanpark.repository.ListingRepository;
import com.urbanpark.repository.UserRepository;
import com.urbanpark.service.BookingService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@SpringBootTest
@ActiveProfiles("test")
class BookingExpiryTest {

    private static final ZoneId IST = ZoneId.of("Asia/Kolkata");

    @Autowired
    private BookingService bookingService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ListingRepository listingRepository;

    @Autowired
    private AvailabilityRuleRepository availabilityRuleRepository;

    @Autowired
    private BookingRepository bookingRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private User owner;
    private User driver;
    private Listing listing;

    @BeforeEach
    void setUp() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);

        owner = new User();
        owner.setName("Expiry Owner");
        owner.setEmail("exp-owner-" + suffix + "@urbanpark.test");
        owner.setPhone("960000" + suffix.substring(0, 4));
        owner.setPasswordHash("hashed");
        owner.setRole(Role.OWNER);
        owner = userRepository.save(owner);

        driver = new User();
        driver.setName("Expiry Driver");
        driver.setEmail("exp-driver-" + suffix + "@urbanpark.test");
        driver.setPhone("970000" + suffix.substring(0, 4));
        driver.setPasswordHash("hashed");
        driver.setRole(Role.DRIVER);
        driver = userRepository.save(driver);

        listing = new Listing();
        listing.setOwner(owner);
        listing.setTitle("Expiry Slot");
        listing.setDescription("Test listing for expiry job");
        listing.setAddress("Test Road");
        listing.setCity("Greater Noida");
        listing.setLatitude(28.474400);
        listing.setLongitude(77.504000);
        listing.setVehicleType(VehicleType.CAR);
        listing.setPricePerHour(new BigDecimal("40.00"));
        listing.setActive(true);
        listing = listingRepository.save(listing);

        LocalDate targetDate = LocalDate.now(IST).plusDays(4);
        AvailabilityRule rule = new AvailabilityRule();
        rule.setListing(listing);
        rule.setDayOfWeek(targetDate.getDayOfWeek());
        rule.setStartTime(LocalTime.of(8, 0));
        rule.setEndTime(LocalTime.of(20, 0));
        availabilityRuleRepository.save(rule);
    }

    @AfterEach
    void tearDown() {
        if (listing != null && listing.getId() != null) {
            jdbcTemplate.update("DELETE FROM bookings WHERE listing_id = ?", listing.getId());
            jdbcTemplate.update("DELETE FROM availability_rules WHERE listing_id = ?", listing.getId());
            jdbcTemplate.update("DELETE FROM listings WHERE id = ?", listing.getId());
        }
        if (driver != null && driver.getId() != null) {
            jdbcTemplate.update("DELETE FROM users WHERE id = ?", driver.getId());
        }
        if (owner != null && owner.getId() != null) {
            jdbcTemplate.update("DELETE FROM users WHERE id = ?", owner.getId());
        }
    }

    @Test
    void expireStalePendingBookings_cancelsExpiredPendingAndLeavesConfirmedUntouched() {
        LocalDate targetDate = LocalDate.now(IST).plusDays(4);

        Booking expiredPending = new Booking();
        expiredPending.setListing(listing);
        expiredPending.setDriver(driver);
        expiredPending.setStartTime(LocalDateTime.of(targetDate, LocalTime.of(9, 0)));
        expiredPending.setEndTime(LocalDateTime.of(targetDate, LocalTime.of(10, 0)));
        expiredPending.setTotalAmount(new BigDecimal("40.00"));
        expiredPending.setStatus(BookingStatus.PENDING);
        expiredPending.setPaymentStatus(PaymentStatus.UNPAID);
        expiredPending.setCreatedAt(LocalDateTime.now().minusMinutes(20));
        expiredPending = bookingRepository.save(expiredPending);

        Booking freshPending = new Booking();
        freshPending.setListing(listing);
        freshPending.setDriver(driver);
        freshPending.setStartTime(LocalDateTime.of(targetDate, LocalTime.of(11, 0)));
        freshPending.setEndTime(LocalDateTime.of(targetDate, LocalTime.of(12, 0)));
        freshPending.setTotalAmount(new BigDecimal("40.00"));
        freshPending.setStatus(BookingStatus.PENDING);
        freshPending.setPaymentStatus(PaymentStatus.UNPAID);
        freshPending.setCreatedAt(LocalDateTime.now().minusMinutes(2));
        freshPending = bookingRepository.save(freshPending);

        Booking oldConfirmed = new Booking();
        oldConfirmed.setListing(listing);
        oldConfirmed.setDriver(driver);
        oldConfirmed.setStartTime(LocalDateTime.of(targetDate, LocalTime.of(13, 0)));
        oldConfirmed.setEndTime(LocalDateTime.of(targetDate, LocalTime.of(14, 0)));
        oldConfirmed.setTotalAmount(new BigDecimal("40.00"));
        oldConfirmed.setStatus(BookingStatus.CONFIRMED);
        oldConfirmed.setPaymentStatus(PaymentStatus.UNPAID);
        oldConfirmed.setCreatedAt(LocalDateTime.now().minusMinutes(30));
        oldConfirmed = bookingRepository.save(oldConfirmed);

        bookingService.expireStalePendingBookings();

        Booking reloadedExpired = bookingRepository.findById(expiredPending.getId()).orElseThrow();
        Booking reloadedFresh = bookingRepository.findById(freshPending.getId()).orElseThrow();
        Booking reloadedConfirmed = bookingRepository.findById(oldConfirmed.getId()).orElseThrow();

        assertEquals(BookingStatus.CANCELLED, reloadedExpired.getStatus(), "Expired PENDING should be CANCELLED");
        assertEquals(BookingStatus.PENDING, reloadedFresh.getStatus(), "Fresh PENDING should remain PENDING");
        assertEquals(BookingStatus.CONFIRMED, reloadedConfirmed.getStatus(), "CONFIRMED should remain untouched");

        // Verify the expired booking's slot is now free for a new booking
        var rebooked = bookingService.createBooking(
                driver.getEmail(),
                new BookingRequest(listing.getId(), targetDate, LocalTime.of(9, 0), LocalTime.of(10, 0))
        );
        assertNotNull(rebooked.id());
        assertEquals(BookingStatus.PENDING, rebooked.status());
    }
}
