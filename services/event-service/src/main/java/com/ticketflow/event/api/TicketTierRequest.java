package com.ticketflow.event.api;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public record TicketTierRequest(
        @NotBlank(message = "Name is required") @Size(max = 100) String name,
        @NotNull(message = "Price is required") @PositiveOrZero BigDecimal price,
        @NotBlank(message = "Currency is required") @Pattern(regexp = "^[A-Za-z]{3}$", message = "currency must be a 3-letter code") String currency,
        @NotNull(message = "Total seats is required") @Positive Integer totalSeats
) {
}