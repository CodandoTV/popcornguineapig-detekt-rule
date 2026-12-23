[![Maven Central Version](https://img.shields.io/maven-central/v/io.github.codandotv/popcornguineapig-detekt-rule)](https://central.sonatype.com/artifact/io.github.codandotv/popcornguineapig-detekt-rule)

![Logo do CodandoTV](img/codandotv.png)

# Welcome! 👋

Welcome to the **popcornguineapig-detekt-rule**! A CodandoTV library : )

<img height="150px" width="100px" src="img/popcorngp-logo.webp" />

Custom [detekt](https://detekt.dev/) plugin from that adds code-level static analysis rules to enforce architectural boundaries in Kotlin projects.

## Minimum Requirements

### To use the plugin

| Dependency | Version |
|---|---|
| JVM | 11+ |
| detekt | 1.23.8+ |

> The plugin targets JVM 11 bytecode and Kotlin 2.0 language/API compatibility to match detekt 1.23.8's bundled Kotlin runtime. It works with both the Detekt Gradle plugin and the Detekt CLI.

### To build from source

| Dependency | Version |
|---|---|
| JDK | 21 |
| Gradle | 9.0+ (included via `./gradlew`) |
| Kotlin | 2.2.0 (managed by Gradle) |

## 🚀 Setup

### 1. Add the dependency

```kotlin
// build.gradle.kts
detektPlugins("io.github.codandotv:popcornguineapig-detekt-rule:<version>")
```

### 2. Create the JSON configuration file

Store the JSON file anywhere your build can reach it; only the `config` path in `detekt.yml` decides
where the plugin looks (see the next step).

```json
{
  "packagePrefix": "com.gabrielbmoro.moviedb",
  "debug": true,
  "rules": [
    {
      "filePattern": ".*\\.domain\\.model\\..+\\.kt$",
      "exclusiveDependencies": [
        ".*\\.domain\\.model\\..+"
      ]
    },
    {
      "filePattern": ".*\\..+Controller\\.kt$",
      "dependenciesAllowed": false
    }
  ]
}
```

### 3. Reference the configuration from `detekt.yml`

```yaml
popcorn_guineapig_rules:
    config: "config/detekt/popcorngp-config.json"
```

`ArchitectureRulesRule` is **active by default** once `popcorn_guineapig_rules.config` is set. You can also configure standard detekt rule options (`active`, `excludes`, `includes`) under `ArchitectureRulesRule`:

```yaml
popcorn_guineapig_rules:
    config: "config/detekt/popcorngp-config.json"
    ArchitectureRulesRule:
        active: true
        excludes:
            - "**/test/**"
```

The `config` value is used verbatim as a filesystem path:

- a **relative** path (e.g. `config/detekt/popcorngp-config.json`) is portable across machines and
  CI, so it fits a committed `detekt.yml`. It is resolved against the working directory of the
  process that runs detekt — which varies between the Gradle task, the IDE and the `detekt` CLI and
  is not guaranteed to be the project root — so anchor it to the directory detekt is launched from;
- an **absolute** path (e.g. `/absolute/path/to/config/detekt/popcorngp-config.json`) is used as is
  and does not depend on how detekt is launched, but it is machine-specific and not portable — keep
  it out of a committed `detekt.yml` (use it only in local or generated configs).

`detekt.yml` is plain YAML, so Gradle expressions such as `$rootDir` or `layout.projectDirectory` are
**not** expanded there. Start detekt from the directory a relative path is anchored to, or use an
absolute path in a local/uncommitted config.

If the file is missing, the plugin fails with an error that names the configured path, the resolved
absolute path and the working directory, so you can see which file it tried to read.

## Configuration Reference

| Field | Type | Required | Description |
|-------|------|----------|-------------|
| `packagePrefix` | `String` | Yes | The base package of your project (e.g., `com.example.app`). Only imports starting with this prefix are considered internal. |
| `debug` | `Boolean` | No | When `true`, enables debug logging. Defaults to `false`. |
| `rules` | `Array` | Yes | List of architecture rule definitions. |

### Rule Definition

| Field | Type | Required | Description |
|-------|------|----------|-------------|
| `filePattern` | `String` | Yes | Regex pattern matching the **fully qualified file name** (`<package>.<FileName>.kt`, e.g., `com.example.domain.Movie.kt`) this rule applies to. |
| `dependenciesAllowed` | `Boolean?` | No | When set to `false`, the matched file is **not allowed to have any internal imports**. |
| `exclusiveDependencies` | `String[]` | No | List of regex patterns matched against **fully qualified import paths** (e.g., `com.example.domain.SomeClass`). The file may **only** depend on imports matching at least one of these patterns. |
| `forbiddenDependencies` | `String[]` | No | List of regex patterns matched against **fully qualified import paths** (e.g., `com.example.domain.SomeClass`). The file **must not** depend on imports matching any of these patterns. |

### Evaluation Order

For a file matching `filePattern`, the checks are evaluated in the following order. Only the **first matching condition** is applied:

1. **`dependenciesAllowed`** — if `false`, any internal import is a violation.
2. **`forbiddenDependencies`** — if non-empty, any import matching a forbidden pattern is a violation.
3. **`exclusiveDependencies`** — if non-empty, any import that does **not** match an exclusive pattern is a violation.

## Example: Clean Architecture Enforcement

```json
{
  "packagePrefix": "com.example.app",
  "rules": [
    {
      "filePattern": ".*\\.domain\\..+\\.kt$",
      "exclusiveDependencies": [
        ".*\\.domain\\..+"
      ]
    },
    {
      "filePattern": ".*\\.data\\..+\\.kt$",
      "forbiddenDependencies": [
        ".*\\.presentation\\..+"
      ]
    },
    {
      "filePattern": ".*\\.presentation\\..+\\.kt$",
      "dependenciesAllowed": false
    }
  ]
}
```
