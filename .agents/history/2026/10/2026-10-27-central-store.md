---
name: 2026-10-27 Central Store
description: Task record for the database.type central log store, MCLog's entries, embeddings and vector search on the central server through the shared central_server block, through release 0.3.0.
tags:
  - agents/history
  - area/storage
date: 2026-10-27
---

# Central log store

**Status:** complete

## Goal

Every plugin on the network can keep its data on one central server
(MCEngine/server-expressjs) with `database.type: "central"` and a top-level `central_server`
block of the same shape everywhere. MCLog's log is also the RAG data the central server's own
agent searches for MCAgents' `ask_global`, so keeping it there puts every game server's log in
the one place that agent looks.

## Objective

* `database.type: central` selects `io.github.mcvassago.mclog.common.central.CentralLogStore`,
  an `ILogStore` over `/api/mclog` (insert, recent, count, embeddings, search).
* `central_server.{url, token, timeout_seconds}` in all four platform `config.yml` copies and
  in `LogConfig`.
* `./gradlew build` passes, with a test against a local HTTP stub; the chain merges in order
  and Publish/Release are green.

## Decisions taken while the owner was away

| Question | Choice |
|---|---|
| Where the search runs | On the central server; the client only sends the query vector. |
| `dimensions()` | `0`: the server takes vectors of any length. |
| `initialize()` | One `count()`, so a wrong URL or token stops MCLog at start like an unreachable PostgreSQL does. |
| Model names | Lower-cased by the client too, as every store keys embeddings. |
| Version | `0.3.0`: a new backend, no break. |

## Tasks

| # | Title | Branch | PR |
|---|---|---|---|
| 1 | Central log store | `feat/central-store` | #14 |
| 2 | Release | `release/0.3.0` | #15 |
