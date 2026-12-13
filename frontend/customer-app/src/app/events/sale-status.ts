import { DatePipe } from '@angular/common';
import { Component, computed, input } from '@angular/core';

@Component({
  selector: 'app-sale-status',
  imports: [DatePipe],
  template: `
    @if (saleStartsAt(); as date) {
      <span class="label">{{ opened() ? 'Sale opened' : 'Sale opens' }}</span>
      <time [attr.datetime]="date">{{ date | date: 'MMM d, y, h:mm a' }}</time>
    } @else {
      <span class="label">Sale date to be announced</span>
    }
  `,
  styles: `
    :host {
      display: grid;
      font-size: 0.9375rem;
    }
    .label {
      color: var(--ink-soft);
    }
    time {
      font-weight: 600;
    }
  `,
})
export class SaleStatus {
  readonly saleStartsAt = input.required<string | null>();
  protected readonly opened = computed(() => Date.parse(this.saleStartsAt() ?? '') <= Date.now());
}
