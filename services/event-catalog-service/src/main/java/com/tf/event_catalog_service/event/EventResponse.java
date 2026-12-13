package com.tf.event_catalog_service.event;

import com.tf.event_catalog_service.venue.VenueResponse;
import java.time.Instant;
import java.util.UUID;

public record EventResponse(UUID id, String title, String description, Instant startsAt, Instant endsAt,
                            Instant saleStartsAt, VenueResponse venue) {   // no organizerId: it's internal

    static EventResponse from(Event e) {
        return new EventResponse(e.getId(), e.getTitle(), e.getDescription(), e.getStartsAt(), e.getEndsAt(),
                e.getSaleStartsAt(), VenueResponse.from(e.getVenue()));
    }
}