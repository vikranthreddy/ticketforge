import { Component, inject } from '@angular/core';
import { Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { AuthService } from './auth/auth.service';

@Component({
  selector: 'app-root',
  imports: [RouterLink, RouterLinkActive, RouterOutlet],
  template: `
    <header>
      <div class="bar">
        <a class="brand" routerLink="/">TicketForge</a>
        <nav aria-label="Main">
          <a routerLink="/" routerLinkActive="active" [routerLinkActiveOptions]="{ exact: true }"
            >Events</a
          >
          @if (auth.hasAnyRole('ORGANIZER', 'ADMIN')) {
            <a routerLink="/my-events" routerLinkActive="active">My events</a>
          }
        </nav>
        <div class="account">
          @if (auth.isAuthenticated()) {
            <span class="user">{{ auth.username() }}</span>
            <button class="button quiet" type="button" (click)="auth.logout()">Sign out</button>
          } @else {
            <button class="button" type="button" (click)="auth.login(router.url)">Sign in</button>
          }
        </div>
      </div>
      @if (auth.loginFailed()) {
        <p class="login-failed" role="alert">
          Sign-in isn't available right now. You can still browse events.
        </p>
      }
    </header>
    <main><router-outlet /></main>
  `,
  styles: `
    header {
      background: var(--surface);
    }
    .bar {
      display: flex;
      flex-wrap: wrap;
      align-items: center;
      gap: 0.75rem 1.75rem;
      max-width: var(--width);
      margin: 0 auto;
      padding: 0.875rem 1.25rem;
    }
    .brand {
      color: var(--ink);
      font-size: 1.25rem;
      font-weight: 700;
      text-decoration: none;
    }
    nav {
      display: flex;
      gap: 1.25rem;
    }
    nav a {
      padding: 0.25rem 0;
      color: var(--ink-soft);
      text-decoration: none;
      border-bottom: 2px solid transparent;
    }
    nav a:hover,
    nav a.active {
      color: var(--ink);
    }
    nav a.active {
      border-color: var(--accent);
    }
    .account {
      display: flex;
      align-items: center;
      gap: 0.875rem;
      margin-left: auto;
    }
    .user {
      font-weight: 600;
    }
    .login-failed {
      margin: 0;
      padding: 0.625rem 1.25rem;
      text-align: center;
      background: var(--stub);
      color: var(--on-stub);
    }
    main {
      max-width: var(--width);
      margin: 0 auto;
      padding: 2rem 1.25rem 4rem;
    }
  `,
})
export class App {
  protected readonly auth = inject(AuthService);
  protected readonly router = inject(Router);
}
