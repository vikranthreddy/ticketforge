import { TestBed } from '@angular/core/testing';
import {
  ActivatedRouteSnapshot,
  provideRouter,
  RouterStateSnapshot,
  UrlTree,
} from '@angular/router';
import { vi } from 'vitest';
import { requireRole } from './auth.guard';
import { AuthService } from './auth.service';

describe('requireRole', () => {
  const login = vi.fn();

  function run(user: { signedIn: boolean; hasRole: boolean }) {
    login.mockClear();
    TestBed.configureTestingModule({
      providers: [
        provideRouter([]),
        {
          provide: AuthService,
          useValue: { isAuthenticated: () => user.signedIn, hasAnyRole: () => user.hasRole, login },
        },
      ],
    });
    return TestBed.runInInjectionContext(() =>
      requireRole('ORGANIZER')(
        {} as ActivatedRouteSnapshot,
        { url: '/my-events?page=2' } as RouterStateSnapshot,
      ),
    );
  }

  it('sends a visitor to the login and remembers the page', () => {
    expect(run({ signedIn: false, hasRole: false })).toBe(false);
    expect(login).toHaveBeenCalledWith('/my-events?page=2');
  });

  it('sends a user without the role to /forbidden', () => {
    expect((run({ signedIn: true, hasRole: false }) as UrlTree).toString()).toBe('/forbidden');
    expect(login).not.toHaveBeenCalled();
  });

  it('lets a user with the role in', () => {
    expect(run({ signedIn: true, hasRole: true })).toBe(true);
  });
});
