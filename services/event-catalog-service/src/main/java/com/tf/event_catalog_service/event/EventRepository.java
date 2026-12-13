package com.tf.event_catalog_service.event;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

/** Every query loads the venue with a join, which avoids the N+1 problem. */
public interface EventRepository extends JpaRepository<Event, UUID> {

    @EntityGraph(attributePaths = "venue")
    Page<Event> findByStatusAndEndsAtAfter(EventStatus status, Instant time, Pageable pageable);

    @EntityGraph(attributePaths = "venue")
    Optional<Event> findByIdAndStatus(UUID id, EventStatus status);

    @EntityGraph(attributePaths = "venue")
    Page<Event> findByOrganizerId(String organizerId, Pageable pageable);

    @EntityGraph(attributePaths = "venue")
    Optional<Event> findWithVenueById(UUID id);
}
