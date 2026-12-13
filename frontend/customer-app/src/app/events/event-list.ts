import { Component, computed, inject, input, numberAttribute, signal } from '@angular/core';
import { toObservable, toSignal } from '@angular/core/rxjs-interop';
import { switchMap } from 'rxjs';
import { LoadErrorMessage } from '../shared/load-error-message';
import { LoadState, toLoadState } from '../shared/load-state';
import { Pager } from '../shared/pager';
import { Page, TicketEvent } from './event.model';
import { EventService } from './event.service';
import { EventTicket } from './event-ticket';
import { SaleStatus } from './sale-status';

@Component({
  selector: 'app-event-list',
  imports: [EventTicket, LoadErrorMessage, Pager, SaleStatus],
  template: `
    <h1>Upcoming events</h1>
    @let state = events();
    @switch (state.status) {
      @case ('loading') {
        <p role="status">Loading events…</p>
      }
      @case ('error') {
        <app-load-error [error]="state.error" (retry)="reload()" />
      }
      @case ('loaded') {
        <ul class="tickets">
          @for (event of state.value.content; track event.id) {
            <li>
              <app-event-ticket [event]="event">
                <app-sale-status [saleStartsAt]="event.saleStartsAt" />
              </app-event-ticket>
            </li>
          } @empty {
            <li class="message">
              <h2>No events here yet</h2>
              <p>New events appear as soon as an organizer publishes them.</p>
            </li>
          }
        </ul>
        <app-pager [page]="state.value.page" />
      }
    }
  `,
})
export class EventList {
  private readonly service = inject(EventService);

  /** From the URL, ?page=2. Starts at 1 there and at 0 in the API. */
  readonly page = input(1, {
    transform: (value: unknown) => Math.max(1, numberAttribute(value, 1)),
  });

  private readonly attempt = signal(0);
  private readonly request = computed(() => ({ page: this.page() - 1, attempt: this.attempt() }));

  // switchMap drops the response of an older request when the page changes quickly
  protected readonly events = toSignal(
    toObservable(this.request).pipe(
      switchMap(({ page }) => this.service.list(page).pipe(toLoadState())),
    ),
    { initialValue: { status: 'loading' } as LoadState<Page<TicketEvent>> },
  );

  protected reload(): void {
    this.attempt.update((n) => n + 1);
  }
}
