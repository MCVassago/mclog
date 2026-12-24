---
name: release-a-version
description: Ships a new MCLog version through a release branch, the changelog and the Publish and Release workflows. Use when the owner asks for a release.
metadata:
  tags: agents/skill area/ci
  related: "release-workflows gradle-build"
  updated: "2026-12-24"
---

# Release a Version

Outcome: `v{version}` is tagged, the library modules are published and `MCLog-{version}.jar` is attached to a GitHub release.

## Rules

- The owner approved the new version.
- Only a merged `release/{version}` branch publishes; an ordinary merge publishes nothing.

## When to Use

- A set of changes is merged and a new version must be shipped.

## Steps

1. Branch from `master` as `release/{version}`.
2. Set `project-version` in `gradle.properties` to `{version}`.
3. Add `wiki/logs/{Major}/{Minor}/{Patch}/CHANGELOG.md`, which becomes the release notes.
4. Run `./gradlew build` with `GITHUB_ACTOR` and `GITHUB_TOKEN` set.
5. Open a pull request from `release/{version}` into `master` and merge it. The merge starts Publish, then Release, which call the shared `MCEngine/actions` workflows.

## Verification

- The `Publish` and `Release` workflow runs succeed and the `v{version}` release has `MCLog-{version}.jar`.

## Troubleshooting

> [!failure] Publish failed after the merge
> No tag is created on failure. Re-run `publish.yml` with `workflow_dispatch` on `master`.

## Related

- [[release-workflows|Release Workflows]]
