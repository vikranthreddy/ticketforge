import { Component, inject, OnInit } from '@angular/core';
import { Router } from '@angular/router';
import { AuthService } from './auth.service';

/** Where the Auth Server sends the browser after login. AuthService.init() has already exchanged the code. */
@Component({
  selector: 'app-callback',
  template: `
    @if (!auth.isAuthenticated()) {
      <section class="message">
        <h1>Sign-in didn't finish</h1>
        <p>The login may have expired, or this page was reloaded.</p>
        <button class="button" type="button" (click)="auth.login('/')">Sign in again</button>
      </section>
    }
  `,
})
export class Callback implements OnInit {
  protected readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  ngOnInit(): void {
    if (this.auth.isAuthenticated()) {
      this.router.navigateByUrl(this.auth.takeReturnUrl(), { replaceUrl: true });
    }
  }
}
