package com.ticketflow.booking.api;

import com.ticketflow.booking.domain.BookingStatus;

import java.time.Instant;

public record BookingResponse(String id, String userId, String eventId, String tierName, String seatNumber,
                              BookingStatus status, Instant createdAt, Instant expiresAt) {
}
