# Security Policy

## Supported Versions

Only the latest release on the `main` branch receives security updates.

| Version | Supported |
| --- | --- |
| `1.0.x` | Yes |
| `< 1.0.0` | No |

## Reporting a Vulnerability

Please **do not** report security vulnerabilities in public GitHub issues if they could put users or infrastructure at risk.

1. Use **GitHub Security Advisories** (`Security → Advisories → Report a vulnerability`) on https://github.com/aurabeat1/auramovies/security/advisories/new.
2. Include:
   - Affected platform(s) and version/commit
   - Clear reproduction steps or proof of concept
   - Expected security impact
3. You will receive an acknowledgement and triage status once reviewed.

## Secrets & Credentials Hygiene

- Never commit `local.properties`, keystores (`.jks`, `.keystore`), signing certificates, API secrets, or Supabase service-role keys.
- Use GitHub Actions Secrets (`AURAMOVIES_SUPABASE_URL`, `AURAMOVIES_SUPABASE_ANON_KEY`, `AURAMOVIES_LOCAL_PROPERTIES`) for CI builds.
- Report any accidentally exposed secret immediately so it can be rotated.
