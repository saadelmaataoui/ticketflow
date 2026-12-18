package com.ticketflow.booking.repository;

import com.ticketflow.booking.domain.Booking;
import com.ticketflow.booking.domain.BookingStatus;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface BookingRepository extends MongoRepository<Booking, String> {

    Optional<Booking> findByIdempotencyKey(String idempotencyKey);

    List<Booking> findByUserId(String userId);

    Optional<Booking> findByEventIdAndSeatNumberAndStatus(String eventId, String seatNumber, BookingStatus status);

}
