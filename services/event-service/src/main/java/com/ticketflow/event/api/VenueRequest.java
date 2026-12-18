package com.ticketflow.event.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record VenueRequest(
        @NotBlank(message = "Name is required") @Size(max = 120) String name,
        @NotBlank(message = "City is required") @Size(max = 80) String city,
        @NotBlank(message = "Address is required") @Size(max = 200) String address,
        @NotNull(message = "Capacity is required") @Positive Integer capacity
) {
}