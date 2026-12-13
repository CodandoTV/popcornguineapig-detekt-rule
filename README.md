[![Maven Central Version](https://img.shields.io/maven-central/v/io.github.codandotv/popcornguineapig-detekt-rule)](https://central.sonatype.com/artifact/io.github.codandotv/popcornguineapig-detekt-rule)

![Logo do CodandoTV](img/codandotv.png)

# Welcome! 👋

Welcome to the **popcornguineapig-detekt-rule**! A CodandoTV library : )

<img height="150px" width="100px" src="img/popcorngp-logo.webp" />

Custom [detekt](https://detekt.dev/) plugin from that adds code-level static analysis rules to enforce architectural boundaries in Kotlin projects.

## Minimum Requirements

| Dependency | Version |
|---|---|
| Kotlin | 2.2.0+ |
| JVM | 11+ |
| detekt | 1.23.8+ |
| Gradle | 9.0+ |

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
      "filePattern": "^.*/domain/model/.+\\.kt$",
      "exclusiveDependencies": [
        ".*\\.domain.model\\..+"
      ]
    },
    {
      "filePattern": "^.*/.+Controller\\.kt$",
      "dependenciesAllowed": false
    }
  ]
}
```

### 3. Reference the configuration from `detekt.yml`

```yaml
popcorn_guineapig_rules:
    config: "/absolute/path/to/config/detekt/popcorngp-config.json"
```

The `config` value is used verbatim as a filesystem path:

- an **absolute** path is used as is — prefer this, because it does not depend on how detekt is
  launched;
- a **relative** path (e.g. `config/detekt/popcorngp-config.json`) is resolved against the working
  directory of the process that runs detekt. That directory varies between the Gradle task, the IDE
  and the `detekt` CLI, and is not guaranteed to be the project root.

`detekt.yml` is plain YAML, so Gradle expressions such as `$rootDir` or `layout.projectDirectory` are
**not** expanded there. Use an absolute path, or start detekt from the directory the relative path is
based on.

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
| `filePattern` | `String` | Yes | Regex pattern matching the file paths this rule applies to. |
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
      "filePattern": "^.*/domain/.+\\.kt$",
      "exclusiveDependencies": [
        ".*\\.domain\\..+"
      ]
    },
    {
      "filePattern": "^.*/data/.+\\.kt$",
      "forbiddenDependencies": [
        ".*\\.presentation\\..+"
      ]
    },
    {
      "filePattern": "^.*/presentation/.+\\.kt$",
      "dependenciesAllowed": false
    }
  ]
}
```
