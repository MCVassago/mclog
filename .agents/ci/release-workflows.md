---
name: Release Workflows
description: The Publish and Release GitHub Actions workflows of MCLog and what triggers each.
tags:
  - agents/domain
  - area/ci
related:
  - "[Release a Version](../skills/release-a-version/SKILL.md)"
  - "[[gradle-build]]"
source-paths:
  - .github/workflows/publish.yml
  - .github/workflows/release.yml
updated: 2026-12-24
---

# Release Workflows

Both workflows are thin callers of the shared `MCEngine/actions` workflows at `master`.

## Structure

| File | Trigger | Does |
|------|---------|------|
| `.github/workflows/publish.yml` | A merged pull request from a `release/{version}` branch into `master`, or `workflow_dispatch` | Calls `publish.yml`: builds, tests, publishes the library modules and then tags `v{version}`. Skips when the tag exists |
| `.github/workflows/release.yml` | A completed `Publish` run on `release/**` or `master`, or `workflow_dispatch` with an optional `tag` input | Calls `release.yml`: builds the server jar `MCLog-{version}.jar` and attaches it to a GitHub release with the changelog as notes |

## Rules and Invariants

- A release happens only through a `release/{version}` pull request whose `{version}` equals `project-version`: [Release a Version](../skills/release-a-version/SKILL.md).
- `publish.yml` passes `secrets: inherit` and needs `contents: write` and `packages: write`; `release.yml` needs `contents: write`, `actions: write` and `packages: read`.
