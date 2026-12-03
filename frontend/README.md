# StreamHub frontend

Angular 22 app (standalone components, signals, reactive forms, SCSS) for the StreamHub backend.

## Prerequisites

- Node.js 24 LTS (or 22.22+). Check with `node -v`.
- The Spring Boot backend running on http://localhost:8080 (see the README in the repo root).

## Run it

```powershell
cd frontend
npm install        # first time only, downloads node_modules
npm start          # = ng serve, opens on http://localhost:4200
```

During `npm start`, every request to `/api/...` is forwarded to `http://localhost:8080` by
`proxy.conf.json`. The browser only ever talks to port 4200, so the backend needs no CORS setup in dev.

## Other commands

| Command | What it does |
| --- | --- |
| `npm run build` | Production build into `dist/frontend/browser` |
| `npm test` | Unit tests (Vitest) |

## Folder layout

```
src/
  environments/          apiUrl per build (dev / prod)
  app/
    core/auth/           AuthService, JWT interceptor, route guards, API models
    shared/logo/         StreamHub logo component
    features/
      auth/              login, register, and their shared AuthLayout
      home/              page shown after login (calls GET /api/v1/users/me)
    app.routes.ts        URL -> page mapping, with guards
    app.config.ts        app-wide providers (router, HttpClient + interceptor)
public/                  favicon.svg, logo.svg (copied as-is into the build)
```
