import { HttpErrorResponse, HttpHeaders } from '@angular/common/http';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { of, throwError } from 'rxjs';
import { vi } from 'vitest';
import { AuthService } from '../auth/auth.service';
import { TicketEvent } from './event.model';
import { EventList } from './event-list';
import { EventService } from './event.service';

describe('EventList', () => {
  const list = vi.fn();
  const jazz: TicketEvent = {
    id: 'e1',
    title: 'Late Jazz Session',
    description: null,
    startsAt: '2027-02-20T21:00:00Z',
    endsAt: '2027-02-20T23:30:00Z',
    saleStartsAt: null,
    venue: {
      id: 'v1',
      name: 'The Anvil Club',
      address: '42 Main Street',
      city: 'Chicago',
      capacity: 800,
    },
  };
  const page = (content: TicketEvent[]) => ({
    content,
    page: { size: 20, number: 0, totalElements: content.length, totalPages: 1 },
  });
  let fixture: ComponentFixture<EventList>;

  async function render(): Promise<HTMLElement> {
    TestBed.configureTestingModule({
      providers: [
        provideRouter([]),
        { provide: EventService, useValue: { list } },
        { provide: AuthService, useValue: {} },
      ],
    });
    fixture = TestBed.createComponent(EventList);
    await fixture.whenStable();
    return fixture.nativeElement;
  }

  beforeEach(() => list.mockReset());

  it('shows each event with a link to its page', async () => {
    list.mockReturnValue(of(page([jazz])));
    const element = await render();
    expect(element.querySelector('a')?.getAttribute('href')).toBe('/events/e1');
    expect(element.textContent).toContain('The Anvil Club, Chicago');
    expect(element.textContent).toContain('Sale date to be announced');
  });

  it('explains an empty list', async () => {
    list.mockReturnValue(of(page([])));
    expect((await render()).textContent).toContain('No events here yet');
  });

  it('converts ?page=2 to the API page 1, and treats nonsense as the first page', async () => {
    list.mockReturnValue(of(page([])));
    await render();
    fixture.componentRef.setInput('page', '2');
    await fixture.whenStable();
    expect(list).toHaveBeenLastCalledWith(1);
    fixture.componentRef.setInput('page', 'abc');
    await fixture.whenStable();
    expect(list).toHaveBeenLastCalledWith(0);
  });

  it('shows the correlation ID on failure and loads again on request', async () => {
    const headers = new HttpHeaders({ 'X-Correlation-Id': 'ref-12345678' });
    list.mockReturnValueOnce(throwError(() => new HttpErrorResponse({ status: 500, headers })));
    const element = await render();
    expect(element.textContent).toContain('Reference: ref-12345678');

    list.mockReturnValue(of(page([jazz])));
    element.querySelector('button')!.click();
    await fixture.whenStable();
    expect(element.textContent).toContain('Late Jazz Session');
  });
});
