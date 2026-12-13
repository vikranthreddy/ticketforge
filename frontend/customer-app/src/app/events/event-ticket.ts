import { DatePipe } from '@angular/common';
import { Component, input } from '@angular/core';
import { RouterLink } from '@angular/router';
import { TicketEvent } from './event.model';

/** One event as a ticket: a date stub, a perforated edge, and the details. Content goes in the right-hand slot. */
@Component({
  selector: 'app-event-ticket',
  imports: [DatePipe, RouterLink],
  template: `
    <time class="stub" [attr.datetime]="event().startsAt">
      <span>{{ event().startsAt | date: 'MMM' }}</span>
      <strong>{{ event().startsAt | date: 'd' }}</strong>
      <span>{{ event().startsAt | date: 'y' }}</span>
    </time>
    <div class="details">
      <h2>
        @if (linked()) {
          <a [routerLink]="['/events', event().id]">{{ event().title }}</a>
        } @else {
          {{ event().title }}
        }
      </h2>
      <p>{{ event().venue.name }}, {{ event().venue.city }}</p>
      <p>{{ event().startsAt | date: 'EEEE, h:mm a' }}</p>
    </div>
    <div class="side"><ng-content /></div>
  `,
  styles: `
    :host {
      position: relative;
      display: grid;
      grid-template-columns: 6rem 1fr auto;
      align-items: center;
      background: var(--surface);
      border-radius: 10px;
    }
    .stub {
      align-self: stretch;
      display: grid;
      align-content: center;
      justify-items: center;
      padding: 1.25rem 0;
      color: var(--on-stub);
      background: var(--stub);
      border-radius: 10px 0 0 10px;
      border-right: 2px dashed var(--page);
      font-size: 0.875rem;
    }
    .stub strong {
      font-size: 2.25rem;
      line-height: 1.1;
      font-variant-numeric: tabular-nums;
    }
    .details {
      min-width: 0;
      padding: 1.25rem 1.5rem;
    }
    h2 {
      margin: 0 0 0.25rem;
      font-size: 1.25rem;
      line-height: 1.3;
      overflow-wrap: anywhere;
    }
    h2 a {
      color: inherit;
      text-decoration: none;
    }
    /* Makes the whole ticket clickable while keeping one real link */
    h2 a::after {
      content: '';
      position: absolute;
      inset: 0;
      border-radius: 10px;
    }
    :host(:hover) h2 a {
      text-decoration: underline;
    }
    h2 a:focus-visible {
      outline: none;
    }
    h2 a:focus-visible::after {
      outline: 3px solid var(--accent);
      outline-offset: 2px;
    }
    p {
      margin: 0;
      color: var(--ink-soft);
    }
    .side {
      padding: 1.25rem 1.5rem 1.25rem 0;
      text-align: right;
    }
    @media (max-width: 40rem) {
      :host {
        grid-template-columns: 5rem 1fr;
      }
      .stub {
        grid-row: 1 / 3;
      }
      .details {
        padding: 1rem 1rem 0.5rem;
      }
      .side {
        padding: 0 1rem 1rem;
        text-align: left;
      }
    }
  `,
})
export class EventTicket {
  readonly event = input.required<TicketEvent>();
  readonly linked = input(true);
}
