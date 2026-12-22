package com.urbanpark;

import com.urbanpark.dto.BookingRequest;
import com.urbanpark.entity.AvailabilityRule;
import com.urbanpark.entity.Listing;
import com.urbanpark.entity.User;
import com.urbanpark.entity.enums.Role;
import com.urbanpark.entity.enums.VehicleType;
import com.urbanpark.exception.ConflictException;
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
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("test")
class BookingConcurrencyTest {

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
    private AvailabilityRule rule;

    @BeforeEach
    void setUp() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);

        owner = new User();
        owner.setName("Concurrency Owner");
        owner.setEmail("conc-owner-" + suffix + "@urbanpark.test");
        owner.setPhone("910000" + suffix.substring(0, 4));
        owner.setPasswordHash("hashed");
        owner.setRole(Role.OWNER);
        owner = userRepository.save(owner);

        driver = new User();
        driver.setName("Concurrency Driver");
        driver.setEmail("conc-driver-" + suffix + "@urbanpark.test");
        driver.setPhone("920000" + suffix.substring(0, 4));
        driver.setPasswordHash("hashed");
        driver.setRole(Role.DRIVER);
        driver = userRepository.save(driver);

        listing = new Listing();
        listing.setOwner(owner);
        listing.setTitle("Concurrency Slot");
        listing.setDescription("Test listing for pessimistic locking");
        listing.setAddress("Test Street");
        listing.setCity("Greater Noida");
        listing.setLatitude(28.474400);
        listing.setLongitude(77.504000);
        listing.setVehicleType(VehicleType.CAR);
        listing.setPricePerHour(new BigDecimal("50.00"));
        listing.setActive(true);
        listing = listingRepository.save(listing);

        LocalDate targetDate = LocalDate.now(IST).plusDays(2);
        rule = new AvailabilityRule();
        rule.setListing(listing);
        rule.setDayOfWeek(targetDate.getDayOfWeek());
        rule.setStartTime(LocalTime.of(8, 0));
        rule.setEndTime(LocalTime.of(20, 0));
        rule = availabilityRuleRepository.save(rule);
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
    void tenConcurrentBookingsForSameSlot_onlyOneSucceeds() throws Exception {
        int threads = 10;
        LocalDate targetDate = LocalDate.now(IST).plusDays(2);
        BookingRequest request = new BookingRequest(
                listing.getId(),
                targetDate,
                LocalTime.of(10, 0),
                LocalTime.of(12, 0)
        );

        ExecutorService executor = Executors.newFixedThreadPool(threads);
        CountDownLatch readyLatch = new CountDownLatch(threads);
        CountDownLatch startLatch = new CountDownLatch(1);

        AtomicInteger successes = new AtomicInteger(0);
        AtomicInteger conflicts = new AtomicInteger(0);
        List<Throwable> unexpectedErrors = new ArrayList<>();

        List<Future<?>> futures = new ArrayList<>();
        for (int i = 0; i < threads; i++) {
            futures.add(executor.submit(() -> {
                readyLatch.countDown();
                startLatch.await();
                try {
                    bookingService.createBooking(driver.getEmail(), request);
                    successes.incrementAndGet();
                } catch (ConflictException ex) {
                    conflicts.incrementAndGet();
                } catch (Throwable t) {
                    synchronized (unexpectedErrors) {
                        unexpectedErrors.add(t);
                    }
                }
                return null;
            }));
        }

        assertTrue(readyLatch.await(10, TimeUnit.SECONDS), "All threads should be ready");
        startLatch.countDown();

        for (Future<?> future : futures) {
            future.get(15, TimeUnit.SECONDS);
        }
        executor.shutdown();
        assertTrue(executor.awaitTermination(5, TimeUnit.SECONDS));

        assertTrue(unexpectedErrors.isEmpty(), "Unexpected errors occurred: " + unexpectedErrors);
        assertEquals(1, successes.get(), "Exactly 1 booking should succeed");
        assertEquals(threads - 1, conflicts.get(), "Remaining 9 should fail with ConflictException");
    }
}
