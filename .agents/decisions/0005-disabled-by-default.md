---
name: 0005 Disabled by Default
description: Every shipped config.yml has enable false so nothing is captured until the owner configures the database.
tags:
  - agents/decision
date: 2026-11-13
status: superseded
superseded-by: "[[0010-runs-by-default]]"
related:
  - "[[plugin-config]]"
---

# 0005 Disabled by Default

## Context

A fresh install must not start writing into a store nobody chose.

## Decision

Ship `enable: false` in the four platform `config.yml` files and read a missing `enable` key as `false`. Servers with an installed `config.yml` keep their value.

## Consequences

The plugin stays installed but captures nothing until `enable` is `true`. Released as 0.5.1.

## Evidence

- [[2026-11-13-disabled-default]]
