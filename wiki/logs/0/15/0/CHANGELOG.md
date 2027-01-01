# Changelog: 0.15.0

**Released:** 2027-01-01

MCLog needs MCLibs 0.15.0 and has no `settings.yml` anymore.

## Changed

- The AI key and models are set once for every plugin: `/mclibs settings set MCLibs agents.text <model>`.
- The default settings are in the code of the plugin. The settings you changed stay in the database.

## Upgrading

Stop the server, replace the jar and update MCLibs and every MCEngine plugin at the same time. Models and keys that you set for MCLog alone no longer count, so set them once for MCLibs.
