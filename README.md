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

## Implementation

An Android album catalog app built with Kotlin and Jetpack Compose, using the existing Spark design system. The target is offline-first; delivery is tracked in four milestones.

### Delivery status

| Milestone | Scope | Status |
| --- | --- | --- |
| M1 | Six modules, domain contract, Hilt, single-activity navigation, list states, bug fixes, JVM tests | Complete (`00eadcb`) |
| M2 | Room catalog cache, offline-first refresh, stale state, pull-to-refresh | Complete (`b7e9831`, review fixes `07596fd`) |
| M3 | Cache-backed detail, favorites in the list and detail | Next |
| M4 | Analytics, accessibility polish, R8/release hardening, final docs | Planned |

**Working now:** cache-first list that survives restart and works offline, background refresh, stale content after a failed refresh, pull-to-refresh, Loading/Content/Empty/Error states, retry, one launcher, Hilt DI, persisted favorites at the data layer, navigation to a placeholder detail route, and a JVM test suite.

**Not yet:** real detail screen, favorite controls in the list/detail, analytics, and release shrinking.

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
.\gradlew.bat :app:testDebugUnitTest :feature:albums:testDebugUnitTest :data:testDebugUnitTest :domain:test
.\gradlew.bat :app:assembleRelease
```

macOS/Linux:

```bash
export JAVA_HOME=/path/to/jdk-21
export PATH="$JAVA_HOME/bin:$PATH"
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest :feature:albums:testDebugUnitTest :data:testDebugUnitTest :domain:test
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

`:domain` is pure Kotlin; `:data` owns Retrofit, Room, mappers, and the repository adapter; features never see DTOs, Room entities, or Retrofit services; `:app` is the composition root. At M2, `:data` contains `local/`, `mapper/`, `network/`, `repository/`, and `di/`; `:feature:albums` contains the state, ViewModel, and `ui/`; `:feature:detail` is manifest-only and the placeholder route lives in `:app`; `:core` has no production sources yet.

### Documentation

- [Architecture and decision log](docs/ARCHITECTURE.md)
- [Bug and trap ledger](docs/BUGS.md)
- [Roadmap](docs/ROADMAP.md)
- [Glossary](GLOSSARY.md)
- [Specification](docs/issues/album-catalog/spec.md)
- [ADR 0001: offline-first Room cache](docs/adr/0001-offline-first-room-cache.md)
- [ADR 0002: six-module architecture](docs/adr/0002-six-module-clean-architecture.md)
