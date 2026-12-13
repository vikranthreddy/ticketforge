import { Component, input } from '@angular/core';
import { RouterLink } from '@angular/router';
import { PageInfo } from '../events/event.model';

/** Previous and next links. The page lives in the URL, so the back button and shared links work. */
@Component({
  selector: 'app-pager',
  imports: [RouterLink],
  template: `
    @if (page().totalPages > 1) {
      <nav aria-label="Pages">
        @if (page().number > 0) {
          <a routerLink="." [queryParams]="{ page: page().number }" rel="prev">Previous</a>
        }
        <span>Page {{ page().number + 1 }} of {{ page().totalPages }}</span>
        @if (page().number + 1 < page().totalPages) {
          <a routerLink="." [queryParams]="{ page: page().number + 2 }" rel="next">Next</a>
        }
      </nav>
    }
  `,
  styles: `
    nav {
      display: flex;
      justify-content: center;
      gap: 1.25rem;
      margin-top: 2rem;
      color: var(--ink-soft);
    }
  `,
})
export class Pager {
  readonly page = input.required<PageInfo>();
}
