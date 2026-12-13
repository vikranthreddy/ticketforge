import { HttpClient, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { of } from 'rxjs';
import { vi } from 'vitest';
import { environment } from '../../environments/environment';
import { authInterceptor } from './auth.interceptor';
import { AuthService } from './auth.service';

describe('authInterceptor', () => {
  const url = `${environment.apiUrl}/api/events`;
  const unauthorized = { status: 401, statusText: 'Unauthorized' };
  let token: string;
  let forgetSession: ReturnType<typeof vi.fn>;
  let http: HttpClient;
  let backend: HttpTestingController;

  beforeEach(() => {
    token = 'abc';
    forgetSession = vi.fn();
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(withInterceptors([authInterceptor])),
        provideHttpClientTesting(),
        { provide: AuthService, useValue: { accessToken: () => of(token), forgetSession } },
      ],
    });
    http = TestBed.inject(HttpClient);
    backend = TestBed.inject(HttpTestingController);
  });

  afterEach(() => backend.verify());

  it('adds the token to gateway calls', () => {
    http.get(url).subscribe();
    expect(backend.expectOne(url).request.headers.get('Authorization')).toBe('Bearer abc');
  });

  it('never sends the token to another host, even one that starts the same way', () => {
    for (const other of ['https://example.com/api', `${environment.apiUrl}.evil.example/api`]) {
      http.get(other).subscribe();
      expect(backend.expectOne(other).request.headers.has('Authorization')).toBe(false);
    }
  });

  it('sends no header when signed out', () => {
    token = '';
    http.get(url).subscribe();
    expect(backend.expectOne(url).request.headers.has('Authorization')).toBe(false);
  });

  it('drops a rejected token and repeats the read without it', () => {
    let result: unknown;
    http.get(url).subscribe((body) => (result = body));
    backend.expectOne(url).flush(null, unauthorized);

    const retry = backend.expectOne(url);
    expect(retry.request.headers.has('Authorization')).toBe(false);
    retry.flush('events');
    expect(forgetSession).toHaveBeenCalledOnce();
    expect(result).toBe('events');
  });

  it('does not repeat a rejected write', () => {
    let status = 0;
    http.post(url, {}).subscribe({ error: (error) => (status = error.status) });
    backend.expectOne(url).flush(null, unauthorized);
    expect(status).toBe(401);
  });
});
