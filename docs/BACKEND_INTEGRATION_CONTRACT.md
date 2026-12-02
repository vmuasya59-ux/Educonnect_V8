# EDUCONNECT V8 backend integration contract

This Android source package is an offline-first client. It does **not** contain a production backend, identity provider, Gemini proxy, or conferencing server. Configure these services before any real learner data is used.

## Required services

1. **Identity and school tenancy** — authenticated sign-in, password reset/invitations, school/tenant isolation, server-enforced roles, and guardian-to-learner relationship records.
2. **Sync API** — HTTPS endpoint configured as `CLOUD_SYNC_URL`. The current client sends a versioned JSON batch containing `notes`, `resources`, `assignments`, `submissions`, and `meetings`. It currently expects `{ "accepted": true }` after durable acceptance. The current client is outbound-only; do not describe it as bidirectional sync.
3. **Teacher Mbithi proxy** — HTTPS endpoint configured as `GEMINI_PROXY_URL`. It accepts `{ "question", "persona", "curriculum", "instruction" }` and returns `{ "answer": "..." }`. Keep Gemini credentials in backend secret storage, authenticate callers, enforce per-user quotas, and apply child-safety/content controls.
4. **Meetings** — replace public demo Jitsi rooms with a school-managed deployment or managed service with access controls, room authorization, moderation, and safeguarding procedures.

## Security requirements

- Never place Gemini keys, service-account keys, static bearer tokens, or passwords in `local.properties`, Gradle fields, source code, or the APK.
- Authenticate every API request using short-lived user/session credentials from the identity service. The current client does not yet implement this token lifecycle.
- Enforce school, role, class, and guardian-child authorization on the server; a local role selector is a demo switch, not authentication.
- Validate payload sizes and fields; use idempotent server upserts and stable record identifiers before acknowledging a sync batch.
- Encrypt transport with HTTPS and define retention, deletion, audit, backup, and incident-response policies for learner data.

## Release gate

Do not enable production sync or Gemini until the backend contract, authentication, authorization, and data-protection tests pass. The current sync acknowledgement is a transport acceptance signal, not proof of cross-device replication or conflict resolution.
