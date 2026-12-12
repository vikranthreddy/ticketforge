CREATE TABLE venues (
    id          UUID         PRIMARY KEY,
    name        VARCHAR(200) NOT NULL,
    address     VARCHAR(300) NOT NULL,
    city        VARCHAR(100) NOT NULL,
    capacity    INTEGER      NOT NULL CHECK (capacity > 0),
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at  TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE events (
    id              UUID         PRIMARY KEY,
    venue_id        UUID         NOT NULL REFERENCES venues (id),  -- same service, so a real FK
    organizer_id    VARCHAR(100) NOT NULL,   -- the organizer's JWT "sub"; users live in the Auth Server, so NO FK
    title           VARCHAR(200) NOT NULL,
    description     TEXT,
    starts_at       TIMESTAMPTZ  NOT NULL,
    ends_at         TIMESTAMPTZ  NOT NULL,
    sale_starts_at  TIMESTAMPTZ,             -- when the flash sale opens (Phase 4 waiting room)
    status          VARCHAR(20)  NOT NULL DEFAULT 'DRAFT'
                    CHECK (status IN ('DRAFT', 'PUBLISHED', 'CANCELLED')),
    version         BIGINT       NOT NULL DEFAULT 0,   -- optimistic locking (Lesson 3)
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CHECK (ends_at > starts_at)
);

-- Indexes follow the queries you'll actually run
CREATE INDEX idx_events_status_starts_at ON events (status, starts_at);  -- public list: published, upcoming first
CREATE INDEX idx_events_organizer        ON events (organizer_id);       -- "my events" for organizers
CREATE INDEX idx_events_venue            ON events (venue_id);           -- FK lookups and joins