<!-- Copyright (c) 2026 shyakdas -->

# Security Policy

Bageecha is intended to handle garden photos, care notes and account data with care.
Security issues are treated with high priority.

## Supported Versions

Only the latest version on the `main` branch is supported.

## Reporting a Vulnerability

If you discover a security issue:

1. Do not open a public issue
2. Report it privately through GitHub's
   [Report a vulnerability](https://github.com/shyakdas/bageecha/security/advisories/new) form
   (Security tab, then Advisories)
3. Provide a description, reproduction steps, and potential impact

You will receive an acknowledgment within 72 hours.

## Secrets

This repository is public. API keys, Firebase config files (`google-services.json`, `GoogleService-Info.plist`),
signing keystores and service-account files never go in it; CI reads them from GitHub secrets. Gitleaks
scans every pull request and every push to `main`.

## Security Principles

- Keep user data local unless a feature explicitly requires otherwise
- Avoid unnecessary third-party tracking
- Request Android and iOS permissions (camera, microphone, notifications) only when needed for user-facing behavior
- Keep a user's own AI key encrypted on their device; never send it to Bageecha's servers
- Prefer least-privilege access for files, photos, and notifications

Thank you for helping keep Bageecha secure.
