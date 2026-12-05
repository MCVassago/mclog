---
name: 0003 Netty Handler for Packet Capture
description: Packets are captured by a duplex handler inserted before packet_handler, found by field type.
tags:
  - agents/decision
date: 2026-10-26
status: accepted
related:
  - "[[capture-pipeline]]"
---

# 0003 Netty Handler for Packet Capture

## Context

Messages sent by plugins never pass through a Bukkit event, and server mappings differ.

## Decision

Insert a Netty handler before `packet_handler` in each player's channel on join. Find the channel by walking the player's server handle for a field of the Netty channel type. Netty is `compileOnly`, and noisy packets are excluded by a configurable name filter.

## Consequences

Works with Spigot and Mojang mappings. When a build hides the channel, MCLog logs one warning and captures events only.

## Evidence

- [[2026-10-26-mclog-bootstrap]] (decision table); `bukkit/.../capture/network/ChannelFinder.java`
