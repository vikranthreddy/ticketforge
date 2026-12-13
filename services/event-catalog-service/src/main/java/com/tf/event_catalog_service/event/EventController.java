package com.tf.event_catalog_service.event;

import com.tf.event_catalog_service.common.Caller;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.data.web.PagedModel;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.UUID;

/** Reads of published events are public. Everything else needs ORGANIZER or ADMIN (see SecurityConfig). */
@RestController
@RequestMapping("/api/events")
public class EventController {

    private final EventService service;

    public EventController(EventService service) {
        this.service = service;
    }

    @GetMapping
    public PagedModel<EventResponse> list(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return new PagedModel<>(service.listPublished(page, size));   // stable JSON shape for pages
    }

    @GetMapping("/{id}")
    public EventResponse get(@PathVariable UUID id) {
        return service.getPublished(id);
    }

    @GetMapping("/mine")
    public PagedModel<ManagedEventResponse> listOwn(
            Authentication authentication,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return new PagedModel<>(service.listOwn(Caller.from(authentication), page, size));
    }

    @GetMapping("/mine/{id}")
    public ManagedEventResponse getOwn(Authentication authentication, @PathVariable UUID id) {
        return service.getOwn(Caller.from(authentication), id);
    }

    @PostMapping
    public ResponseEntity<ManagedEventResponse> create(
            Authentication authentication, @Valid @RequestBody EventRequest request) {
        ManagedEventResponse created = service.create(Caller.from(authentication), request);
        return ResponseEntity.created(URI.create("/api/events/mine/" + created.event().id())).body(created);
    }

    @PutMapping("/{id}")
    public ManagedEventResponse update(
            Authentication authentication, @PathVariable UUID id, @Valid @RequestBody EventRequest request) {
        return service.update(Caller.from(authentication), id, request);
    }

    @PostMapping("/{id}/publish")
    public ManagedEventResponse publish(Authentication authentication, @PathVariable UUID id) {
        return service.publish(Caller.from(authentication), id);
    }

    @PostMapping("/{id}/cancel")
    public ManagedEventResponse cancel(Authentication authentication, @PathVariable UUID id) {
        return service.cancel(Caller.from(authentication), id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(Authentication authentication, @PathVariable UUID id) {
        service.delete(Caller.from(authentication), id);
    }
}
