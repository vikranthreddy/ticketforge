# ADR-0001: Use a monorepo

- Status: Accepted
- Date: 2026-12-05

## Context

TicketForge is built by a single developer as a portfolio project. It has about nine services, two Angular apps, shared event contracts, and infrastructure code. Reviewers will look at it briefly, so it needs one clear entry point and an easy way to run it.

## Decision

Keep everything in one GitHub repository with top-level folders `services/`, `libs/`, `frontend/`, `deploy/`, `docs/` and `load-tests/`. A multi-module Maven build manages Java versions centrally. CI uses path-filtered GitHub Actions workflows so a change to one service only builds and tests that service.

## Alternatives considered

- **One repository per service.** This matches how separate teams often work, but a solo project would pay the overhead (versioning shared contracts, duplicated CI, scattered documentation) without the benefits.
- **A separate GitOps repository for deployment manifests.** Deferred. It may be added in Phase 7 as a real-world pattern for ArgoCD.

## Consequences

**Positive**
- One link, one README, one clone, and a one-command local setup.
- Cross-service changes, such as an event contract, land in a single commit and review.
- Architecture docs, ADRs and load-test results live next to the code.

**Negative**
- CI needs path filters to avoid rebuilding everything.
- Shared libraries can encourage coupling, so `libs/` stays limited to event schemas and security configuration.
- Services stay independently buildable and deployable, so they could be split into separate repositories later without code changes.
