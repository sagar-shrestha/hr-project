# 2026-12-03 — Dev-server access through ngrok

## What was done

- Allow-listed `*.ngrok-free.dev` in the Angular dev server so the ngrok tunnel is no longer
  rejected with `403 Blocked request. This host (...) is not allowed.` The leading dot permits any
  free-plan subdomain, so a new tunnel URL keeps working without editing the config again.
  Non-ngrok hosts are still rejected (verified `evil.example.com` → 403).
- Added a dev-server proxy (`proxy.conf.json`) mapping `/api` → `http://localhost:8080`.
- Switched every frontend service from the hard-coded `http://localhost:8080/api/v1/...` base to the
  same-origin `/api/v1/...`. Chrome's Private Network Access check blocks a public HTTPS origin
  (the ngrok URL) from calling `http://localhost:8080` (`ERR_BLOCKED_BY_LOCAL_NETWORK_ACCESS_CHECKS`),
  so the browser can no longer reach the backend directly when the app is tunneled.

## Files touched

- `frontend/angular.json` — `serve.options.allowedHosts` and `serve.options.proxyConfig`
- `frontend/proxy.conf.json` — new proxy config (`/api` → `localhost:8080`)
- `frontend/src/app/core/services/{auth,employee,endpoint-role,leave,payroll,permission,report,screen,user}.service.ts` — relative API base URLs

## Rationale

Sharing the local frontend over ngrok is a common demo need. The host allow-list fixes the dev-server
403, and the same-origin proxy fixes the follow-on failure: the login request was blocked by Chrome
because the page origin (`https://<tunnel>`) is public while the API target (`localhost:8080`) is
loopback. Proxying through the dev server also removes CORS from the equation.

## Verification

- `https://collie-perceive-encounter.ngrok-free.dev/login` → login as `adminuser` → `/dashboard`,
  then `/screens`; both `/api/v1/auth/signin` and `/api/v1/screens` returned `200` through the tunnel.
- Local `http://localhost:4200/` still returns `200`; unknown Host still returns `403`.

## Notes

- The proxy is a dev-only setting. A production build emits `/api/...` and expects the API to be
  served on the same origin (reverse proxy / gateway).
- ngrok's free plan shows a browser interstitial on first visit; click through it once, or send the
  `ngrok-skip-browser-warning` header for automated checks.
