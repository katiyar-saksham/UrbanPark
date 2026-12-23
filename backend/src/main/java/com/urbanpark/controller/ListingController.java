package com.urbanpark.controller;

import com.urbanpark.dto.AvailabilityRuleRequest;
import com.urbanpark.dto.AvailabilityRuleResponse;
import com.urbanpark.dto.ListingRequest;
import com.urbanpark.dto.ListingResponse;
import com.urbanpark.service.ListingService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/listings")
@RequiredArgsConstructor
public class ListingController {

    private final ListingService listingService;

    @PostMapping
    public ResponseEntity<ListingResponse> create(
            Authentication authentication,
            @Valid @RequestBody ListingRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(listingService.create(authentication.getName(), request));
    }

    @GetMapping("/mine")
    public ResponseEntity<List<ListingResponse>> getMine(Authentication authentication) {
        return ResponseEntity.ok(listingService.getMine(authentication.getName()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ListingResponse> getById(@PathVariable Long id) {
        return ResponseEntity.ok(listingService.getById(id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ListingResponse> update(
            @PathVariable Long id,
            Authentication authentication,
            @Valid @RequestBody ListingRequest request) {
        return ResponseEntity.ok(listingService.update(id, authentication.getName(), request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deactivate(
            @PathVariable Long id,
            Authentication authentication) {
        listingService.deactivate(id, authentication.getName());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/availability")
    public ResponseEntity<AvailabilityRuleResponse> addRule(
            @PathVariable Long id,
            Authentication authentication,
            @Valid @RequestBody AvailabilityRuleRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(listingService.addRule(id, authentication.getName(), request));
    }

    @GetMapping("/{id}/availability")
    public ResponseEntity<List<AvailabilityRuleResponse>> getRules(
            @PathVariable Long id,
            Authentication authentication) {
        String requesterEmail = (authentication != null
                && !(authentication instanceof AnonymousAuthenticationToken)
                && authentication.isAuthenticated())
                ? authentication.getName()
                : null;
        return ResponseEntity.ok(listingService.getRules(id, requesterEmail));
    }

    @DeleteMapping("/{id}/availability/{ruleId}")
    public ResponseEntity<Void> deleteRule(
            @PathVariable Long id,
            @PathVariable Long ruleId,
            Authentication authentication) {
        listingService.deleteRule(id, ruleId, authentication.getName());
        return ResponseEntity.noContent().build();
    }
}
