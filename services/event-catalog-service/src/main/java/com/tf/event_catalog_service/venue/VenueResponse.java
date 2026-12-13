package com.tf.event_catalog_service.venue;

import java.util.UUID;

public record VenueResponse(UUID id, String name, String address, String city, int capacity) {

    public static VenueResponse from(Venue v) {
        return new VenueResponse(v.getId(), v.getName(), v.getAddress(), v.getCity(), v.getCapacity());
    }
}