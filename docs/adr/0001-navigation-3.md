# Navigation 3 with typed route keys in core:navigation

The app has one activity hosting Navigation 3. The back stack is a plain list of `@Serializable` `NavKey`s that we own, the reader is always the root, and every other feature is pushed on top. Navigation 3 lets the tablet side panel be a scene showing one feature beside the two-page spread, which Navigation 2's graph model makes awkward, and it gives predictive back by default.

## Considered Options

- Navigation 2 (Compose): stable for years, but the back stack is hidden behind the controller, and adaptive panes need workarounds.
