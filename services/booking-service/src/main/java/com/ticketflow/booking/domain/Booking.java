package com.ticketflow.booking.domain;

import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Document(collection = "bookings")
@CompoundIndexes({
        @CompoundIndex(
                name = "idx_booking_event_seat_status",
                def = "{'eventId': 1, 'seatNumber': 1, 'status': 1}"
        )
})
public class Booking {

    @Id
    private String id;

    @Indexed
    private String eventId;

    @Indexed
    private String userId;

    @Indexed(unique = true)
    private String idempotencyKey;

    private String seatNumber;
    private BookingStatus status;
    private String tierName;

    @CreatedDate
    private Instant createdAt;

    private Instant expiresAt;

    public Booking() {
    }

    public Booking(
            String eventId,
            String userId,
            String idempotencyKey,
            String seatNumber,
            BookingStatus status,
            String tierName,
            Instant createdAt,
            Instant expiresAt
    ) {
        this.eventId = eventId;
        this.userId = userId;
        this.idempotencyKey = idempotencyKey;
        this.seatNumber = seatNumber;
        this.status = status;
        this.tierName = tierName;
        this.createdAt = createdAt;
        this.expiresAt = expiresAt;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getIdempotencyKey() {
        return idempotencyKey;
    }

    public void setIdempotencyKey(String idempotencyKey) {
        this.idempotencyKey = idempotencyKey;
    }

    public String getEventId() {
        return eventId;
    }

    public void setEventId(String eventId) {
        this.eventId = eventId;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public BookingStatus getStatus() {
        return status;
    }

    public void setStatus(BookingStatus status) {
        this.status = status;
    }

    public String getSeatNumber() {
        return seatNumber;
    }

    public void setSeatNumber(String seatNumber) {
        this.seatNumber = seatNumber;
    }

    public String getTierName() {
        return tierName;
    }

    public void setTierName(String tierName) {
        this.tierName = tierName;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public void setExpiresAt(Instant expiresAt) {
        this.expiresAt = expiresAt;
    }

    public void confirmBooking() {
        if (this.status != BookingStatus.PENDING) {
            throw new IllegalStateException(
                    "Only PENDING bookings can be confirmed; current status: " + this.status
            );
        }
        this.status = BookingStatus.CONFIRMED;
    }

    public void cancelBooking() {
        if (this.status == BookingStatus.EXPIRED || this.status == BookingStatus.CANCELLED) {
            throw new IllegalStateException(
                    "Booking cannot be cancelled from status: " + this.status
            );
        }
        this.status = BookingStatus.CANCELLED;
    }

    public void expireBooking() {
        if (this.status != BookingStatus.PENDING) {
            throw new IllegalStateException(
                    "Only PENDING bookings can expire; current status: " + this.status
            );
        }
        this.status = BookingStatus.EXPIRED;
    }

    public void markAsPending() {
        if (this.status != null && this.status != BookingStatus.PENDING) {
            throw new IllegalStateException(
                    "Cannot mark booking as PENDING from status: " + this.status
            );
        }
        this.status = BookingStatus.PENDING;
    }
}