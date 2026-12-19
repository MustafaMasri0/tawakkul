# One Gradle module per feature, route keys shared in core:navigation

Each feature is one module (`feature:*`) that depends only on `core:*`; features never depend on each other. To open another feature, a feature pushes that feature's route key, and all route keys live in `core:navigation`.

## Considered Options

- An `api`/`impl` split per feature: stronger isolation, but double the modules for a one-developer project. If the shared key list becomes a bottleneck, each feature's keys move into a `feature:x:api` module and nothing else changes.
