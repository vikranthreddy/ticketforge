package com.tf.event_catalog_service.event;

import com.tf.event_catalog_service.common.ApiException;
import com.tf.event_catalog_service.venue.Venue;
import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;
import java.util.UUID;

/**
 * Lifecycle: DRAFT -> PUBLISHED -> CANCELLED (a draft can also be cancelled directly).
 * There are no setters: an event changes only through methods that enforce these rules.
 */
@Entity
@Table(name = "events")
public class Event {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)   // the JPA default is EAGER
    @JoinColumn(name = "venue_id")
    private Venue venue;

    private String organizerId;      // Spring maps this to organizer_id
    private String title;
    private String description;
    private Instant startsAt;
    private Instant endsAt;
    private Instant saleStartsAt;

    @Enumerated(EnumType.STRING)     // the default stores 0, 1, 2, which breaks if you reorder the enum
    private EventStatus status;

    @Version                         // optimistic locking: a concurrent change fails instead of being overwritten
    private Long version;

    @CreationTimestamp
    @Column(updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    private Instant updatedAt;

    protected Event() { }

    Event(String organizerId, Venue venue, EventRequest request) {
        this.id = UUID.randomUUID();
        this.organizerId = organizerId;
        this.status = EventStatus.DRAFT;
        apply(venue, request);
    }

    /** Only drafts can be edited: once an event is published, buyers rely on its details. */
    void update(Venue venue, EventRequest request) {
        requireStatus(EventStatus.DRAFT, "edited");
        apply(venue, request);
    }

    void publish(Instant now) {
        requireStatus(EventStatus.DRAFT, "published");
        if (!startsAt.isAfter(now)) {
            throw ApiException.conflict("An event that has already started can't be published.");
        }
        status = EventStatus.PUBLISHED;
    }

    void cancel() {
        if (status == EventStatus.CANCELLED) {
            throw ApiException.conflict("The event is already cancelled.");
        }
        status = EventStatus.CANCELLED;
    }

    void requireStatus(EventStatus required, String action) {
        if (status != required) {
            throw ApiException.conflict("Only a %s event can be %s. This one is %s.".formatted(required, action, status));
        }
    }

    private void apply(Venue venue, EventRequest request) {
        if (!request.endsAt().isAfter(request.startsAt())) {
            throw ApiException.badRequest("endsAt must be after startsAt.");
        }
        if (request.saleStartsAt() != null && !request.saleStartsAt().isBefore(request.startsAt())) {
            throw ApiException.badRequest("saleStartsAt must be before startsAt.");
        }
        this.venue = venue;
        this.title = request.title();
        this.description = request.description();
        this.startsAt = request.startsAt();
        this.endsAt = request.endsAt();
        this.saleStartsAt = request.saleStartsAt();
    }

    public UUID getId() { return id; }
    public Venue getVenue() { return venue; }
    public String getOrganizerId() { return organizerId; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public Instant getStartsAt() { return startsAt; }
    public Instant getEndsAt() { return endsAt; }
    public Instant getSaleStartsAt() { return saleStartsAt; }
    public EventStatus getStatus() { return status; }
    public Long getVersion() { return version; }
}
