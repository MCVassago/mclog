# Changelog — 0.7.0

**Released:** 2026-12-23

MCLog sends embedding requests with the HTTP client in MCLibs. Commands, AI tools and
settings are the same.

## Changed

- MCLog needs MCLibs 0.2.0 or newer.

## Removed

- `HttpPoster` and `JdkHttpPoster` from `mclog-common`. Use `HttpTransport` and
  `JdkHttpTransport` in `plugin-libs-common`.

## Upgrading

1. Install MCLibs 0.2.0 or newer.
2. Replace the MCLog jar and restart.
