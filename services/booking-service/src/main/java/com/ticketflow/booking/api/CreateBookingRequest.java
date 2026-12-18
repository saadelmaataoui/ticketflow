package com.ticketflow.booking.api;

import jakarta.validation.constraints.NotBlank;

public record CreateBookingRequest(@NotBlank(message = "User ID is required") String userId,
                                   @NotBlank(message = "Event ID is required") String eventId,
                                   @NotBlank(message = "Tier name is required") String tierName,
                                   @NotBlank(message = "Seat number is required") String seatNumber) {
}
