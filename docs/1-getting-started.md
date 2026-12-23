# Getting started 🚀

## 1. Define rules

Create your configuration file anywhere in your project and point the
`popcorn_guineapig_rules.config` property in `detekt.yml` at it:

```yaml
popcorn_guineapig_rules:
  config: "config/detekt/popcorngp-config.json"
```

`ArchitectureRulesRule` is **active by default** once `popcorn_guineapig_rules.config` is set, and honors standard detekt rule options (`active`, `excludes`, `includes`):

```yaml
popcorn_guineapig_rules:
  config: "config/detekt/popcorngp-config.json"
  ArchitectureRulesRule:
    active: true
    excludes:
      - "**/test/**"
```

The value is used verbatim as a filesystem path:

- a **relative** path (e.g. `config/detekt/popcorngp-config.json`) is portable across machines and
  CI, so it fits a committed `detekt.yml`. It is resolved against the working directory of the
  process that runs detekt — which varies between the Gradle task, the IDE and the `detekt` CLI and
  is not guaranteed to be the project root — so anchor it to the directory detekt is launched from;
- an **absolute** path (e.g. `/absolute/path/to/config/detekt/popcorngp-config.json`) is used as is
  and does not depend on how detekt is launched, but it is machine-specific and not portable — keep
  it out of a committed `detekt.yml` (use it only in local or generated configs).

`detekt.yml` is plain YAML, so Gradle expressions such as `$rootDir` are not expanded there (unlike
`config.setFrom("$rootDir/config/detekt/detekt.yml")` in `build.gradle.kts` under
[Option 1: Gradle integration](#option-1-gradle-integration), which Gradle evaluates). If the file
is missing, the plugin reports the configured path, the resolved absolute path and the working
directory.

```json
{
  "packagePrefix": "com.gabrielbmoro.moviedb",
  "rules": [
    {
      "filePattern": ".*\\.domain\\.model\\..+\\.kt$",
      "exclusiveDependencies": [
        ".*\\.domain\\.model\\..*"
      ]
    },
    {
      "filePattern": ".*\\..+Controller\\.kt$",
      "dependenciesAllowed": false
    }
  ]
}
```

In this first rule, I am defining that any file located under the `domain/model` package may only
depend on other classes within the same `domain/model` package. This ensures that domain models
remain isolated and do not introduce dependencies on other layers or modules of the application.

In the second rule, I am telling Popcorngp that any class whose name ends with `*Controller.kt` must
not
have dependencies on other internal project classes. This helps ensure that controllers remain
isolated and do not become tightly coupled to other parts of the codebase.

## 2. Installing Popcorngp in your project

This custom Detekt plugin can be used in two different ways, depending on how you run Detekt in your
project.

### Option 1: Gradle integration

If your project uses the Detekt Gradle plugin, you can add this plugin as a `detektPlugins`
dependency. Once configured, the custom rules will automatically be loaded and executed whenever
Detekt runs as part of your Gradle build.

```kotlin
plugins {
    id("io.gitlab.arturbosch.detekt")
}

detekt {
    buildUponDefaultConfig = true

    config.setFrom(
        "$rootDir/config/detekt/detekt.yml"
    )
}

dependencies {
    detektPlugins("io.github.codandotv:popcornguineapig-detekt-rule:<version>")
}
```

This approach is recommended for most Kotlin projects because it integrates seamlessly with your
existing build process and CI/CD pipelines.

### Option 2: Detekt CLI

If you use Detekt through the command-line interface, you can load the plugin by providing the
generated JAR file using the --plugins option.

This approach is useful when running Detekt outside of Gradle or when integrating Detekt into custom
tooling and scripts.

Example:

```shell
detekt \
  --input src \
  --config detekt.yml \
  --plugins popcornguineapig-detekt-rule.jar
```

In both cases, the plugin will discover and execute your custom architectural rules, reporting any
violations according to the configuration defined in your Detekt settings.

--

Any problems you are facing, any suggestions you want to add, please feel free
to [reach us out](mailto:gabrielbronzattimoro.es@gmail.com).