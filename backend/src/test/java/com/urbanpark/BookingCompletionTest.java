package com.urbanpark;

import com.urbanpark.config.AppTime;
import com.urbanpark.entity.Booking;
import com.urbanpark.entity.Listing;
import com.urbanpark.entity.User;
import com.urbanpark.entity.enums.BookingStatus;
import com.urbanpark.entity.enums.PaymentStatus;
import com.urbanpark.entity.enums.Role;
import com.urbanpark.entity.enums.VehicleType;
import com.urbanpark.repository.BookingRepository;
import com.urbanpark.repository.ListingRepository;
import com.urbanpark.repository.UserRepository;
import com.urbanpark.security.JwtService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class BookingCompletionTest {

    @Autowired
    private MockMvc mockMvc;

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
        String suffix = UUID.randomUUID().toString().substring(0, 8);

        owner = new User();
        owner.setName("Comp Owner");
        owner.setEmail("comp-owner-" + suffix + "@urbanpark.test");
        owner.setPhone("911000" + suffix.substring(0, 4));
        owner.setPasswordHash("hashed");
        owner.setRole(Role.OWNER);
        owner = userRepository.save(owner);

        otherOwner = new User();
        otherOwner.setName("Comp Other Owner");
        otherOwner.setEmail("comp-other-" + suffix + "@urbanpark.test");
        otherOwner.setPhone("912000" + suffix.substring(0, 4));
        otherOwner.setPasswordHash("hashed");
        otherOwner.setRole(Role.OWNER);
        otherOwner = userRepository.save(otherOwner);

        driver = new User();
        driver.setName("Comp Driver");
        driver.setEmail("comp-driver-" + suffix + "@urbanpark.test");
        driver.setPhone("913000" + suffix.substring(0, 4));
        driver.setPasswordHash("hashed");
        driver.setRole(Role.DRIVER);
        driver = userRepository.save(driver);

        listing = new Listing();
        listing.setOwner(owner);
        listing.setTitle("Completion Test Slot");
        listing.setDescription("Slot for completion lifecycle tests");
        listing.setAddress("Sector 10");
        listing.setCity("Greater Noida");
        listing.setLatitude(28.474400);
        listing.setLongitude(77.504000);
        listing.setVehicleType(VehicleType.CAR);
        listing.setPricePerHour(new BigDecimal("50.00"));
        listing.setActive(true);
        listing = listingRepository.save(listing);

        ownerToken = "Bearer " + jwtService.generateToken(owner);
        otherOwnerToken = "Bearer " + jwtService.generateToken(otherOwner);
        driverToken = "Bearer " + jwtService.generateToken(driver);
    }

    @AfterEach
    void tearDown() {
        if (listing != null && listing.getId() != null) {
            jdbcTemplate.update("DELETE FROM bookings WHERE listing_id = ?", listing.getId());
            jdbcTemplate.update("DELETE FROM listings WHERE id = ?", listing.getId());
        }
        if (driver != null && driver.getId() != null) {
            jdbcTemplate.update("DELETE FROM users WHERE id = ?", driver.getId());
        }
        if (otherOwner != null && otherOwner.getId() != null) {
            jdbcTemplate.update("DELETE FROM users WHERE id = ?", otherOwner.getId());
        }
        if (owner != null && owner.getId() != null) {
            jdbcTemplate.update("DELETE FROM users WHERE id = ?", owner.getId());
        }
    }

    private Booking createBooking(LocalDateTime startTime, BookingStatus status, PaymentStatus paymentStatus) {
        Booking booking = new Booking();
        booking.setListing(listing);
        booking.setDriver(driver);
        booking.setStartTime(startTime);
        booking.setEndTime(startTime.plusHours(2));
        booking.setTotalAmount(new BigDecimal("100.00"));
        booking.setStatus(status);
        booking.setPaymentStatus(paymentStatus);
        return bookingRepository.save(booking);
    }

    private Booking createCheckedInBooking(LocalDateTime startTime, PaymentStatus paymentStatus) {
        return createBooking(startTime, BookingStatus.CHECKED_IN, paymentStatus);
    }

    @Test
    void checkedInPaidCompletion_succeeds() throws Exception {
        Booking booking = createCheckedInBooking(AppTime.nowDateTime().minusMinutes(10), PaymentStatus.PAID);

        mockMvc.perform(patch("/api/bookings/" + booking.getId() + "/complete")
                        .header("Authorization", ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.paymentStatus").value("PAID"));

        Booking reloaded = bookingRepository.findById(booking.getId()).orElseThrow();
        assertEquals(BookingStatus.COMPLETED, reloaded.getStatus());
    }

    @Test
    void earlyCheckOutAfterCheckIn_succeeds() throws Exception {
        Booking booking = createCheckedInBooking(AppTime.nowDateTime().plusMinutes(10), PaymentStatus.PAID);

        mockMvc.perform(patch("/api/bookings/" + booking.getId() + "/complete")
                        .header("Authorization", ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.paymentStatus").value("PAID"));

        Booking reloaded = bookingRepository.findById(booking.getId()).orElseThrow();
        assertEquals(BookingStatus.COMPLETED, reloaded.getStatus());
    }

    @Test
    void confirmedPaidCompletion_returns409() throws Exception {
        Booking booking = createBooking(AppTime.nowDateTime().minusMinutes(10), BookingStatus.CONFIRMED, PaymentStatus.PAID);

        mockMvc.perform(patch("/api/bookings/" + booking.getId() + "/complete")
                        .header("Authorization", ownerToken))
                .andExpect(status().isConflict());

        Booking reloaded = bookingRepository.findById(booking.getId()).orElseThrow();
        assertEquals(BookingStatus.CONFIRMED, reloaded.getStatus());
    }

    @Test
    void doubleCheckOut_returns409() throws Exception {
        Booking booking = createCheckedInBooking(AppTime.nowDateTime().minusMinutes(10), PaymentStatus.PAID);

        mockMvc.perform(patch("/api/bookings/" + booking.getId() + "/complete")
                        .header("Authorization", ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"));

        mockMvc.perform(patch("/api/bookings/" + booking.getId() + "/complete")
                        .header("Authorization", ownerToken))
                .andExpect(status().isConflict());

        Booking reloaded = bookingRepository.findById(booking.getId()).orElseThrow();
        assertEquals(BookingStatus.COMPLETED, reloaded.getStatus());
    }

    @Test
    void unpaidCompletion_returns409() throws Exception {
        Booking booking = createCheckedInBooking(AppTime.nowDateTime().minusMinutes(10), PaymentStatus.UNPAID);

        mockMvc.perform(patch("/api/bookings/" + booking.getId() + "/complete")
                        .header("Authorization", ownerToken))
                .andExpect(status().isConflict());

        Booking reloaded = bookingRepository.findById(booking.getId()).orElseThrow();
        assertEquals(BookingStatus.CHECKED_IN, reloaded.getStatus());
    }

    @Test
    void anotherOwnerCompletion_returns403() throws Exception {
        Booking booking = createCheckedInBooking(AppTime.nowDateTime().minusMinutes(10), PaymentStatus.PAID);

        mockMvc.perform(patch("/api/bookings/" + booking.getId() + "/complete")
                        .header("Authorization", otherOwnerToken))
                .andExpect(status().isForbidden());

        Booking reloaded = bookingRepository.findById(booking.getId()).orElseThrow();
        assertEquals(BookingStatus.CHECKED_IN, reloaded.getStatus());
    }

    @Test
    void pendingCompletion_returns409() throws Exception {
        Booking booking = createBooking(AppTime.nowDateTime().minusMinutes(10), BookingStatus.PENDING, PaymentStatus.UNPAID);

        mockMvc.perform(patch("/api/bookings/" + booking.getId() + "/complete")
                        .header("Authorization", ownerToken))
                .andExpect(status().isConflict());

        Booking reloaded = bookingRepository.findById(booking.getId()).orElseThrow();
        assertEquals(BookingStatus.PENDING, reloaded.getStatus());
    }

    @Test
    void cancelledCompletion_returns409() throws Exception {
        Booking booking = createBooking(AppTime.nowDateTime().minusMinutes(10), BookingStatus.CANCELLED, PaymentStatus.UNPAID);

        mockMvc.perform(patch("/api/bookings/" + booking.getId() + "/complete")
                        .header("Authorization", ownerToken))
                .andExpect(status().isConflict());

        Booking reloaded = bookingRepository.findById(booking.getId()).orElseThrow();
        assertEquals(BookingStatus.CANCELLED, reloaded.getStatus());
    }

    @Test
    void driverCompletion_returns403() throws Exception {
        Booking booking = createCheckedInBooking(AppTime.nowDateTime().minusMinutes(10), PaymentStatus.PAID);

        mockMvc.perform(patch("/api/bookings/" + booking.getId() + "/complete")
                        .header("Authorization", driverToken))
                .andExpect(status().isForbidden());

        Booking reloaded = bookingRepository.findById(booking.getId()).orElseThrow();
        assertEquals(BookingStatus.CHECKED_IN, reloaded.getStatus());
    }
}
