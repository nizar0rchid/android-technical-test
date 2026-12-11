# Six-module Clean architecture

The starting codebase had only `:app` and `:data`, with the UI depending on network DTOs and manual dependency wiring; the assignment explicitly evaluates architecture, multi-modularity, patterns, and dependency injection. We split the app into `:app`, `:core`, `:domain`, `:data`, `:feature:albums`, and `:feature:detail`, with dependencies pointing inward: features depend on domain and core, data implements domain ports, and app is the composition root.

## Considered Options

- **Keep two modules**: cheapest, but boundaries remain conventions rather than compiler-enforced rules and the multi-modular criterion is not demonstrated.
- **One module with package-by-layer**: ideal for small apps, but nothing prevents presentation from reaching into data or network types.
- **Nine or more modules in the style of Now in Android**: stronger separation, but the extra Gradle modules, duplicated convention plugins, and navigation indirection add ceremony without improving this app's test seams.
- **Six modules**: enough boundaries to make the architecture visible and enforceable while keeping the build understandable in a technical-test timeframe.

## Consequences

- `:domain` is a pure Kotlin/JVM module: no Android, Room, Retrofit, or Compose types, so its tests run fast and its ports stay honest.
- `:data` depends on `:domain` and implements its repository port; `:feature:*` modules cannot see DTOs, Room entities, or Retrofit services.
- `:app` owns Hilt aggregation, navigation, the analytics implementation, and the image loader; moving wiring there keeps features independent of each other.
- Gradle configuration grows and new modules need consistent Kotlin/Compose/Hilt setup; convention plugins are a later refactor if the module count grows.
- A feature that later needs another feature's UI must promote that UI to `:core` rather than depend on the feature directly.
