import { Component, computed, inject, input, output } from '@angular/core';
import { Router } from '@angular/router';
import { AuthService } from '../auth/auth.service';
import { LoadError } from './load-state';

@Component({
  selector: 'app-load-error',
  template: `
    <section class="message" role="alert">
      <h2>{{ heading() }}</h2>
      @if (error().status === 401) {
        <p>Sign in to continue where you left off.</p>
        <button class="button" type="button" (click)="auth.login(router.url)">Sign in</button>
      } @else {
        <p>Check your connection, then try again.</p>
        <button class="button" type="button" (click)="retry.emit()">Try again</button>
      }
      @if (error().reference; as reference) {
        <p class="reference">Reference: {{ reference }}</p>
      }
    </section>
  `,
  styles: `
    .reference {
      margin-top: 1rem;
      font-size: 0.8125rem;
      overflow-wrap: anywhere;
    }
  `,
})
export class LoadErrorMessage {
  readonly error = input.required<LoadError>();
  readonly retry = output<void>();

  protected readonly auth = inject(AuthService);
  protected readonly router = inject(Router);
  protected readonly heading = computed(() =>
    this.error().status === 401 ? 'Your session has ended' : "This page couldn't be loaded",
  );
}
