package com.tf.event_catalog_service.venue;

import com.tf.event_catalog_service.common.ApiException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@Transactional
public class VenueService {

    private final VenueRepository venues;

    public VenueService(VenueRepository venues) {
        this.venues = venues;
    }

    @Transactional(readOnly = true)
    public Page<VenueResponse> list(int page, int size) {
        return venues.findAll(PageRequest.of(page, size, Sort.by("name", "id"))).map(VenueResponse::from);
    }

    @Transactional(readOnly = true)
    public VenueResponse get(UUID id) {
        return VenueResponse.from(load(id));
    }

    public VenueResponse create(VenueRequest request) {
        return VenueResponse.from(venues.save(new Venue(request)));
    }

    public VenueResponse update(UUID id, VenueRequest request) {
        Venue venue = load(id);
        venue.update(request);
        return VenueResponse.from(venue);
    }

    /** If events still use the venue, the foreign key rejects the delete and the API answers 409. */
    public void delete(UUID id) {
        venues.delete(load(id));
    }

    private Venue load(UUID id) {
        return venues.findById(id).orElseThrow(() -> ApiException.notFound("No venue with id " + id));
    }
}
