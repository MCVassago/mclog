---
name: 2026-12-23 Embedding Transport
description: Task record for sending embedding requests through the MCLibs HTTP client; closes with release 0.7.0.
tags:
  - agents/history
  - area/storage
date: 2026-12-23
---

# Embedding Transport

**Status:** done, merged through release 0.7.0

## Goal

One HTTP client for all plugins. MCLibs 0.2.0 has `HttpTransport`, so MCLog drops its own.

## Tasks

| # | Title | Branch |
|---|---|---|
| 1 | Send embeddings through MCLibs | `refactor/embedding-transport` |
| 2 | Release 0.7.0 | `release/0.7.0` |

## Progress

### Task 1: refactor/embedding-transport

- `HttpPoster` and `JdkHttpPoster` are gone; `OpenRouterEmbeddingClient` takes the MCLibs `HttpTransport`. Address, headers, timeout and messages are unchanged, and redirects are still not followed.
- `./gradlew build` passes. A new check covers a request that gets no answer.

### Task 2: release/0.7.0

- `project-version` is 0.7.0, minor because published classes are gone. Not run on a live server.
