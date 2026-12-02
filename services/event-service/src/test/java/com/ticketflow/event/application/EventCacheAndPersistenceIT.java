package com.ticketflow.event.application;

import com.ticketflow.event.TestcontainersConfiguration;
import com.ticketflow.event.api.CreateEventRequest;
import com.ticketflow.event.api.EventResponse;
import com.ticketflow.event.api.TicketTierRequest;
import com.ticketflow.event.api.VenueRequest;
import com.ticketflow.event.domain.EventStatus;
import com.ticketflow.event.repository.EventRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.context.annotation.Import;
import org.springframework.data.redis.core.StringRedisTemplate;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
public class EventCacheAndPersistenceIT {

    private final EventService eventService;
    private final EventRepository eventRepository;
    private final StringRedisTemplate redisTemplate;
    private final CacheManager cacheManager;

    @Autowired
    public EventCacheAndPersistenceIT(
            EventService eventService,
            EventRepository eventRepository,
            StringRedisTemplate redisTemplate,
            CacheManager cacheManager
    ) {
        this.eventService = eventService;
        this.eventRepository = eventRepository;
        this.redisTemplate = redisTemplate;
        this.cacheManager = cacheManager;
    }

    @BeforeEach
    void cleanUp() {
        eventRepository.deleteAll();
        redisTemplate.getConnectionFactory().getConnection().serverCommands().flushDb();
    }

    @Test
    void getEventById_whenCached_returnsCachedResponse() {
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
        EventResponse createdEvent = eventService.createEvent(request);

        // Act
        EventResponse firstFetch = eventService.getEventById(createdEvent.id());
        Cache eventsCache = cacheManager.getCache("events");
        assertNotNull(eventsCache, "Expected 'events' cache to be configured");

        Cache.ValueWrapper wrapper = eventsCache.get(createdEvent.id());
        assertNotNull(wrapper, "Expected event to be cached in 'events' cache");

        EventResponse cachedEvent = (EventResponse) wrapper.get();

        // Assert
        assertNotNull(firstFetch);
        assertEquals(createdEvent.id(), firstFetch.id());
        assertEquals("Test Event", firstFetch.title());

        assertNotNull(cachedEvent);
        assertEquals(createdEvent.id(), cachedEvent.id());
        assertEquals("Test Event", cachedEvent.title());
    }

    @Test
    void publishEvent_evictsCachedEvent() {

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
        EventResponse createdEvent = eventService.createEvent(request);

        // Act
        EventResponse firstFetch = eventService.getEventById(createdEvent.id());
        eventService.publishEvent(createdEvent.id());
        Cache eventsCache = cacheManager.getCache("events");
        assertNotNull(eventsCache, "Expected 'events' cache to be configured");

        Cache.ValueWrapper wrapper = eventsCache.get(createdEvent.id());
        EventResponse afterPublishFetch = eventService.getEventById(createdEvent.id());
        // Assert
        assertNotNull(firstFetch);
        assertEquals(createdEvent.id(), firstFetch.id());
        assertEquals("Test Event", firstFetch.title());
        assertEquals(EventStatus.PUBLISHED, afterPublishFetch.status());
        assertNull(wrapper);
    }

    @Test
    void cancelEvent_evictsCachedEvent() {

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
        EventResponse createdEvent = eventService.createEvent(request);

        // Act
        EventResponse firstFetch = eventService.getEventById(createdEvent.id());
        eventService.cancelEvent(createdEvent.id());
        Cache eventsCache = cacheManager.getCache("events");
        assertNotNull(eventsCache, "Expected 'events' cache to be configured");

        Cache.ValueWrapper wrapper = eventsCache.get(createdEvent.id());
        EventResponse afterCancelFetch = eventService.getEventById(createdEvent.id());
        // Assert
        assertNotNull(firstFetch);
        assertEquals(createdEvent.id(), firstFetch.id());
        assertEquals("Test Event", firstFetch.title());
        assertEquals(EventStatus.CANCELLED, afterCancelFetch.status());
        assertNull(wrapper);
    }
}