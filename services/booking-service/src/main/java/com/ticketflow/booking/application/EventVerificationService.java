package com.ticketflow.booking.application;

import com.ticketflow.booking.common.exception.EventNotFoundException;
import com.ticketflow.booking.common.exception.EventServiceUnavailableException;
import com.ticketflow.booking.common.exception.InvalidBookingStateException;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Service;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.util.List;

@Service
public class EventVerificationService {
    private final RestClient eventServiceClient;

    public EventVerificationService(@Qualifier("eventServiceRestClient") RestClient eventServiceClient) {
        this.eventServiceClient = eventServiceClient;
    }

    public EventSummaryResponse verifyEvent(String eventId, String tierName) {
        EventSummaryResponse event = fetchEvent(eventId);
        if (!"PUBLISHED".equalsIgnoreCase(event.status())) {
            throw new InvalidBookingStateException(
                    "Event " + eventId + " is not open for booking (status: " + event.status() + ")"
            );
        }

        List<TicketTierSummary> tiers = event.ticketTiers() == null
                ? List.of()
                : event.ticketTiers();

        TicketTierSummary matchedTier = tiers.stream()
                .filter(tier -> tier.name().equalsIgnoreCase(tierName))
                .findFirst()
                .orElseThrow(() -> new InvalidBookingStateException(
                        "Tier '" + tierName + "' not found for event " + eventId
                ));

        if (matchedTier.availableSeats() <= 0) {
            throw new InvalidBookingStateException(
                    "Tier '" + tierName + "' has no available seats for event " + eventId
            );
        }
        return event;
    }

    private EventSummaryResponse fetchEvent(String eventId) {
        try {
            EventSummaryResponse response = eventServiceClient.get()
                    .uri("/api/events/{eventId}", eventId)
                    .retrieve()
                    .body(EventSummaryResponse.class);

            if (response == null) {
                throw new EventNotFoundException("Event with ID " + eventId + " does not exist.");
            }
            return response;
        } catch (RestClientResponseException ex) {
            HttpStatusCode status = ex.getStatusCode();
            if (status.value() == 404) {
                throw new EventNotFoundException("Event with ID " + eventId + " does not exist.");
            }
            throw new EventServiceUnavailableException(
                    "Event service returned HTTP " + status.value() + " for event " + eventId
            );
        } catch (ResourceAccessException ex) {
            throw new EventServiceUnavailableException(
                    "Event service is unreachable while verifying event " + eventId
            );
        }
    }


}

