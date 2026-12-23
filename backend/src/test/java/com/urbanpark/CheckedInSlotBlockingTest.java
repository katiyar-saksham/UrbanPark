package com.urbanpark;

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

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CheckedInSlotBlockingTest {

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
    private Listing listing;
    private LocalDate targetDate;
    private String driverToken;

    @BeforeEach
    void setUp() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        targetDate = AppTime.nowDate().plusDays(6);

        owner = new User();
        owner.setName("Checkin Slot Owner");
        owner.setEmail("ci-owner-" + suffix + "@urbanpark.test");
        owner.setPhone("941000" + suffix.substring(0, 4));
        owner.setPasswordHash("hashed");
        owner.setRole(Role.OWNER);
        owner = userRepository.save(owner);

        driver = new User();
        driver.setName("Checkin Slot Driver");
        driver.setEmail("ci-driver-" + suffix + "@urbanpark.test");
        driver.setPhone("942000" + suffix.substring(0, 4));
        driver.setPasswordHash("hashed");
        driver.setRole(Role.DRIVER);
        driver = userRepository.save(driver);

        listing = new Listing();
        listing.setOwner(owner);
        listing.setTitle("Checked-In Slot");
        listing.setDescription("Slot blocked by checked-in booking");
        listing.setAddress("Sector 22");
        listing.setCity("Greater Noida");
        listing.setLatitude(28.474400);
        listing.setLongitude(77.504000);
        listing.setVehicleType(VehicleType.CAR);
        listing.setPricePerHour(new BigDecimal("50.00"));
        listing.setActive(true);
        listing = listingRepository.save(listing);

        AvailabilityRule rule = new AvailabilityRule();
        rule.setListing(listing);
        rule.setDayOfWeek(targetDate.getDayOfWeek());
        rule.setStartTime(LocalTime.of(8, 0));
        rule.setEndTime(LocalTime.of(20, 0));
        availabilityRuleRepository.save(rule);

        Booking checkedInBooking = new Booking();
        checkedInBooking.setListing(listing);
        checkedInBooking.setDriver(driver);
        checkedInBooking.setStartTime(LocalDateTime.of(targetDate, LocalTime.of(10, 0)));
        checkedInBooking.setEndTime(LocalDateTime.of(targetDate, LocalTime.of(12, 0)));
        checkedInBooking.setTotalAmount(new BigDecimal("100.00"));
        checkedInBooking.setStatus(BookingStatus.CHECKED_IN);
        checkedInBooking.setPaymentStatus(PaymentStatus.PAID);
        bookingRepository.save(checkedInBooking);

        driverToken = "Bearer " + jwtService.generateToken(driver);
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
    void checkedInSlot_isHiddenFromSearchAndCannotBeBookedAgain() throws Exception {
        mockMvc.perform(get("/api/search")
                        .param("lat", "28.4744")
                        .param("lng", "77.5040")
                        .param("date", targetDate.toString())
                        .param("startTime", "10:30")
                        .param("endTime", "11:30")
                        .param("radiusKm", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].id", not(hasItem(listing.getId().intValue()))));

        mockMvc.perform(get("/api/search")
                        .param("lat", "28.4744")
                        .param("lng", "77.5040")
                        .param("date", targetDate.toString())
                        .param("startTime", "12:00")
                        .param("endTime", "13:00")
                        .param("radiusKm", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].id", hasItem(listing.getId().intValue())));

        String bookingJson = """
                {
                  "listingId": %d,
                  "date": "%s",
                  "startTime": "10:30",
                  "endTime": "11:30"
                }
                """.formatted(listing.getId(), targetDate);

        mockMvc.perform(post("/api/bookings")
                        .header("Authorization", driverToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bookingJson))
                .andExpect(status().isConflict());
    }
}
