# Customer app

The TicketForge website, built with Angular 21. Design decisions are in [ADR-0010](../../docs/adr/0010-angular-customer-app.md).

## Run

Start the Auth Server, the gateway and the Event Catalog first (see the [main README](../../README.md#running-locally)).

```bash
npm ci
npm start      # http://localhost:4200
npm test
npm run build
```

Use port 4200 and `localhost`, not `127.0.0.1`: the Auth Server accepts only registered redirect addresses.

## Pages

| Path | Who | Shows |
|---|---|---|
| `/` | Everyone | Published events, `?page=2` for more |
| `/events/:id` | Everyone | One event |
| `/my-events` | Organizer, admin | Your own events, including drafts |
| `/callback` | | Where the Auth Server returns after sign-in |

## Where things are

| Folder | Contents |
|---|---|
| `src/app/auth` | Sign-in, session, route guard, and the interceptor that adds the token to gateway calls |
| `src/app/events` | Event pages and the API client |
| `src/app/shared` | Loading and error states, paging |
| `src/environments` | Gateway and Auth Server addresses |
| `public/silent-renew.html` | Loaded in a hidden iframe to renew the token |

## Installing packages

`npm ci` works with any recent npm. With npm 10, `npm install <package>` can fail with `Cannot read properties of null (reading 'edgesOut')`. Use `npx npm@11 install <package>` instead.
