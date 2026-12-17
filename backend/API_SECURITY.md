# LocalSathi API security and endpoint reference

This document describes the API routes mounted by `backend/server.js`. Requests use JSON unless stated otherwise. Keep this contract aligned with frontend API calls when routes are changed.

## Authentication

Protected routes require:

`Authorization: Bearer <LocalSathi JWT>`

JWTs are signed with `JWT_SECRET` using HS256 and expire after 24 hours. The server intentionally fails to start if `JWT_SECRET` is missing. Passwords and password-reset fields are excluded from normal user queries.

## Active endpoints

| Method | Path | Access | Purpose |
|---|---|---|---|
| POST | `/api/auth/signup` | Public, rate limited | Create an account |
| POST | `/api/auth/login` | Public, rate limited | Sign in |
| GET | `/api/auth/profile/:id` | Owner only | Read own profile |
| PUT | `/api/auth/profile/:id` | Owner only | Update allowlisted profile fields |
| POST | `/api/auth/change-password` | Authenticated, rate limited | Change password after checking current password |
| POST | `/api/auth/forgot-password` | Public, rate limited | Request a reset link |
| POST | `/api/auth/reset-password/:token` | Public, rate limited | Reset password using a one-time hashed token |
| GET | `/api/user/:id` | Owner only | Read favorites, badges and profile |
| PUT | `/api/user/:id` | Owner only | Update allowlisted profile fields |
| POST | `/api/user/:id/favorite` | Owner only | Toggle a favorite place |
| POST | `/api/user/:id/badge` | Owner only | Unlock the server-validated Mumbai Explorer badge |
| DELETE | `/api/user/:id` | Owner only | Delete account and associated trips, feedback and reviews |
| POST | `/api/trips` | Authenticated | Save a trip for the current user |
| GET | `/api/trips/me` | Authenticated | Read the current user's trip history |
| DELETE | `/api/trips/me` | Authenticated | Clear the current user's trip history |
| GET | `/api/reviews/:placeId` | Public, read only | Read reviews for a place |
| POST | `/api/reviews` | Authenticated | Submit a review under the authenticated account name |
| GET | `/api/feedback` | Public, read only | Read public feedback snippets |
| POST | `/api/feedback` | Authenticated, rate limited | Submit feedback under the authenticated account |
| POST | `/api/contact` | Public, rate limited | Submit a contact message |
| POST | `/api/chat` | Public, API rate limited | Send a bounded message to the AI travel assistant |

## Endpoint migration

Trip history no longer accepts a user ID in the URL. The frontend now uses `GET /api/trips/me` and `DELETE /api/trips/me`; trip creation derives the owner from the JWT rather than trusting a body-supplied `userId`.

Review and feedback creation now require a valid JWT. The backend derives the review/feedback author from the authenticated account rather than trusting a submitted display name or user ID.

## Environment variables

- `MONGO_URI`: production MongoDB connection string.
- `JWT_SECRET`: long, random signing secret; never commit it.
- `FRONTEND_URL`: public frontend origin used in password-reset links.
- `CORS_ORIGINS`: comma-separated allowed browser origins.
- `EMAIL_USER` and `EMAIL_PASS`: mail delivery credentials.
- `GEMINI_API_KEY`: AI chat provider key.

## Deployment notes and remaining controls

- Backend dependency versions are defined in `package.json`; regenerate and commit `backend/package-lock.json` whenever those dependencies change.

- The in-process rate-limit store is per server process. On serverless hosting, it is not a global limit across all instances. Use a shared Redis-compatible store or provider-level WAF/rate limiting for production-wide enforcement.
- CORS controls browser access; it is not API authentication. Protected endpoints still verify JWTs.
- Configure Google Maps keys with the minimum required APIs and website/Android application restrictions. Browser and Android API keys are visible to clients by design and must be restricted.
- Keep Vercel environment variables out of Git. The example environment files contain placeholders only.
- JWTs are currently stored by the frontend in localStorage. Continue preventing XSS and consider an HttpOnly, Secure, SameSite cookie design if the authentication architecture is later migrated.
- The legacy files `profile.js`, `setting.js`, `settings.js`, and `places.js` are not mounted by `server.js`; they do not currently create public endpoints. Do not mount them without a separate security review.
- CI runs dependency audit, backend syntax checks, and the frontend production build. It does not replace live integration tests against MongoDB, mail delivery, Google Maps, or Vercel.
