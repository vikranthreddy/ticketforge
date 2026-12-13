import { Component, input } from '@angular/core';
import { RouterLink } from '@angular/router';

/** A page with only a message. The text comes from the route's data. */
@Component({
  selector: 'app-message-page',
  imports: [RouterLink],
  template: `
    <section class="message">
      <h1>{{ heading() }}</h1>
      <p>{{ text() }}</p>
      <a class="button" routerLink="/">See all events</a>
    </section>
  `,
})
export class MessagePage {
  readonly heading = input.required<string>();
  readonly text = input.required<string>();
}
