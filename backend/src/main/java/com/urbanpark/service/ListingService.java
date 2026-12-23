package com.urbanpark.service;

import com.urbanpark.dto.AvailabilityRuleRequest;
import com.urbanpark.dto.AvailabilityRuleResponse;
import com.urbanpark.dto.ListingRequest;
import com.urbanpark.dto.ListingResponse;
import com.urbanpark.entity.AvailabilityRule;
import com.urbanpark.entity.Listing;
import com.urbanpark.entity.User;
import com.urbanpark.exception.BadRequestException;
import com.urbanpark.exception.ConflictException;
import com.urbanpark.exception.ForbiddenException;
import com.urbanpark.exception.NotFoundException;
import com.urbanpark.repository.AvailabilityRuleRepository;
import com.urbanpark.repository.ListingRepository;
import com.urbanpark.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ListingService {

    private final ListingRepository listingRepository;
    private final AvailabilityRuleRepository availabilityRuleRepository;
    private final UserRepository userRepository;

    @Transactional
    public ListingResponse create(String ownerEmail, ListingRequest request) {
        User owner = userRepository.findByEmail(ownerEmail)
                .orElseThrow(() -> new NotFoundException("Owner not found"));

        Listing listing = new Listing();
        listing.setOwner(owner);
        applyRequest(listing, request);
        listing.setActive(true);

        Listing saved = listingRepository.save(listing);
        return toListingResponse(saved);
    }

    @Transactional(readOnly = true)
    public ListingResponse getById(Long id) {
        Listing listing = listingRepository.findById(id)
                .filter(l -> Boolean.TRUE.equals(l.getActive()))
                .orElseThrow(() -> new NotFoundException("Listing not found"));
        return toListingResponse(listing);
    }

    @Transactional(readOnly = true)
    public List<ListingResponse> getMine(String ownerEmail) {
        User owner = userRepository.findByEmail(ownerEmail)
                .orElseThrow(() -> new NotFoundException("Owner not found"));
        return listingRepository.findByOwnerId(owner.getId()).stream()
                .map(this::toListingResponse)
                .toList();
    }

    @Transactional
    public ListingResponse update(Long id, String ownerEmail, ListingRequest request) {
        Listing listing = findOwnedListing(id, ownerEmail);
        applyRequest(listing, request);
        Listing saved = listingRepository.save(listing);
        return toListingResponse(saved);
    }

    @Transactional
    public void deactivate(Long id, String ownerEmail) {
        Listing listing = findOwnedListing(id, ownerEmail);
        listing.setActive(false);
        listingRepository.save(listing);
    }

    @Transactional
    public AvailabilityRuleResponse addRule(Long listingId, String ownerEmail, AvailabilityRuleRequest request) {
        Listing listing = findOwnedListing(listingId, ownerEmail);

        if (!request.endTime().isAfter(request.startTime())) {
            throw new BadRequestException("End time must be after start time");
        }

        List<AvailabilityRule> existingRules = availabilityRuleRepository
                .findByListingIdAndDayOfWeek(listingId, request.dayOfWeek());

        boolean overlaps = existingRules.stream().anyMatch(existing ->
                existing.getStartTime().isBefore(request.endTime())
                        && existing.getEndTime().isAfter(request.startTime()));

        if (overlaps) {
            throw new ConflictException("Availability rule overlaps with an existing rule");
        }

        AvailabilityRule rule = new AvailabilityRule();
        rule.setListing(listing);
        rule.setDayOfWeek(request.dayOfWeek());
        rule.setStartTime(request.startTime());
        rule.setEndTime(request.endTime());

        AvailabilityRule saved = availabilityRuleRepository.save(rule);
        return toRuleResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<AvailabilityRuleResponse> getRules(Long listingId, String requesterEmail) {
        Listing listing = listingRepository.findById(listingId)
                .orElseThrow(() -> new NotFoundException("Listing not found"));

        boolean isActive = Boolean.TRUE.equals(listing.getActive());
        boolean isOwner = requesterEmail != null
                && listing.getOwner().getEmail().equalsIgnoreCase(requesterEmail);
        if (!isActive && !isOwner) {
            throw new NotFoundException("Listing not found");
        }

        return availabilityRuleRepository.findByListingId(listing.getId()).stream()
                .map(this::toRuleResponse)
                .toList();
    }

    @Transactional
    public void deleteRule(Long listingId, Long ruleId, String ownerEmail) {
        findOwnedListing(listingId, ownerEmail);

        AvailabilityRule rule = availabilityRuleRepository.findById(ruleId)
                .filter(r -> r.getListing().getId().equals(listingId))
                .orElseThrow(() -> new NotFoundException("Availability rule not found"));

        availabilityRuleRepository.delete(rule);
    }

    private Listing findOwnedListing(Long listingId, String ownerEmail) {
        Listing listing = listingRepository.findById(listingId)
                .orElseThrow(() -> new NotFoundException("Listing not found"));
        if (!listing.getOwner().getEmail().equalsIgnoreCase(ownerEmail)) {
            throw new ForbiddenException("You do not own this listing");
        }
        return listing;
    }

    private void applyRequest(Listing listing, ListingRequest request) {
        listing.setTitle(request.title().trim());
        listing.setDescription(request.description() != null ? request.description().trim() : null);
        listing.setAddress(request.address().trim());
        listing.setCity(request.city().trim());
        listing.setLatitude(request.latitude());
        listing.setLongitude(request.longitude());
        listing.setVehicleType(request.vehicleType());
        listing.setPricePerHour(request.pricePerHour());
        listing.setPhotoUrl(request.photoUrl() != null ? request.photoUrl().trim() : null);
        listing.setParkingDetails(
                request.parkingDetails() != null && !request.parkingDetails().trim().isEmpty()
                        ? request.parkingDetails().trim()
                        : null);
    }

    private ListingResponse toListingResponse(Listing listing) {
        return new ListingResponse(
                listing.getId(),
                listing.getOwner().getId(),
                listing.getOwner().getName(),
                listing.getTitle(),
                listing.getDescription(),
                listing.getAddress(),
                listing.getCity(),
                listing.getLatitude(),
                listing.getLongitude(),
                listing.getVehicleType(),
                listing.getPricePerHour(),
                listing.getPhotoUrl(),
                listing.getParkingDetails(),
                listing.getActive()
        );
    }

    private AvailabilityRuleResponse toRuleResponse(AvailabilityRule rule) {
        return new AvailabilityRuleResponse(
                rule.getId(),
                rule.getListing().getId(),
                rule.getDayOfWeek(),
                rule.getStartTime(),
                rule.getEndTime()
        );
    }
}
