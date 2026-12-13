package com.tf.event_catalog_service.event;

import com.tf.event_catalog_service.common.ApiException;
import com.tf.event_catalog_service.common.Caller;
import com.tf.event_catalog_service.venue.Venue;
import com.tf.event_catalog_service.venue.VenueRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
@Transactional
public class EventService {

    private final EventRepository events;
    private final VenueRepository venues;

    public EventService(EventRepository events, VenueRepository venues) {
        this.events = events;
        this.venues = venues;
    }

    // --- Public reads: published events only ---

    @Transactional(readOnly = true)
    public Page<EventResponse> listPublished(int page, int size) {
        return events.findByStatusAndEndsAtAfter(EventStatus.PUBLISHED, Instant.now(), byStartTime(page, size))
                .map(EventResponse::from);
    }

    /** A draft answers 404, not 403, so nobody learns that it exists. */
    @Transactional(readOnly = true)
    public EventResponse getPublished(UUID id) {
        return events.findByIdAndStatus(id, EventStatus.PUBLISHED)
                .map(EventResponse::from)
                .orElseThrow(() -> notFound(id));
    }

    // --- Organizer operations: your own events, or any event for an admin ---

    @Transactional(readOnly = true)
    public Page<ManagedEventResponse> listOwn(Caller caller, int page, int size) {
        return events.findByOrganizerId(caller.id(), byStartTime(page, size)).map(ManagedEventResponse::from);
    }

    @Transactional(readOnly = true)
    public ManagedEventResponse getOwn(Caller caller, UUID id) {
        return ManagedEventResponse.from(loadOwn(caller, id));
    }

    public ManagedEventResponse create(Caller caller, EventRequest request) {
        Event event = new Event(caller.id(), loadVenue(request.venueId()), request);
        return ManagedEventResponse.from(events.saveAndFlush(event));
    }

    public ManagedEventResponse update(Caller caller, UUID id, EventRequest request) {
        if (request.version() == null) {
            throw ApiException.badRequest("version is required when updating an event.");
        }
        Event event = loadOwn(caller, id);
        // Catches a change made since the client read the event. @Version catches one made during this request.
        if (!request.version().equals(event.getVersion())) {
            throw ApiException.conflict("The event was changed by someone else. Reload it and try again.");
        }
        event.update(loadVenue(request.venueId()), request);
        return flushed(event);
    }

    public ManagedEventResponse publish(Caller caller, UUID id) {
        Event event = loadOwn(caller, id);
        event.publish(Instant.now());
        return flushed(event);
    }

    public ManagedEventResponse cancel(Caller caller, UUID id) {
        Event event = loadOwn(caller, id);
        event.cancel();
        return flushed(event);
    }

    public void delete(Caller caller, UUID id) {
        Event event = loadOwn(caller, id);
        event.requireStatus(EventStatus.DRAFT, "deleted");
        events.delete(event);
    }

    /** Someone else's event answers 404 as well. */
    private Event loadOwn(Caller caller, UUID id) {
        return events.findWithVenueById(id)
                .filter(event -> caller.admin() || event.getOrganizerId().equals(caller.id()))
                .orElseThrow(() -> notFound(id));
    }

    private Venue loadVenue(UUID id) {
        return venues.findById(id).orElseThrow(() -> ApiException.badRequest("No venue with id " + id));
    }

    /** Writes the change now, so the response carries the new version number. */
    private ManagedEventResponse flushed(Event event) {
        events.flush();
        return ManagedEventResponse.from(event);
    }

    private static ApiException notFound(UUID id) {
        return ApiException.notFound("No event with id " + id);
    }

    private static Pageable byStartTime(int page, int size) {
        // id breaks ties, so events with the same start time keep a stable order across pages
        return PageRequest.of(page, size, Sort.by("startsAt", "id"));
    }
}
