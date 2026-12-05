---
name: 0004 Log Store Backends
description: MCLog offers sqlite, postgresql and central log stores behind one ILogStore contract.
tags:
  - agents/decision
date: 2026-10-26
status: accepted
related:
  - "[[log-stores]]"
---

# 0004 Log Store Backends

## Context

Servers need a zero-setup default, a shared database option and a network-wide store.

## Decision

Ship `sqlite` as the default (embeddings as text, cosine similarity in Java) and `postgresql` with pgvector `VECTOR(1536)`. Add `central` in 0.3.0, which sends entries and embeddings to the central server under `/api/mclog`. Load drivers through `plugin.yml` `libraries`.

## Consequences

A new backend implements `ILogStore` and is registered in `LogStores.open`.

## Evidence

- [[2026-10-26-mclog-bootstrap]] and [[2026-10-27-central-store]]
