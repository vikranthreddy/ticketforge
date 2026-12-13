import { Routes } from '@angular/router';
import { requireRole } from './auth/auth.guard';
import { Callback } from './auth/callback';
import { EventList } from './events/event-list';
import { MessagePage } from './shared/message-page';

export const routes: Routes = [
  { path: '', pathMatch: 'full', component: EventList, title: 'Events | TicketForge' },
  {
    path: 'events/:id',
    loadComponent: () => import('./events/event-detail').then((m) => m.EventDetail),
    title: 'Event | TicketForge',
  },
  {
    path: 'my-events',
    canActivate: [requireRole('ORGANIZER', 'ADMIN')],
    loadComponent: () => import('./events/my-events').then((m) => m.MyEvents),
    title: 'My events | TicketForge',
  },
  { path: 'callback', component: Callback, title: 'Signing in | TicketForge' },
  {
    path: 'forbidden',
    component: MessagePage,
    data: {
      heading: 'This page is for organizers',
      text: "Your account doesn't have access to it.",
    },
    title: 'No access | TicketForge',
  },
  {
    path: '**',
    component: MessagePage,
    data: { heading: 'Page not found', text: 'The link may be old or mistyped.' },
    title: 'Not found | TicketForge',
  },
];
