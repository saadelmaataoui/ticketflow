package com.ticketflow.booking.application;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record TicketTierSummary(String name, int availableSeats) {
}
