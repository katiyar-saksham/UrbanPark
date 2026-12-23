package com.urbanpark.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record CheckinRequest(
        @NotBlank(message = "Check-in code is required")
        @Pattern(regexp = "\\d{6}", message = "Check-in code must be 6 digits")
        String code
) {
}
