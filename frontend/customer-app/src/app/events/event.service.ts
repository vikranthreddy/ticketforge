import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { ManagedEvent, Page, TicketEvent } from './event.model';

@Injectable({ providedIn: 'root' })
export class EventService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.apiUrl}/api/events`;

  list(page: number): Observable<Page<TicketEvent>> {
    return this.http.get<Page<TicketEvent>>(this.baseUrl, { params: { page } });
  }

  get(id: string): Observable<TicketEvent> {
    return this.http.get<TicketEvent>(`${this.baseUrl}/${encodeURIComponent(id)}`);
  }

  listMine(page: number): Observable<Page<ManagedEvent>> {
    return this.http.get<Page<ManagedEvent>>(`${this.baseUrl}/mine`, { params: { page } });
  }
}
