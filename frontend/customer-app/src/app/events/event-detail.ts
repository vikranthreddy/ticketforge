import { DatePipe } from '@angular/common';
import { Component, computed, inject, input, signal } from '@angular/core';
import { toObservable, toSignal } from '@angular/core/rxjs-interop';
import { RouterLink } from '@angular/router';
import { switchMap } from 'rxjs';
import { LoadErrorMessage } from '../shared/load-error-message';
import { LoadState, toLoadState } from '../shared/load-state';
import { TicketEvent } from './event.model';
import { EventService } from './event.service';
import { SaleStatus } from './sale-status';

@Component({
  selector: 'app-event-detail',
  imports: [DatePipe, LoadErrorMessage, RouterLink, SaleStatus],
  template: `
    <p><a routerLink="/">All events</a></p>
    @let state = event();
    @switch (state.status) {
      @case ('loading') {
        <p role="status">Loading event…</p>
      }
      @case ('error') {
        @if (state.error.status === 404 || state.error.status === 400) {
          <section class="message">
            <h1>This event isn't available</h1>
            <p>It may have been cancelled, or the link is wrong.</p>
          </section>
        } @else {
          <app-load-error [error]="state.error" (retry)="reload()" />
        }
      }
      @case ('loaded') {
        @let e = state.value;
        <h1>{{ e.title }}</h1>
        @if (e.description) {
          <p class="description">{{ e.description }}</p>
        }
        <dl>
          <dt>Starts</dt>
          <dd>{{ e.startsAt | date: 'EEEE, MMMM d, y, h:mm a' }}</dd>
          <dt>Ends</dt>
          <dd>{{ e.endsAt | date: 'EEEE, MMMM d, y, h:mm a' }}</dd>
          <dt>Venue</dt>
          <dd>{{ e.venue.name }}<br />{{ e.venue.address }}, {{ e.venue.city }}</dd>
          <dt>Tickets</dt>
          <dd><app-sale-status [saleStartsAt]="e.saleStartsAt" /></dd>
        </dl>
        <p class="note">Times are in your time zone.</p>
      }
    }
  `,
  styles: `
    .description {
      max-width: 60ch;
      font-size: 1.125rem;
      white-space: pre-line;
    }
    dl {
      display: grid;
      grid-template-columns: 6rem 1fr;
      gap: 1rem;
      margin: 2rem 0 1rem;
      padding: 1.5rem;
      background: var(--surface);
      border-radius: 10px;
    }
    dt,
    .note {
      color: var(--ink-soft);
    }
    dd {
      margin: 0;
    }
  `,
})
export class EventDetail {
  private readonly service = inject(EventService);

  /** From the route, /events/:id. */
  readonly id = input.required<string>();

  private readonly attempt = signal(0);
  private readonly request = computed(() => ({ id: this.id(), attempt: this.attempt() }));

  protected readonly event = toSignal(
    toObservable(this.request).pipe(
      switchMap(({ id }) => this.service.get(id).pipe(toLoadState())),
    ),
    { initialValue: { status: 'loading' } as LoadState<TicketEvent> },
  );

  protected reload(): void {
    this.attempt.update((n) => n + 1);
  }
}
