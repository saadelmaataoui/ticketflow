package com.ticketflow.event.application;

import com.ticketflow.event.api.CreateEventRequest;
import com.ticketflow.event.api.EventResponse;
import com.ticketflow.event.api.TicketTierRequest;
import com.ticketflow.event.api.VenueRequest;
import com.ticketflow.event.common.exception.EventNotFoundException;
import com.ticketflow.event.common.exception.InvalidEventStateException;
import com.ticketflow.event.domain.Event;
import com.ticketflow.event.domain.EventStatus;
import com.ticketflow.event.mapper.EventMapper;
import com.ticketflow.event.repository.EventRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EventServiceTest {

    private final EventMapper eventMapper = new EventMapper();
    @Mock
    private EventRepository eventRepository;
    private EventService eventService;

    @BeforeEach
    void setUp() {
        eventService = new EventService(eventRepository, eventMapper);
    }

    @Test
    void createEvent_whenTotalSeatsExceedVenueCapacity_throwsIllegalArgumentException() {
        // Arrange
        CreateEventRequest request = new CreateEventRequest(
                "Test Event",
                "This is a test event",
                "Music",
                Instant.now().plusSeconds(3600),
                new VenueRequest("Test Venue", "Test City", "123 Test St", 10),
                List.of(
                        new TicketTierRequest("VIP", BigDecimal.valueOf(150), "MAD", 150),
                        new TicketTierRequest("General Admission", BigDecimal.valueOf(50), "MAD", 500)
                )
        );

        // Act & Assert
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> eventService.createEvent(request)
        );
        assertEquals("Total seats in ticket tiers exceed venue capacity", exception.getMessage());
        verify(eventRepository, never()).save(any());
    }

    @Test
    void createEvent_whenTotalSeatsWithinVenueCapacity_savesEvent() {
        // Arrange
        Instant startsAt = Instant.now().plusSeconds(3600);
        VenueRequest venueRequest = new VenueRequest("Test Venue", "Test City", "123 Test St", 1000);
        List<TicketTierRequest> tierRequests = List.of(
                new TicketTierRequest("VIP", BigDecimal.valueOf(150), "MAD", 150),
                new TicketTierRequest("General Admission", BigDecimal.valueOf(50), "MAD", 500)
        );
        CreateEventRequest request = new CreateEventRequest(
                "Test Event",
                "This is a test event",
                "Music",
                startsAt,
                venueRequest,
                tierRequests
        );

        when(eventRepository.save(any(Event.class))).thenAnswer(invocation -> {
            Event savedEvent = invocation.getArgument(0);
            savedEvent.setId("event-id");
            return savedEvent;
        });

        // Act
        EventResponse response = eventService.createEvent(request);

        // Assert
        assertNotNull(response);
        assertEquals("event-id", response.id());
        assertEquals("Test Event", response.title());
        assertEquals("This is a test event", response.description());
        assertEquals("Music", response.category());
        assertEquals(startsAt, response.startsAt());
        assertEquals(EventStatus.DRAFT, response.status());
        assertNotNull(response.venue());
        assertEquals("Test Venue", response.venue().name());
        assertEquals("Test City", response.venue().city());
        assertEquals("123 Test St", response.venue().address());
        assertEquals(1000, response.venue().capacity());
        assertEquals(2, response.ticketTiers().size());
        verify(eventRepository).save(any(Event.class));
    }

    @Test
    void publishEvent_whenEventIsDraft_changesStatusToPublished() {
        // Arrange
        String eventId = "event-id";
        Instant startsAt = Instant.now().plusSeconds(3600);
        VenueRequest venueRequest = new VenueRequest("Test Venue", "Test City", "123 Test St", 1000);
        List<TicketTierRequest> tierRequests = List.of(
                new TicketTierRequest("VIP", BigDecimal.valueOf(150), "MAD", 150),
                new TicketTierRequest("General Admission", BigDecimal.valueOf(50), "MAD", 500)
        );
        CreateEventRequest request = new CreateEventRequest(
                "Test Event",
                "This is a test event",
                "Music",
                startsAt,
                venueRequest,
                tierRequests
        );
        Event event = eventMapper.toEntity(request);
        event.setId(eventId);
        when(eventRepository.findById(eventId)).thenReturn(Optional.of(event));
        when(eventRepository.save(any(Event.class))).thenAnswer(invocation -> invocation.getArgument(0));

        // Act
        EventResponse response = eventService.publishEvent(eventId);

        // Assert
        assertNotNull(response);
        assertEquals(eventId, response.id());
        assertEquals(EventStatus.PUBLISHED, response.status());
        verify(eventRepository).save(any(Event.class));
    }

    @Test
    void publishEvent_whenEventIsAlreadyPublished_throwsInvalidEventStateException() {
        // Arrange
        String eventId = "event-id";
        Instant startsAt = Instant.now().plusSeconds(3600);
        VenueRequest venueRequest = new VenueRequest("Test Venue", "Test City", "123 Test St", 1000);
        List<TicketTierRequest> tierRequests = List.of(
                new TicketTierRequest("VIP", BigDecimal.valueOf(150), "MAD", 150),
                new TicketTierRequest("General Admission", BigDecimal.valueOf(50), "MAD", 500)
        );
        CreateEventRequest request = new CreateEventRequest(
                "Test Event",
                "This is a test event",
                "Music",
                startsAt,
                venueRequest,
                tierRequests
        );
        Event event = eventMapper.toEntity(request);
        event.setId(eventId);
        event.setStatus(EventStatus.PUBLISHED);
        when(eventRepository.findById(eventId)).thenReturn(Optional.of(event));

        // Act & Assert
        InvalidEventStateException exception = assertThrows(
                InvalidEventStateException.class,
                () -> eventService.publishEvent(eventId)
        );
        assertEquals("Event is already published", exception.getMessage());
        verify(eventRepository, never()).save(any(Event.class));
    }

    @Test
    void publishEvent_whenEventIsCancelled_throwsInvalidEventStateException() {
        // Arrange
        String eventId = "event-id";
        Instant startsAt = Instant.now().plusSeconds(3600);
        VenueRequest venueRequest = new VenueRequest("Test Venue", "Test City", "123 Test St", 1000);
        List<TicketTierRequest> tierRequests = List.of(
                new TicketTierRequest("VIP", BigDecimal.valueOf(150), "MAD", 150),
                new TicketTierRequest("General Admission", BigDecimal.valueOf(50), "MAD", 500)
        );
        CreateEventRequest request = new CreateEventRequest(
                "Test Event",
                "This is a test event",
                "Music",
                startsAt,
                venueRequest,
                tierRequests
        );
        Event event = eventMapper.toEntity(request);
        event.setId(eventId);
        event.setStatus(EventStatus.CANCELLED);
        when(eventRepository.findById(eventId)).thenReturn(Optional.of(event));

        // Act & Assert
        InvalidEventStateException exception = assertThrows(
                InvalidEventStateException.class,
                () -> eventService.publishEvent(eventId)
        );
        assertEquals("Cannot publish a cancelled event", exception.getMessage());
        verify(eventRepository, never()).save(any(Event.class));
    }

    @Test
    void publishEvent_whenEventStartsInThePast_throwsInvalidEventStateException() {
        // Arrange
        String eventId = "event-id";
        Instant startsAt = Instant.now().minusSeconds(3600); // Event starts in the past
        VenueRequest venueRequest = new VenueRequest("Test Venue", "Test City", "123 Test St", 1000);
        List<TicketTierRequest> tierRequests = List.of(
                new TicketTierRequest("VIP", BigDecimal.valueOf(150), "MAD", 150),
                new TicketTierRequest("General Admission", BigDecimal.valueOf(50), "MAD", 500)
        );
        CreateEventRequest request = new CreateEventRequest(
                "Test Event",
                "This is a test event",
                "Music",
                startsAt,
                venueRequest,
                tierRequests
        );
        Event event = eventMapper.toEntity(request);
        event.setId(eventId);
        when(eventRepository.findById(eventId)).thenReturn(Optional.of(event));

        // Act & Assert
        InvalidEventStateException exception = assertThrows(
                InvalidEventStateException.class,
                () -> eventService.publishEvent(eventId)
        );
        assertEquals("Cannot publish an event that has already started", exception.getMessage());
        verify(eventRepository, never()).save(any(Event.class));
    }

    @Test
    void cancelEvent_whenEventIsDraft_changesStatusToCancelled() {
        // Arrange
        String eventId = "event-id";
        Instant startsAt = Instant.now().plusSeconds(3600);
        VenueRequest venueRequest = new VenueRequest("Test Venue", "Test City", "123 Test St", 1000);
        List<TicketTierRequest> tierRequests = List.of(
                new TicketTierRequest("VIP", BigDecimal.valueOf(150), "MAD", 150),
                new TicketTierRequest("General Admission", BigDecimal.valueOf(50), "MAD", 500)
        );
        CreateEventRequest request = new CreateEventRequest(
                "Test Event",
                "This is a test event",
                "Music",
                startsAt,
                venueRequest,
                tierRequests
        );
        Event event = eventMapper.toEntity(request);
        event.setId(eventId);
        when(eventRepository.findById(eventId)).thenReturn(Optional.of(event));
        when(eventRepository.save(any(Event.class))).thenAnswer(invocation -> invocation.getArgument(0));

        // Act
        EventResponse response = eventService.cancelEvent(eventId);

        // Assert
        assertNotNull(response);
        assertEquals(eventId, response.id());
        assertEquals(EventStatus.CANCELLED, response.status());
        verify(eventRepository).save(any(Event.class));
    }

    @Test
    void cancelEvent_whenEventIsAlreadyCancelled_throwsInvalidEventStateException() {
        // Arrange
        String eventId = "event-id";
        Instant startsAt = Instant.now().plusSeconds(3600);
        VenueRequest venueRequest = new VenueRequest("Test Venue", "Test City", "123 Test St", 1000);
        List<TicketTierRequest> tierRequests = List.of(
                new TicketTierRequest("VIP", BigDecimal.valueOf(150), "MAD", 150),
                new TicketTierRequest("General Admission", BigDecimal.valueOf(50), "MAD", 500)
        );
        CreateEventRequest request = new CreateEventRequest(
                "Test Event",
                "This is a test event",
                "Music",
                startsAt,
                venueRequest,
                tierRequests
        );
        Event event = eventMapper.toEntity(request);
        event.setId(eventId);
        event.setStatus(EventStatus.CANCELLED);
        when(eventRepository.findById(eventId)).thenReturn(Optional.of(event));

        // Act & Assert
        InvalidEventStateException exception = assertThrows(
                InvalidEventStateException.class,
                () -> eventService.cancelEvent(eventId)
        );
        assertEquals("Event is already cancelled", exception.getMessage());
        verify(eventRepository, never()).save(any(Event.class));
    }

    @Test
    void cancelEvent_whenEventIsPublished_changesStatusToCancelled() {
        // Arrange
        String eventId = "event-id";
        Instant startsAt = Instant.now().plusSeconds(3600);
        VenueRequest venueRequest = new VenueRequest("Test Venue", "Test City", "123 Test St", 1000);
        List<TicketTierRequest> tierRequests = List.of(
                new TicketTierRequest("VIP", BigDecimal.valueOf(150), "MAD", 150),
                new TicketTierRequest("General Admission", BigDecimal.valueOf(50), "MAD", 500)
        );
        CreateEventRequest request = new CreateEventRequest(
                "Test Event",
                "This is a test event",
                "Music",
                startsAt,
                venueRequest,
                tierRequests
        );
        Event event = eventMapper.toEntity(request);
        event.setId(eventId);
        event.setStatus(EventStatus.PUBLISHED);
        when(eventRepository.findById(eventId)).thenReturn(Optional.of(event));
        when(eventRepository.save(any(Event.class))).thenAnswer(invocation -> invocation.getArgument(0));

        // Act
        EventResponse response = eventService.cancelEvent(eventId);

        // Assert
        assertNotNull(response);
        assertEquals(eventId, response.id());
        assertEquals(EventStatus.CANCELLED, response.status());
        verify(eventRepository).save(any(Event.class));
    }

    @Test
    void cancelEvent_whenEventStartsInThePast_throwsInvalidEventStateException() {
        // Arrange
        String eventId = "event-id";
        Instant startsAt = Instant.now().minusSeconds(3600); // Event starts in the past
        VenueRequest venueRequest = new VenueRequest("Test Venue", "Test City", "123 Test St", 1000);
        List<TicketTierRequest> tierRequests = List.of(
                new TicketTierRequest("VIP", BigDecimal.valueOf(150), "MAD", 150),
                new TicketTierRequest("General Admission", BigDecimal.valueOf(50), "MAD", 500)
        );
        CreateEventRequest request = new CreateEventRequest(
                "Test Event",
                "This is a test event",
                "Music",
                startsAt,
                venueRequest,
                tierRequests
        );
        Event event = eventMapper.toEntity(request);
        event.setId(eventId);
        when(eventRepository.findById(eventId)).thenReturn(Optional.of(event));

        // Act & Assert
        InvalidEventStateException exception = assertThrows(
                InvalidEventStateException.class,
                () -> eventService.cancelEvent(eventId)
        );
        assertEquals("Cannot cancel an event that has already started", exception.getMessage());
        verify(eventRepository, never()).save(any(Event.class));
    }

    @Test
    void publishEvent_whenEventHasNoTicketTiers_throwsInvalidEventStateException() {
        // Arrange
        String eventId = "event-id";
        Instant startsAt = Instant.now().plusSeconds(3600);
        VenueRequest venueRequest = new VenueRequest("Test Venue", "Test City", "123 Test St", 1000);
        CreateEventRequest request = new CreateEventRequest(
                "Test Event",
                "This is a test event",
                "Music",
                startsAt,
                venueRequest,
                List.of() // No ticket tiers
        );
        Event event = eventMapper.toEntity(request);
        event.setId(eventId);
        when(eventRepository.findById(eventId)).thenReturn(Optional.of(event));

        // Act & Assert
        InvalidEventStateException exception = assertThrows(
                InvalidEventStateException.class,
                () -> eventService.publishEvent(eventId)
        );
        assertEquals("Cannot publish an event without ticket tiers", exception.getMessage());
        verify(eventRepository, never()).save(any(Event.class));
    }

    @Test
    void publishEvent_whenEventNotFound_throwsEventNotFoundException() {
        // Arrange
        String eventId = "non-existent-event-id";
        when(eventRepository.findById(eventId)).thenReturn(Optional.empty());

        // Act & Assert
        EventNotFoundException exception = assertThrows(
                EventNotFoundException.class,
                () -> eventService.publishEvent(eventId)
        );
        assertEquals("Event not found with id: " + eventId, exception.getMessage());
        verify(eventRepository, never()).save(any(Event.class));
    }


}