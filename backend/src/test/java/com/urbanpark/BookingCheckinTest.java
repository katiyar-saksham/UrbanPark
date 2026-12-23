package com.urbanpark;

import com.urbanpark.config.AppTime;
import com.urbanpark.entity.Booking;
import com.urbanpark.entity.Listing;
import com.urbanpark.entity.User;
import com.urbanpark.entity.enums.BookingStatus;
import com.urbanpark.entity.enums.PaymentStatus;
import com.urbanpark.entity.enums.Role;
import com.urbanpark.entity.enums.VehicleType;
import com.urbanpark.exception.BadRequestException;
import com.urbanpark.exception.ConflictException;
import com.urbanpark.repository.BookingRepository;
import com.urbanpark.repository.ListingRepository;
import com.urbanpark.repository.UserRepository;
import com.urbanpark.security.JwtService;
import com.urbanpark.service.BookingService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class BookingCheckinTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private BookingService bookingService;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ListingRepository listingRepository;

    @Autowired
    private BookingRepository bookingRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private User owner;
    private User otherOwner;
    private User driver;
    private Listing listing;

    private String ownerToken;
    private String otherOwnerToken;
    private String driverToken;

    @BeforeEach
    void setUp() {
        AppTime.resetClock();
        String suffix = UUID.randomUUID().toString().substring(0, 8);

        owner = new User();
        owner.setName("Checkin Owner");
        owner.setEmail("ci-t3-owner-" + suffix + "@urbanpark.test");
        owner.setPhone("961000" + suffix.substring(0, 4));
        owner.setPasswordHash("hashed");
        owner.setRole(Role.OWNER);
        owner = userRepository.save(owner);

        otherOwner = new User();
        otherOwner.setName("Checkin Other Owner");
        otherOwner.setEmail("ci-t3-other-" + suffix + "@urbanpark.test");
        otherOwner.setPhone("962000" + suffix.substring(0, 4));
        otherOwner.setPasswordHash("hashed");
        otherOwner.setRole(Role.OWNER);
        otherOwner = userRepository.save(otherOwner);

        driver = new User();
        driver.setName("Checkin Driver");
        driver.setEmail("ci-t3-driver-" + suffix + "@urbanpark.test");
        driver.setPhone("963000" + suffix.substring(0, 4));
        driver.setPasswordHash("hashed");
        driver.setRole(Role.DRIVER);
        driver = userRepository.save(driver);

        listing = new Listing();
        listing.setOwner(owner);
        listing.setTitle("Checkin T3 Slot");
        listing.setDescription("Slot for check-in tests");
        listing.setAddress("Sector 30");
        listing.setCity("Greater Noida");
        listing.setLatitude(28.474400);
        listing.setLongitude(77.504000);
        listing.setVehicleType(VehicleType.CAR);
        listing.setPricePerHour(new BigDecimal("60.00"));
        listing.setActive(true);
        listing = listingRepository.save(listing);

        ownerToken = "Bearer " + jwtService.generateToken(owner);
        otherOwnerToken = "Bearer " + jwtService.generateToken(otherOwner);
        driverToken = "Bearer " + jwtService.generateToken(driver);
    }

    @AfterEach
    void tearDown() {
        AppTime.resetClock();
        if (listing != null && listing.getId() != null) {
            jdbcTemplate.update("DELETE FROM bookings WHERE listing_id = ?", listing.getId());
            jdbcTemplate.update("DELETE FROM listings WHERE id = ?", listing.getId());
        }
        for (User u : new User[]{driver, otherOwner, owner}) {
            if (u != null && u.getId() != null) {
                jdbcTemplate.update("DELETE FROM users WHERE id = ?", u.getId());
            }
        }
    }

    private Booking createBooking(LocalDateTime startTime, LocalDateTime endTime,
                                  BookingStatus status, PaymentStatus paymentStatus, String code) {
        Booking booking = new Booking();
        booking.setListing(listing);
        booking.setDriver(driver);
        booking.setStartTime(startTime);
        booking.setEndTime(endTime);
        booking.setTotalAmount(new BigDecimal("120.00"));
        booking.setStatus(status);
        booking.setPaymentStatus(paymentStatus);
        booking.setCheckinCode(code);
        booking.setCheckinAttempts(0);
        return bookingRepository.save(booking);
    }

    @Test
    void checkIn_succeedsInsideWindowAndAtBothInclusiveEdges_andHidesCodeInResponse() throws Exception {
        LocalDateTime start = LocalDateTime.of(2026, 12, 24, 10, 0);
        LocalDateTime end = LocalDateTime.of(2026, 12, 24, 12, 0);

        Booking atOpenEdge = createBooking(start, end, BookingStatus.CONFIRMED, PaymentStatus.PAID, "007123");
        AppTime.setFixedClock(start.minusMinutes(15));
        mockMvc.perform(patch("/api/bookings/" + atOpenEdge.getId() + "/check-in")
                        .header("Authorization", ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"007123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CHECKED_IN"))
                .andExpect(jsonPath("$.checkinCode").value(nullValue()));

        Booking atEndEdge = createBooking(start, end, BookingStatus.CONFIRMED, PaymentStatus.PAID, "654321");
        AppTime.setFixedClock(end);
        mockMvc.perform(patch("/api/bookings/" + atEndEdge.getId() + "/check-in")
                        .header("Authorization", ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"654321\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CHECKED_IN"))
                .andExpect(jsonPath("$.checkinCode").value(nullValue()));

        assertEquals(BookingStatus.CHECKED_IN, bookingRepository.findById(atOpenEdge.getId()).orElseThrow().getStatus());
        assertEquals(BookingStatus.CHECKED_IN, bookingRepository.findById(atEndEdge.getId()).orElseThrow().getStatus());
    }

    @Test
    void checkIn_outsideWindowAndInvalidFormat_rejectedWithoutCountingAttempts() throws Exception {
        LocalDateTime start = LocalDateTime.of(2026, 12, 24, 10, 0);
        LocalDateTime end = LocalDateTime.of(2026, 12, 24, 12, 0);
        Booking booking = createBooking(start, end, BookingStatus.CONFIRMED, PaymentStatus.PAID, "123456");

        // 1 second before window opens -> 409, no attempt counted
        AppTime.setFixedClock(start.minusMinutes(15).minusSeconds(1));
        mockMvc.perform(patch("/api/bookings/" + booking.getId() + "/check-in")
                        .header("Authorization", ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"999999\"}"))
                .andExpect(status().isConflict());

        // 1 second after end -> 409, no attempt counted
        AppTime.setFixedClock(end.plusSeconds(1));
        mockMvc.perform(patch("/api/bookings/" + booking.getId() + "/check-in")
                        .header("Authorization", ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"999999\"}"))
                .andExpect(status().isConflict());

        // Inside window with invalid format -> 400, no attempt counted
        AppTime.setFixedClock(start.plusMinutes(10));
        mockMvc.perform(patch("/api/bookings/" + booking.getId() + "/check-in")
                        .header("Authorization", ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"12ab\"}"))
                .andExpect(status().isBadRequest());

        Booking reloaded = bookingRepository.findById(booking.getId()).orElseThrow();
        assertEquals(0, reloaded.getCheckinAttempts());
        assertEquals(BookingStatus.CONFIRMED, reloaded.getStatus());
    }

    @Test
    void checkIn_unpaidRejectedWith409_andWrongCodePersistsAndLocksAfterFiveAttempts() throws Exception {
        LocalDateTime start = LocalDateTime.of(2026, 12, 24, 10, 0);
        LocalDateTime end = LocalDateTime.of(2026, 12, 24, 12, 0);
        AppTime.setFixedClock(start.plusMinutes(10));

        Booking unpaid = createBooking(start, end, BookingStatus.CONFIRMED, PaymentStatus.UNPAID, null);
        mockMvc.perform(patch("/api/bookings/" + unpaid.getId() + "/check-in")
                        .header("Authorization", ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"123456\"}"))
                .andExpect(status().isConflict());

        Booking paid = createBooking(start, end, BookingStatus.CONFIRMED, PaymentStatus.PAID, "123456");
        for (int i = 1; i <= 5; i++) {
            mockMvc.perform(patch("/api/bookings/" + paid.getId() + "/check-in")
                            .header("Authorization", ownerToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"code\":\"000000\"}"))
                    .andExpect(status().isBadRequest());

            Booking afterWrong = bookingRepository.findById(paid.getId()).orElseThrow();
            assertEquals(i, afterWrong.getCheckinAttempts());
        }

        // Even correct code returns 409 once 5 wrong attempts have occurred
        mockMvc.perform(patch("/api/bookings/" + paid.getId() + "/check-in")
                        .header("Authorization", ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"123456\"}"))
                .andExpect(status().isConflict());

        Booking reloaded = bookingRepository.findById(paid.getId()).orElseThrow();
        assertEquals(5, reloaded.getCheckinAttempts());
        assertEquals(BookingStatus.CONFIRMED, reloaded.getStatus());
    }

    @Test
    void checkIn_concurrentWrongAttempts_neverExceedFive() throws Exception {
        LocalDateTime start = LocalDateTime.of(2026, 12, 24, 10, 0);
        LocalDateTime end = LocalDateTime.of(2026, 12, 24, 12, 0);
        AppTime.setFixedClock(start.plusMinutes(5));
        Booking booking = createBooking(start, end, BookingStatus.CONFIRMED, PaymentStatus.PAID, "123456");

        int threads = 10;
        ExecutorService executor = Executors.newFixedThreadPool(threads);
        CountDownLatch readyLatch = new CountDownLatch(threads);
        CountDownLatch startLatch = new CountDownLatch(1);
        AtomicInteger badRequests = new AtomicInteger(0);
        AtomicInteger conflicts = new AtomicInteger(0);
        List<Throwable> unexpected = new ArrayList<>();

        List<Future<?>> futures = new ArrayList<>();
        for (int i = 0; i < threads; i++) {
            futures.add(executor.submit(() -> {
                readyLatch.countDown();
                startLatch.await();
                try {
                    bookingService.checkIn(booking.getId(), owner.getEmail(), "999999");
                } catch (BadRequestException ex) {
                    badRequests.incrementAndGet();
                } catch (ConflictException ex) {
                    conflicts.incrementAndGet();
                } catch (Throwable t) {
                    synchronized (unexpected) {
                        unexpected.add(t);
                    }
                }
                return null;
            }));
        }

        assertTrue(readyLatch.await(10, TimeUnit.SECONDS));
        startLatch.countDown();
        for (Future<?> f : futures) {
            f.get(15, TimeUnit.SECONDS);
        }
        executor.shutdown();
        assertTrue(executor.awaitTermination(5, TimeUnit.SECONDS));

        assertTrue(unexpected.isEmpty(), "Unexpected errors: " + unexpected);
        assertEquals(5, badRequests.get());
        assertEquals(threads - 5, conflicts.get());
        assertEquals(5, bookingRepository.findById(booking.getId()).orElseThrow().getCheckinAttempts());
    }

    @Test
    void checkIn_driverAndOtherOwnerRejectedWith403() throws Exception {
        LocalDateTime start = LocalDateTime.of(2026, 12, 24, 10, 0);
        LocalDateTime end = LocalDateTime.of(2026, 12, 24, 12, 0);
        AppTime.setFixedClock(start.plusMinutes(5));
        Booking booking = createBooking(start, end, BookingStatus.CONFIRMED, PaymentStatus.PAID, "123456");

        mockMvc.perform(patch("/api/bookings/" + booking.getId() + "/check-in")
                        .header("Authorization", driverToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"123456\"}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(patch("/api/bookings/" + booking.getId() + "/check-in")
                        .header("Authorization", otherOwnerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"123456\"}"))
                .andExpect(status().isForbidden());

        assertEquals(BookingStatus.CONFIRMED, bookingRepository.findById(booking.getId()).orElseThrow().getStatus());
    }

    @Test
    void cancelRules_checkedInNeverCancellable_andNoShowAfterEndOnlyOwnerCanCancelConfirmed() throws Exception {
        LocalDateTime start = LocalDateTime.of(2026, 12, 24, 10, 0);
        LocalDateTime end = LocalDateTime.of(2026, 12, 24, 12, 0);

        Booking checkedIn = createBooking(start, end, BookingStatus.CHECKED_IN, PaymentStatus.PAID, "123456");
        AppTime.setFixedClock(start.minusMinutes(10));
        mockMvc.perform(patch("/api/bookings/" + checkedIn.getId() + "/cancel")
                        .header("Authorization", driverToken))
                .andExpect(status().isConflict());
        mockMvc.perform(patch("/api/bookings/" + checkedIn.getId() + "/cancel")
                        .header("Authorization", ownerToken))
                .andExpect(status().isConflict());

        AppTime.setFixedClock(end.plusMinutes(10));
        mockMvc.perform(patch("/api/bookings/" + checkedIn.getId() + "/cancel")
                        .header("Authorization", ownerToken))
                .andExpect(status().isConflict());

        // CONFIRMED booking between start and end -> neither driver nor owner can cancel
        Booking noShow = createBooking(start, end, BookingStatus.CONFIRMED, PaymentStatus.PAID, "654321");
        AppTime.setFixedClock(start.plusMinutes(30));
        mockMvc.perform(patch("/api/bookings/" + noShow.getId() + "/cancel")
                        .header("Authorization", ownerToken))
                .andExpect(status().isConflict());
        mockMvc.perform(patch("/api/bookings/" + noShow.getId() + "/cancel")
                        .header("Authorization", driverToken))
                .andExpect(status().isConflict());

        // At exact endTime -> still blocked for owner
        AppTime.setFixedClock(end);
        mockMvc.perform(patch("/api/bookings/" + noShow.getId() + "/cancel")
                        .header("Authorization", ownerToken))
                .andExpect(status().isConflict());

        // After endTime -> driver still blocked, owner can cancel (PAID -> REFUNDED)
        AppTime.setFixedClock(end.plusSeconds(1));
        mockMvc.perform(patch("/api/bookings/" + noShow.getId() + "/cancel")
                        .header("Authorization", driverToken))
                .andExpect(status().isConflict());

        mockMvc.perform(patch("/api/bookings/" + noShow.getId() + "/cancel")
                        .header("Authorization", ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"))
                .andExpect(jsonPath("$.paymentStatus").value("REFUNDED"))
                .andExpect(jsonPath("$.checkinCode").value(nullValue()));

        Booking reloaded = bookingRepository.findById(noShow.getId()).orElseThrow();
        assertEquals(BookingStatus.CANCELLED, reloaded.getStatus());
        assertEquals(PaymentStatus.REFUNDED, reloaded.getPaymentStatus());
        assertNull(reloaded.getCheckinCode());

        // PENDING after endTime -> owner cannot use no-show cancel
        Booking expiredPending = createBooking(start, end, BookingStatus.PENDING, PaymentStatus.UNPAID, null);
        mockMvc.perform(patch("/api/bookings/" + expiredPending.getId() + "/cancel")
                        .header("Authorization", ownerToken))
                .andExpect(status().isConflict());
    }
}
