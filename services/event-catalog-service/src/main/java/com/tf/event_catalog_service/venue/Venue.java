package com.tf.event_catalog_service.venue;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "venues")
public class Venue {

    @Id
    private UUID id;
    private String name;
    private String address;
    private String city;
    private int capacity;

    @CreationTimestamp
    @Column(updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    private Instant updatedAt;

    protected Venue() { }   // JPA needs a no-arg constructor

    Venue(VenueRequest request) {
        this.id = UUID.randomUUID();
        update(request);
    }

    void update(VenueRequest request) {
        this.name = request.name();
        this.address = request.address();
        this.city = request.city();
        this.capacity = request.capacity();
    }

    public UUID getId() { return id; }
    public String getName() { return name; }
    public String getAddress() { return address; }
    public String getCity() { return city; }
    public int getCapacity() { return capacity; }
}
