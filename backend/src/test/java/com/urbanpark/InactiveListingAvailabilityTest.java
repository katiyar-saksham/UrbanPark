package com.urbanpark;

import com.urbanpark.config.AppTime;
import com.urbanpark.entity.AvailabilityRule;
import com.urbanpark.entity.Listing;
import com.urbanpark.entity.User;
import com.urbanpark.entity.enums.Role;
import com.urbanpark.entity.enums.VehicleType;
import com.urbanpark.repository.AvailabilityRuleRepository;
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
import java.time.LocalTime;
import java.util.UUID;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class InactiveListingAvailabilityTest {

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
    private JdbcTemplate jdbcTemplate;

    private User owner;
    private User otherOwner;
    private User driver;
    private Listing inactiveListing;
    private Listing activeListing;
    private LocalDate futureDate;

    private String ownerToken;
    private String otherOwnerToken;
    private String driverToken;

    @BeforeEach
    void setUp() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        futureDate = AppTime.nowDate().plusDays(5);

        owner = new User();
        owner.setName("Inact Owner");
        owner.setEmail("inact-owner-" + suffix + "@urbanpark.test");
        owner.setPhone("921000" + suffix.substring(0, 4));
        owner.setPasswordHash("hashed");
        owner.setRole(Role.OWNER);
        owner = userRepository.save(owner);

        otherOwner = new User();
        otherOwner.setName("Inact Other Owner");
        otherOwner.setEmail("inact-other-" + suffix + "@urbanpark.test");
        otherOwner.setPhone("922000" + suffix.substring(0, 4));
        otherOwner.setPasswordHash("hashed");
        otherOwner.setRole(Role.OWNER);
        otherOwner = userRepository.save(otherOwner);

        driver = new User();
        driver.setName("Inact Driver");
        driver.setEmail("inact-driver-" + suffix + "@urbanpark.test");
        driver.setPhone("923000" + suffix.substring(0, 4));
        driver.setPasswordHash("hashed");
        driver.setRole(Role.DRIVER);
        driver = userRepository.save(driver);

        inactiveListing = new Listing();
        inactiveListing.setOwner(owner);
        inactiveListing.setTitle("Inactive Bay");
        inactiveListing.setDescription("Deactivated test bay");
        inactiveListing.setAddress("Sector 15");
        inactiveListing.setCity("Greater Noida");
        inactiveListing.setLatitude(28.474400);
        inactiveListing.setLongitude(77.504000);
        inactiveListing.setVehicleType(VehicleType.CAR);
        inactiveListing.setPricePerHour(new BigDecimal("55.00"));
        inactiveListing.setActive(false);
        inactiveListing = listingRepository.save(inactiveListing);

        AvailabilityRule inactiveRule = new AvailabilityRule();
        inactiveRule.setListing(inactiveListing);
        inactiveRule.setDayOfWeek(futureDate.getDayOfWeek());
        inactiveRule.setStartTime(LocalTime.of(9, 0));
        inactiveRule.setEndTime(LocalTime.of(18, 0));
        availabilityRuleRepository.save(inactiveRule);

        activeListing = new Listing();
        activeListing.setOwner(owner);
        activeListing.setTitle("Active Bay");
        activeListing.setDescription("Active test bay");
        activeListing.setAddress("Sector 16");
        activeListing.setCity("Greater Noida");
        activeListing.setLatitude(28.474400);
        activeListing.setLongitude(77.504000);
        activeListing.setVehicleType(VehicleType.CAR);
        activeListing.setPricePerHour(new BigDecimal("55.00"));
        activeListing.setActive(true);
        activeListing = listingRepository.save(activeListing);

        AvailabilityRule activeRule = new AvailabilityRule();
        activeRule.setListing(activeListing);
        activeRule.setDayOfWeek(futureDate.getDayOfWeek());
        activeRule.setStartTime(LocalTime.of(9, 0));
        activeRule.setEndTime(LocalTime.of(18, 0));
        availabilityRuleRepository.save(activeRule);

        ownerToken = "Bearer " + jwtService.generateToken(owner);
        otherOwnerToken = "Bearer " + jwtService.generateToken(otherOwner);
        driverToken = "Bearer " + jwtService.generateToken(driver);
    }

    @AfterEach
    void tearDown() {
        for (Listing l : new Listing[]{inactiveListing, activeListing}) {
            if (l != null && l.getId() != null) {
                jdbcTemplate.update("DELETE FROM bookings WHERE listing_id = ?", l.getId());
                jdbcTemplate.update("DELETE FROM availability_rules WHERE listing_id = ?", l.getId());
                jdbcTemplate.update("DELETE FROM listings WHERE id = ?", l.getId());
            }
        }
        for (User u : new User[]{driver, otherOwner, owner}) {
            if (u != null && u.getId() != null) {
                jdbcTemplate.update("DELETE FROM users WHERE id = ?", u.getId());
            }
        }
    }

    @Test
    void ownerGets200ForInactiveListingAvailability() throws Exception {
        mockMvc.perform(get("/api/listings/" + inactiveListing.getId() + "/availability")
                        .header("Authorization", ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].dayOfWeek").value(futureDate.getDayOfWeek().name()));
    }

    @Test
    void anonymousDriverAndOtherOwnerGet404ForInactiveListingAvailability() throws Exception {
        mockMvc.perform(get("/api/listings/" + inactiveListing.getId() + "/availability"))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/listings/" + inactiveListing.getId() + "/availability")
                        .header("Authorization", driverToken))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/listings/" + inactiveListing.getId() + "/availability")
                        .header("Authorization", otherOwnerToken))
                .andExpect(status().isNotFound());
    }

    @Test
    void activeListingAvailabilityStillPublic() throws Exception {
        mockMvc.perform(get("/api/listings/" + activeListing.getId() + "/availability"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        mockMvc.perform(get("/api/listings/" + activeListing.getId() + "/availability")
                        .header("Authorization", driverToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void inactiveListingStillCannotBeViewedSearchedOrBooked() throws Exception {
        mockMvc.perform(get("/api/listings/" + inactiveListing.getId())
                        .header("Authorization", driverToken))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/search")
                        .param("lat", "28.4744")
                        .param("lng", "77.5040")
                        .param("date", futureDate.toString())
                        .param("startTime", "10:00")
                        .param("endTime", "12:00")
                        .param("radiusKm", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].id", hasItem(activeListing.getId().intValue())))
                .andExpect(jsonPath("$[*].id", not(hasItem(inactiveListing.getId().intValue()))));

        String bookingJson = """
                {
                  "listingId": %d,
                  "date": "%s",
                  "startTime": "10:00",
                  "endTime": "12:00"
                }
                """.formatted(inactiveListing.getId(), futureDate);

        mockMvc.perform(post("/api/bookings")
                        .header("Authorization", driverToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bookingJson))
                .andExpect(status().isNotFound());
    }

    @Test
    void ownerCanAddAndDeleteAvailabilityOnInactiveListing() throws Exception {
        String newDay = futureDate.plusDays(1).getDayOfWeek().name();
        String ruleJson = """
                {
                  "dayOfWeek": "%s",
                  "startTime": "10:00",
                  "endTime": "14:00"
                }
                """.formatted(newDay);

        String responseBody = mockMvc.perform(post("/api/listings/" + inactiveListing.getId() + "/availability")
                        .header("Authorization", ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(ruleJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.dayOfWeek").value(newDay))
                .andReturn()
                .getResponse()
                .getContentAsString();

        Number createdId = com.jayway.jsonpath.JsonPath.read(responseBody, "$.id");

        mockMvc.perform(get("/api/listings/" + inactiveListing.getId() + "/availability")
                        .header("Authorization", ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));

        mockMvc.perform(delete("/api/listings/" + inactiveListing.getId() + "/availability/" + createdId.longValue())
                        .header("Authorization", ownerToken))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/listings/" + inactiveListing.getId() + "/availability")
                        .header("Authorization", ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }
}
