import { Component, computed, inject, input, numberAttribute, signal } from '@angular/core';
import { toObservable, toSignal } from '@angular/core/rxjs-interop';
import { switchMap } from 'rxjs';
import { LoadErrorMessage } from '../shared/load-error-message';
import { LoadState, toLoadState } from '../shared/load-state';
import { Pager } from '../shared/pager';
import { ManagedEvent, Page } from './event.model';
import { EventService } from './event.service';
import { EventTicket } from './event-ticket';

/** Organizers only: a protected API call, with the token added by the interceptor. */
@Component({
  selector: 'app-my-events',
  imports: [EventTicket, LoadErrorMessage, Pager],
  template: `
    <h1>My events</h1>
    @let state = events();
    @switch (state.status) {
      @case ('loading') {
        <p role="status">Loading your events…</p>
      }
      @case ('error') {
        <app-load-error [error]="state.error" (retry)="reload()" />
      }
      @case ('loaded') {
        <ul class="tickets">
          @for (item of state.value.content; track item.event.id) {
            <li>
              <app-event-ticket [event]="item.event" [linked]="item.status === 'PUBLISHED'">
                <span class="status" [class.published]="item.status === 'PUBLISHED'">
                  {{ labels[item.status] }}
                </span>
              </app-event-ticket>
            </li>
          } @empty {
            <li class="message">
              <h2>You haven't created any events</h2>
              <p>
                Create one with <code>POST /api/events</code>. A form for this comes with the admin
                app.
              </p>
            </li>
          }
        </ul>
        <app-pager [page]="state.value.page" />
      }
    }
  `,
  styles: `
    .status {
      padding: 0.25rem 0.75rem;
      border: 1px solid var(--ink-soft);
      border-radius: 6px;
      color: var(--ink-soft);
      font-size: 0.875rem;
    }
    .published {
      border-color: var(--accent);
      color: var(--accent);
    }
  `,
})
export class MyEvents {
  private readonly service = inject(EventService);
  protected readonly labels = { DRAFT: 'Draft', PUBLISHED: 'Published', CANCELLED: 'Cancelled' };

  readonly page = input(1, {
    transform: (value: unknown) => Math.max(1, numberAttribute(value, 1)),
  });

  private readonly attempt = signal(0);
  private readonly request = computed(() => ({ page: this.page() - 1, attempt: this.attempt() }));

  protected readonly events = toSignal(
    toObservable(this.request).pipe(
      switchMap(({ page }) => this.service.listMine(page).pipe(toLoadState())),
    ),
    { initialValue: { status: 'loading' } as LoadState<Page<ManagedEvent>> },
  );

  protected reload(): void {
    this.attempt.update((n) => n + 1);
  }
}
