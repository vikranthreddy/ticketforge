export interface Venue {
  id: string;
  name: string;
  address: string;
  city: string;
  capacity: number;
}

/** Dates are ISO strings in UTC. Angular's date pipe shows them in the user's time zone. */
export interface TicketEvent {
  id: string;
  title: string;
  description: string | null;
  startsAt: string;
  endsAt: string;
  saleStartsAt: string | null;
  venue: Venue;
}

export interface ManagedEvent {
  event: TicketEvent;
  status: 'DRAFT' | 'PUBLISHED' | 'CANCELLED';
  organizerId: string;
  version: number;
}

export interface PageInfo {
  size: number;
  /** Starts at 0. */
  number: number;
  totalElements: number;
  totalPages: number;
}

export interface Page<T> {
  content: T[];
  page: PageInfo;
}
