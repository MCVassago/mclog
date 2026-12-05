---
name: Known Issues
description: Known bugs, limitations, and technical debt currently present in the repository.
tags:
  - agents/state
updated: 2026-12-05
---

# Known Issues

## Packet capture needs a visible Netty channel ^packet-channel

- **Where:** `bukkit/src/main/java/io/github/mcvassago/mclog/bukkit/capture/network/ChannelFinder.java`
- **Symptom:** when a server build hides the channel field, MCLog logs one warning and captures events only.
- **Evidence:** [[0003-netty-handler-for-packet-capture]]

## Embeddings must match the model in use ^embedding-model

- **Where:** `common/.../embedding/OpenRouterEmbeddingClient.java` and the PostgreSQL `VECTOR(1536)` column
- **Symptom:** a search finds only entries embedded with the current model, and PostgreSQL needs a 1536-dimension model.
- **Workaround:** keep `agents.embeddings` on one model, or use `central`, which accepts vectors of any length.
- **Evidence:** [[log-stores]]
