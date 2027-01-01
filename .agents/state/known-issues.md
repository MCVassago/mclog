---
name: Known Issues
description: Known bugs, limitations, and technical debt currently present in the repository.
tags:
  - agents/state
updated: 2026-12-25
---

# Known Issues

## Packet capture needs a visible Netty channel ^packet-channel

- **Where:** `bukkit/src/main/java/io/github/mcvassago/mclog/bukkit/capture/network/ChannelFinder.java`
- **Symptom:** when a server build hides the channel field, MCLog logs one warning and captures events only.
- **Evidence:** [[0003-netty-handler-for-packet-capture]]

## Embeddings must match the model in use ^embedding-model

- **Where:** `common/.../embedding/OpenRouterEmbeddingClient.java` and the PostgreSQL `VECTOR(1536)` column
- **Symptom:** a search finds only entries embedded with the current model, and PostgreSQL needs a 1536-dimension model.
- **Workaround:** keep the `agents.embeddings` setting of MCLibs on one model, or use `central`, which accepts vectors of any length.
- **Evidence:** [[log-stores]]

## Mode `filter` can miss chat ^filter-chat

- **Where:** `bukkit/.../capture/BatchWriter.java`
- **Symptom:** a player may talk the agent out of writing a chat line in mode `filter`. Commands, kicks and game mode changes are always kept.
- **Workaround:** mode `all`.

## A capture the database refuses is lost ^refused-capture

- **Where:** `bukkit/.../capture/PlainEntryWriter.java`
- **Symptom:** when the database is down, the captures of the batches being written are reported in the console and lost; the rest waits in the queue. A retry was left out: one text a database always refuses would hold up every later capture.

## PostgreSQL searches read every vector ^postgres-scan

- **Where:** `common/.../store/PostgresSchema.java`
- **Symptom:** a search gets slower with the size of the log, which `database.retention_days` bounds. No `hnsw` index, because it returns fewer matches once a second model is stored.
