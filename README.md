# AndroidRecruitmentTestApp
## ÉNONCÉ

Vous devez améliorer une application native Android affichant la liste des items suivant (titres d'albums) : https://leboncoin.github.io/android-technical-test/technical-test.json

### Prérequis 

* Le projet est à réaliser sur la plateforme Android (API minimum 24) avec la dernière version stable d'Android Studio
* Vous devez implémenter un système de persistance des données afin que les données puissent être disponibles offline, même après redémarrage de l'application
* Vous êtes invité à modifier tout ce qui vous semble pertinent pour améliorer le code existant
* Il y a des pièges et anomalies à débusquer et à corriger. Arriverez-vous à tous les corriger? 
* Vous devez intégrer une fonctionnalité de mise en favoris qui persiste en local
* Vous devez implementer un écran de détail
* Vous êtes libre d'utiliser le langage et les librairies que vous voulez
* Votre code doit être versionné sur un dépôt Git librement consultable. Vous êtes libre de créer plusieurs branches pour votre développement, mais nous ne relirons que la branche configurée par défaut, veillez à ce que celle-ci soit à jour
* Un document récapitulant les choix d'architecture, des patterns et des librairies appliquées

### Nous observerons particulièrement 

* L'architecture 
* Votre capacité à débusquer et corriger les bugs
* L'aspect multi-modulaire
* Les patterns appliqués
* Les choix de librairies
* Les performances de l'application
* Les tests
* L'utilisation d'un framework d'injection de dépendance
* La justification des choix effectués

### Bonus

* Votre capacité à faire évoluer l'existant et à planifier les évolutions.
  On souhaite vous faire réfléchir à la planification des évolutions de l'application, et le documenter. 

### Attendu

On attend que vous développiez cette app comme si c'était un projet professionnel. 
Nous vous recommandons de prendre entre (~ 4 à 6 heures) pour le réaliser.
Si plus de temps est nécessaire, merci de le demander.

### Nous rejetterons le test si un des éléments suivants n'est pas présent:

* Tests unitaires
* L'application crash systématiquement
* La gestion des changements de configuration
* Aucune justification des choix effectués


---

## ASSIGNMENT

You must improve a native Android application displaying the following items (album titles): https://leboncoin.github.io/android-technical-test/technical-test.json

### Prerequisites

* The project must be developed on the Android platform (minimum API 24) with the latest stable version of Android Studio
* You must implement a data persistence system so that data can be available offline, even after restarting the application
* You are invited to modify anything you deem relevant to improve the existing code
* There are traps and bugs to uncover and fix. Will you be able to fix them all?
* You must integrate a favorites feature that persists locally
* You must implement a detail screen
* You are free to use the language and libraries you want
* Your code must be versioned on a freely accessible Git repository. You are free to create multiple branches for your development, but we will only review the default configured branch, make sure it is up to date
* A document summarizing the architecture choices, patterns and libraries applied

### We will particularly observe

* The architecture
* Your ability to find and fix bugs
* The multi-modular aspect
* The patterns applied
* Library choices
* Application performance
* Tests
* The use of a dependency injection framework
* Justification of choices made

### Bonus

* Your ability to evolve the existing codebase and plan for future developments.
  We want you to think about planning the application's evolutions, and document it.

### Expected

We expect you to develop this app as if it were a professional project.
We recommend taking between (~4 to 6 hours) to complete it.
If more time is needed, please ask.

### We will reject the test if any of the following elements is not present:

* Unit tests
* The application crashes systematically
* Configuration changes management
* No justification for choices made

---

## Solution

An offline-first Android album catalog built with Kotlin, Jetpack Compose, Room, Retrofit, Hilt, and the existing Spark design system. The UI reads the catalog from a local Room cache, refreshes in the background, and remains usable after a restart or when the network is unavailable.

### How the submission addresses the brief

| Criterion | Response | Evidence |
| --- | --- | --- |
| Offline persistence | Room is the UI source of truth. Refresh writes the full snapshot transactionally, and cached content is available after restart or network failure. | `data/`, [ADR 0001](docs/adr/0001-offline-first-room-cache.md) |
| Favorites persisted locally | A separate `favorites` table and an idempotent `SetFavorite` use case persist marks; favorites survive refresh and reappear in the joined `Album` stream. List and detail expose accessible toggles backed by the shared `:core` control; a failed write surfaces a non-blocking snackbar and leaves persisted state unchanged. | `data/`, `domain/`, `feature/albums`, `feature/detail`, `core`, `docs/ARCHITECTURE.md` |
| Detail screen | The `detail/{albumId}` route carries only the album ID. The cache-backed detail screen observes Room by ID (never refetches), renders the full-size image with a failure fallback, title, grouping, and item ID, and shows Loading, Content, or NotFound. | `app/.../navigation`, `feature/detail`, `docs/ARCHITECTURE.md` |
| Architecture | Six Gradle modules with inward dependencies; presentation never reaches into DTOs, Room entities, or Retrofit services. | [Architecture](docs/ARCHITECTURE.md), [ADR 0002](docs/adr/0002-six-module-clean-architecture.md) |
| Multi-modularity | `:app`, `:core`, `:domain`, `:data`, `:feature:albums`, and `:feature:detail`, wired and enforced in Gradle. | `settings.gradle.kts`, module build files |
| Patterns | MVVM, one immutable `StateFlow` per screen, repository/local source of truth, use cases as domain seams, constructor injection. | [Architecture](docs/ARCHITECTURE.md) |
| Bug fixing | A 16-entry ledger records the starting bugs and traps with symptom, root cause, correction, and verification. | [Bug and trap ledger](docs/BUGS.md) |
| Tests | 51 JVM tests cover domain use cases, Room repository behavior, mappers, list/detail ViewModel states (including cross-screen favorite consistency and analytics events through a fake tracker), and the debug analytics implementation. `lintDebug` passes with no errors. | `domain/src/test`, `data/src/test`, `feature/albums/src/test`, `feature/detail/src/test`, `app/src/test` |
| Dependency injection | Hilt + KSP provides ViewModels, use cases, repository, Room database, API service, and the Hilt graph at compile time. | `data/.../di`, `docs/ARCHITECTURE.md` |
| Library choices | A comparison table explains each choice, the alternatives considered, and the trade-off. | [Libraries and rationale](docs/ARCHITECTURE.md#libraries-and-rationale) |
| Performance | Room queries and mapping run off the main thread; `LazyColumn` uses stable album IDs; Coil sizes and caches images; paging has an explicit growth trigger. | [Performance](docs/ARCHITECTURE.md#performance) |
| Evolution planning | A trigger-based roadmap covers CI, formatting, UI tests, favorites filtering, paging, offline sync, and release hardening. | [Roadmap](docs/ROADMAP.md) |

The **Catalog Source** is `https://leboncoin.github.io/android-technical-test/technical-test.json`.

### Requirements

- Android Studio (latest stable) and Android SDK 36; the project uses `minSdk = 24` and `targetSdk = 35`.
- JDK 17-21. This repository was verified with JDK 21. Gradle 8.11.1 cannot parse the JDK 25 bundled with current Android Studio, so point `JAVA_HOME` at a JDK 21 installation for command-line builds.

### Build and test

PowerShell:

```powershell
$env:JAVA_HOME='C:\path\to\jdk-21'
$env:Path="$env:JAVA_HOME\bin;$env:Path"
.\gradlew.bat :app:assembleDebug
.\gradlew.bat :app:testDebugUnitTest :feature:albums:testDebugUnitTest :feature:detail:testDebugUnitTest :data:testDebugUnitTest :domain:test
.\gradlew.bat :app:assembleRelease
```

macOS/Linux:

```bash
export JAVA_HOME=/path/to/jdk-21
export PATH="$JAVA_HOME/bin:$PATH"
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest :feature:albums:testDebugUnitTest :feature:detail:testDebugUnitTest :data:testDebugUnitTest :domain:test
./gradlew :app:assembleRelease
```

### Architecture

```text
:app ──> :core, :domain, :data, :feature:albums, :feature:detail
:feature:albums ──> :core, :domain
:feature:detail ──> :core, :domain
:data ──> :domain
:core ──> no project modules
:domain ──> no project modules
```

`:domain` is pure Kotlin; `:data` owns Retrofit, Room, mappers, and the repository adapter; features never see DTOs, Room entities, or Retrofit services; `:app` is the composition root. `:data` contains `local/`, `mapper/`, `network/`, `repository/`, and `di/`; `:feature:albums` and `:feature:detail` each contain their state, ViewModel, and `ui/`; the `:app` NavHost hosts the real detail route from `:feature:detail`; `:core` owns the shared favorite toggle, the favorite-error snackbar effect used by both feature screens, and the `AnalyticsTracker` contract (implemented in `:app`, debug-only logging).

### Documentation

- [Architecture, patterns, libraries, and tests](docs/ARCHITECTURE.md)
- [Bug and trap ledger](docs/BUGS.md)
- [Roadmap and evolution triggers](docs/ROADMAP.md)
- [Glossary](GLOSSARY.md)
- [ADR 0001: offline-first Room cache](docs/adr/0001-offline-first-room-cache.md)
- [ADR 0002: six-module architecture](docs/adr/0002-six-module-clean-architecture.md)
