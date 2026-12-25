---
name: 0002 Agent Writes the Log Through One Tool
description: Each capture batch is sent to the agent with exactly one tool, write_log_contents, and that tool alone inserts rows.
tags:
  - agents/decision
date: 2026-10-26
status: accepted
related:
  - "[[capture-pipeline]]"
---

# 0002 Agent Writes the Log Through One Tool

## Context

Log entries must be readable text that names every player, written without blocking the server.

## Decision

Send each batch to the MCAgents agent with only `write_log_contents`. The tool accepts only the server caller and an open batch id, stores the agent's text with the raw captures below it, and embeds it. In mode `all` an uncovered capture is written plainly as a fallback; in mode `filter` it is dropped, except commands, kicks and game mode changes.

## Consequences

Nobody else can forge entries. All prompting, database and embedding work runs off the server thread.

## Evidence

- [[2026-10-26-mclog-bootstrap]] (decision table); `tools/.../WriteLogContentsTool.java`
