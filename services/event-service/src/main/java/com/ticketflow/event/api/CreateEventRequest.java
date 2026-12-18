package com.ticketflow.event.api;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.time.Instant;
import java.util.List;

public record CreateEventRequest(
        @NotBlank(message = "Title is required") @Size(max = 160) String title,
        @Size(max = 2000) String description,
        @NotBlank(message = "Category is required") @Size(max = 80) String category,
        @NotBlank(message = "Event start time is required") @Future Instant startsAt,
        @NotNull(message = "Venue is required") @Valid VenueRequest venue,
        @NotNull(message = "Ticket tiers are required") @NotEmpty @Valid List<TicketTierRequest> ticketTiers
) {
}