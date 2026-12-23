package com.urbanpark.controller;

import com.urbanpark.dto.BookingRequest;
import com.urbanpark.dto.BookingResponse;
import com.urbanpark.dto.CheckinRequest;
import com.urbanpark.service.BookingService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/bookings")
@RequiredArgsConstructor
public class BookingController {

    private final BookingService bookingService;

    @PostMapping
    public ResponseEntity<BookingResponse> create(
            Authentication authentication,
            @Valid @RequestBody BookingRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(bookingService.createBooking(authentication.getName(), request));
    }

    @GetMapping("/mine")
    public ResponseEntity<List<BookingResponse>> getMine(Authentication authentication) {
        return ResponseEntity.ok(bookingService.getMine(authentication.getName()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<BookingResponse> getById(
            @PathVariable Long id,
            Authentication authentication) {
        return ResponseEntity.ok(bookingService.getById(id, authentication.getName()));
    }

    @PatchMapping("/{id}/confirm")
    public ResponseEntity<BookingResponse> confirm(
            @PathVariable Long id,
            Authentication authentication) {
        return ResponseEntity.ok(bookingService.confirm(id, authentication.getName()));
    }

    @PatchMapping("/{id}/cancel")
    public ResponseEntity<BookingResponse> cancel(
            @PathVariable Long id,
            Authentication authentication) {
        return ResponseEntity.ok(bookingService.cancel(id, authentication.getName()));
    }

    @PatchMapping("/{id}/complete")
    public ResponseEntity<BookingResponse> complete(
            @PathVariable Long id,
            Authentication authentication) {
        return ResponseEntity.ok(bookingService.complete(id, authentication.getName()));
    }

    @PatchMapping("/{id}/check-in")
    public ResponseEntity<BookingResponse> checkIn(
            @PathVariable Long id,
            Authentication authentication,
            @Valid @RequestBody CheckinRequest request) {
        return ResponseEntity.ok(bookingService.checkIn(id, authentication.getName(), request.code()));
    }

    @Operation(
            summary = "Simulate booking payment (demo)",
            description = "Simulated payment endpoint for demo purposes only. Marks a CONFIRMED booking as PAID without charging real money."
    )
    @PatchMapping("/{id}/pay")
    public ResponseEntity<BookingResponse> pay(
            @PathVariable Long id,
            Authentication authentication) {
        return ResponseEntity.ok(bookingService.pay(id, authentication.getName()));
    }
}
