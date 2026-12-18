package com.ticketflow.booking.application;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record EventSummaryResponse(String id, String status, List<TicketTierSummary> ticketTiers) {
}
