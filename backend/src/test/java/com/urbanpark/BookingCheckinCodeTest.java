package com.urbanpark;

import com.jayway.jsonpath.JsonPath;
import com.urbanpark.config.AppTime;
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
import com.urbanpark.security.JwtService;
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
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.UUID;

import static org.hamcrest.Matchers.matchesPattern;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class BookingCheckinCodeTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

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
    private User otherDriver;
    private Listing listing;
    private LocalDate futureDate;

    private String ownerToken;
    private String driverToken;
    private String otherDriverToken;

    @BeforeEach
    void setUp() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        futureDate = AppTime.nowDate().plusDays(7);

        owner = new User();
        owner.setName("Code Owner");
        owner.setEmail("code-owner-" + suffix + "@urbanpark.test");
        owner.setPhone("951000" + suffix.substring(0, 4));
        owner.setPasswordHash("hashed");
        owner.setRole(Role.OWNER);
        owner = userRepository.save(owner);

        driver = new User();
        driver.setName("Code Driver");
        driver.setEmail("code-driver-" + suffix + "@urbanpark.test");
        driver.setPhone("952000" + suffix.substring(0, 4));
        driver.setPasswordHash("hashed");
        driver.setRole(Role.DRIVER);
        driver = userRepository.save(driver);

        otherDriver = new User();
        otherDriver.setName("Code Other Driver");
        otherDriver.setEmail("code-other-" + suffix + "@urbanpark.test");
        otherDriver.setPhone("953000" + suffix.substring(0, 4));
        otherDriver.setPasswordHash("hashed");
        otherDriver.setRole(Role.DRIVER);
        otherDriver = userRepository.save(otherDriver);

        listing = new Listing();
        listing.setOwner(owner);
        listing.setTitle("Checkin Code Slot");
        listing.setDescription("Slot for checkin code visibility tests");
        listing.setAddress("Sector 25");
        listing.setCity("Greater Noida");
        listing.setLatitude(28.474400);
        listing.setLongitude(77.504000);
        listing.setVehicleType(VehicleType.CAR);
        listing.setPricePerHour(new BigDecimal("50.00"));
        listing.setActive(true);
        listing = listingRepository.save(listing);

        AvailabilityRule rule = new AvailabilityRule();
        rule.setListing(listing);
        rule.setDayOfWeek(futureDate.getDayOfWeek());
        rule.setStartTime(LocalTime.of(8, 0));
        rule.setEndTime(LocalTime.of(20, 0));
        availabilityRuleRepository.save(rule);

        ownerToken = "Bearer " + jwtService.generateToken(owner);
        driverToken = "Bearer " + jwtService.generateToken(driver);
        otherDriverToken = "Bearer " + jwtService.generateToken(otherDriver);
    }

    @AfterEach
    void tearDown() {
        if (listing != null && listing.getId() != null) {
            jdbcTemplate.update("DELETE FROM bookings WHERE listing_id = ?", listing.getId());
            jdbcTemplate.update("DELETE FROM availability_rules WHERE listing_id = ?", listing.getId());
            jdbcTemplate.update("DELETE FROM listings WHERE id = ?", listing.getId());
        }
        for (User u : new User[]{otherDriver, driver, owner}) {
            if (u != null && u.getId() != null) {
                jdbcTemplate.update("DELETE FROM users WHERE id = ?", u.getId());
            }
        }
    }

    @Test
    void codeGeneratedOnPay_visibleOnlyToDriver_andNullForOwnerAndAfterCancel() throws Exception {
        String createJson = """
                {
                  "listingId": %d,
                  "date": "%s",
                  "startTime": "10:00",
                  "endTime": "12:00"
                }
                """.formatted(listing.getId(), futureDate);

        String createBody = mockMvc.perform(post("/api/bookings")
                        .header("Authorization", driverToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.checkinCode").value(nullValue()))
                .andReturn()
                .getResponse()
                .getContentAsString();

        long bookingId = ((Number) JsonPath.read(createBody, "$.id")).longValue();

        mockMvc.perform(patch("/api/bookings/" + bookingId + "/confirm")
                        .header("Authorization", ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONFIRMED"))
                .andExpect(jsonPath("$.checkinCode").value(nullValue()));

        String payBody = mockMvc.perform(patch("/api/bookings/" + bookingId + "/pay")
                        .header("Authorization", driverToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONFIRMED"))
                .andExpect(jsonPath("$.paymentStatus").value("PAID"))
                .andExpect(jsonPath("$.checkinCode", matchesPattern("^\\d{6}$")))
                .andReturn()
                .getResponse()
                .getContentAsString();

        String generatedCode = JsonPath.read(payBody, "$.checkinCode");
        assertNotNull(generatedCode);
        assertTrue(generatedCode.matches("^\\d{6}$"));

        Booking reloaded = bookingRepository.findById(bookingId).orElseThrow();
        assertEquals(generatedCode, reloaded.getCheckinCode());

        // Driver sees the code in /mine and /{id}
        mockMvc.perform(get("/api/bookings/mine")
                        .header("Authorization", driverToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(bookingId))
                .andExpect(jsonPath("$[0].checkinCode").value(generatedCode));

        mockMvc.perform(get("/api/bookings/" + bookingId)
                        .header("Authorization", driverToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.checkinCode").value(generatedCode));

        // Owner sees null on every owner-facing response
        mockMvc.perform(get("/api/owner/bookings")
                        .header("Authorization", ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(bookingId))
                .andExpect(jsonPath("$[0].checkinCode").value(nullValue()));

        mockMvc.perform(get("/api/bookings/" + bookingId)
                        .header("Authorization", ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.checkinCode").value(nullValue()));

        // Another driver cannot access the booking or its code
        mockMvc.perform(get("/api/bookings/" + bookingId)
                        .header("Authorization", otherDriverToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/bookings/mine")
                        .header("Authorization", otherDriverToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        // Cancel clears/hides the code
        mockMvc.perform(patch("/api/bookings/" + bookingId + "/cancel")
                        .header("Authorization", driverToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"))
                .andExpect(jsonPath("$.paymentStatus").value("REFUNDED"))
                .andExpect(jsonPath("$.checkinCode").value(nullValue()));

        mockMvc.perform(get("/api/bookings/" + bookingId)
                        .header("Authorization", driverToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.checkinCode").value(nullValue()));

        Booking cancelled = bookingRepository.findById(bookingId).orElseThrow();
        assertNull(cancelled.getCheckinCode());
    }

    @Test
    void ownerCompleteResponse_returnsNullCheckinCode() throws Exception {
        LocalDateTime start = AppTime.nowDateTime().minusMinutes(10);
        Booking booking = new Booking();
        booking.setListing(listing);
        booking.setDriver(driver);
        booking.setStartTime(start);
        booking.setEndTime(start.plusHours(2));
        booking.setTotalAmount(new BigDecimal("100.00"));
        booking.setStatus(BookingStatus.CHECKED_IN);
        booking.setPaymentStatus(PaymentStatus.PAID);
        booking.setCheckinCode("042007");
        booking = bookingRepository.save(booking);

        mockMvc.perform(patch("/api/bookings/" + booking.getId() + "/complete")
                        .header("Authorization", ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.checkinCode").value(nullValue()));
    }
}
