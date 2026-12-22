package com.urbanpark;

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
import java.time.ZoneId;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SecurityIntegrationTest {

    private static final ZoneId IST = ZoneId.of("Asia/Kolkata");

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

    private User owner1;
    private User owner2;
    private User driver;
    private Listing owner1Listing;
    private Booking owner1Booking;

    private String owner1Token;
    private String owner2Token;
    private String driverToken;

    @BeforeEach
    void setUp() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);

        owner1 = new User();
        owner1.setName("Sec Owner 1");
        owner1.setEmail("sec-owner1-" + suffix + "@urbanpark.test");
        owner1.setPhone("930000" + suffix.substring(0, 4));
        owner1.setPasswordHash("hashed");
        owner1.setRole(Role.OWNER);
        owner1 = userRepository.save(owner1);

        owner2 = new User();
        owner2.setName("Sec Owner 2");
        owner2.setEmail("sec-owner2-" + suffix + "@urbanpark.test");
        owner2.setPhone("940000" + suffix.substring(0, 4));
        owner2.setPasswordHash("hashed");
        owner2.setRole(Role.OWNER);
        owner2 = userRepository.save(owner2);

        driver = new User();
        driver.setName("Sec Driver");
        driver.setEmail("sec-driver-" + suffix + "@urbanpark.test");
        driver.setPhone("950000" + suffix.substring(0, 4));
        driver.setPasswordHash("hashed");
        driver.setRole(Role.DRIVER);
        driver = userRepository.save(driver);

        owner1Listing = new Listing();
        owner1Listing.setOwner(owner1);
        owner1Listing.setTitle("Owner 1 Bay");
        owner1Listing.setDescription("Covered slot");
        owner1Listing.setAddress("Sector 1");
        owner1Listing.setCity("Greater Noida");
        owner1Listing.setLatitude(28.474400);
        owner1Listing.setLongitude(77.504000);
        owner1Listing.setVehicleType(VehicleType.CAR);
        owner1Listing.setPricePerHour(new BigDecimal("60.00"));
        owner1Listing.setActive(true);
        owner1Listing = listingRepository.save(owner1Listing);

        LocalDate futureDate = LocalDate.now(IST).plusDays(3);
        AvailabilityRule rule = new AvailabilityRule();
        rule.setListing(owner1Listing);
        rule.setDayOfWeek(futureDate.getDayOfWeek());
        rule.setStartTime(LocalTime.of(8, 0));
        rule.setEndTime(LocalTime.of(20, 0));
        availabilityRuleRepository.save(rule);

        owner1Booking = new Booking();
        owner1Booking.setListing(owner1Listing);
        owner1Booking.setDriver(driver);
        owner1Booking.setStartTime(LocalDateTime.of(futureDate, LocalTime.of(10, 0)));
        owner1Booking.setEndTime(LocalDateTime.of(futureDate, LocalTime.of(12, 0)));
        owner1Booking.setTotalAmount(new BigDecimal("120.00"));
        owner1Booking.setStatus(BookingStatus.PENDING);
        owner1Booking.setPaymentStatus(PaymentStatus.UNPAID);
        owner1Booking = bookingRepository.save(owner1Booking);

        owner1Token = "Bearer " + jwtService.generateToken(owner1);
        owner2Token = "Bearer " + jwtService.generateToken(owner2);
        driverToken = "Bearer " + jwtService.generateToken(driver);
    }

    @AfterEach
    void tearDown() {
        if (owner1Listing != null && owner1Listing.getId() != null) {
            jdbcTemplate.update("DELETE FROM bookings WHERE listing_id = ?", owner1Listing.getId());
            jdbcTemplate.update("DELETE FROM availability_rules WHERE listing_id = ?", owner1Listing.getId());
            jdbcTemplate.update("DELETE FROM listings WHERE id = ?", owner1Listing.getId());
        }
        if (driver != null && driver.getId() != null) {
            jdbcTemplate.update("DELETE FROM users WHERE id = ?", driver.getId());
        }
        if (owner2 != null && owner2.getId() != null) {
            jdbcTemplate.update("DELETE FROM users WHERE id = ?", owner2.getId());
        }
        if (owner1 != null && owner1.getId() != null) {
            jdbcTemplate.update("DELETE FROM users WHERE id = ?", owner1.getId());
        }
    }

    @Test
    void driverGets403OnOwnerEndpointsAndListingMutations() throws Exception {
        String listingJson = """
                {
                  "title": "Blocked Listing",
                  "description": "Test",
                  "address": "123 Street",
                  "city": "Noida",
                  "latitude": 28.5,
                  "longitude": 77.3,
                  "vehicleType": "CAR",
                  "pricePerHour": 50.00
                }
                """;

        mockMvc.perform(get("/api/owner/bookings").header("Authorization", driverToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/owner/earnings").header("Authorization", driverToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/listings")
                        .header("Authorization", driverToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(listingJson))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/api/listings/" + owner1Listing.getId())
                        .header("Authorization", driverToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(listingJson))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/listings/" + owner1Listing.getId())
                        .header("Authorization", driverToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void ownerGets403OnDriverBookingCreateAndPay() throws Exception {
        LocalDate futureDate = LocalDate.now(IST).plusDays(3);
        String bookingJson = """
                {
                  "listingId": %d,
                  "date": "%s",
                  "startTime": "14:00",
                  "endTime": "15:00"
                }
                """.formatted(owner1Listing.getId(), futureDate);

        mockMvc.perform(post("/api/bookings")
                        .header("Authorization", owner1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bookingJson))
                .andExpect(status().isForbidden());

        mockMvc.perform(patch("/api/bookings/" + owner1Booking.getId() + "/pay")
                        .header("Authorization", owner1Token))
                .andExpect(status().isForbidden());
    }

    @Test
    void ownerCannotModifyAnotherOwnersListingOrBooking() throws Exception {
        String updateJson = """
                {
                  "title": "Hijacked Title",
                  "description": "Test",
                  "address": "123 Street",
                  "city": "Noida",
                  "latitude": 28.5,
                  "longitude": 77.3,
                  "vehicleType": "CAR",
                  "pricePerHour": 50.00
                }
                """;

        mockMvc.perform(put("/api/listings/" + owner1Listing.getId())
                        .header("Authorization", owner2Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateJson))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/listings/" + owner1Listing.getId())
                        .header("Authorization", owner2Token))
                .andExpect(status().isForbidden());

        mockMvc.perform(patch("/api/bookings/" + owner1Booking.getId() + "/confirm")
                        .header("Authorization", owner2Token))
                .andExpect(status().isForbidden());

        mockMvc.perform(patch("/api/bookings/" + owner1Booking.getId() + "/cancel")
                        .header("Authorization", owner2Token))
                .andExpect(status().isForbidden());

        mockMvc.perform(patch("/api/bookings/" + owner1Booking.getId() + "/complete")
                        .header("Authorization", owner2Token))
                .andExpect(status().isForbidden());
    }
}
