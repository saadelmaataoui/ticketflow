package com.ticketflow.booking.mapper;

import com.ticketflow.booking.api.BookingResponse;
import com.ticketflow.booking.api.CreateBookingRequest;
import com.ticketflow.booking.domain.Booking;
import com.ticketflow.booking.domain.BookingStatus;
import org.springframework.stereotype.Component;

import java.util.Objects;

@Component
public class BookingMapper {
    public Booking toEntity(CreateBookingRequest request, String idempotencyKey) {
        Objects.requireNonNull(request, "CreateBookingRequest must not be null");
        Objects.requireNonNull(idempotencyKey, "Idempotency key must not be null");
        return new Booking(
                request.eventId(),
                request.userId(),
                idempotencyKey,
                request.seatNumber(),
                BookingStatus.PENDING,
                request.tierName(),
                null,
                null
        );
    }

    public BookingResponse toResponse(Booking booking) {
        Objects.requireNonNull(booking, "Booking must not be null");
        return new BookingResponse(
                booking.getId(),
                booking.getUserId(),
                booking.getEventId(),
                booking.getTierName(),
                booking.getSeatNumber(),
                booking.getStatus(),
                booking.getCreatedAt(),
                booking.getExpiresAt()
        );
    }
}
