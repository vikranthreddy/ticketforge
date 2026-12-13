package com.tf.event_catalog_service.event;

/** What the organizer sees: the public data plus the fields needed to manage the event. */
public record ManagedEventResponse(EventResponse event, EventStatus status, String organizerId, Long version) {

    static ManagedEventResponse from(Event e) {
        return new ManagedEventResponse(EventResponse.from(e), e.getStatus(), e.getOrganizerId(), e.getVersion());
    }
}
