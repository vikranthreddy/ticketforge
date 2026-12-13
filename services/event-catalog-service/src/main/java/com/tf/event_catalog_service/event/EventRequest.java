package com.tf.event_catalog_service.event;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.UUID;

/** Body for create and update. An update must send the version it read, so it can't overwrite a newer change. */
public record EventRequest(
        @NotNull UUID venueId,
        @NotBlank @Size(max = 200) String title,
        @Size(max = 5000) String description,
        @NotNull @Future Instant startsAt,
        @NotNull Instant endsAt,
        Instant saleStartsAt,
        Long version) {
}
