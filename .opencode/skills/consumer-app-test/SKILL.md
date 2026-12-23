---
name: consumer-app-test
description: Use when the user wants to run integration tests by publishing the library to Maven Local and testing all rules against an external consumer project (e.g., ../MovieDB-App).
license: MIT
compatibility: opencode
metadata:
  audience: maintainers
  workflow: verification
---

# consumer-app-test

## What I do

Publish `popcornguineapig-detekt-rule` to Maven Local (`~/.m2/repository`) and run an end-to-end integration test in a consumer Gradle project (passed by the user, e.g., `../MovieDB-App`) covering all three architectural rule types:
- `dependenciesAllowed: false`
- `forbiddenDependencies`
- `exclusiveDependencies`

## When to use me

Use when the user asks to test local changes against a consumer app, run integration tests with Maven Local, or verify all rules end-to-end in a real project.

## Steps

1. **Read the current version** from `popcornguineapig-detekt-rule/version.properties` (`VERSION=<version>`).

2. **Publish to Maven Local** from the repository root:
   ```bash
   ./gradlew :popcornguineapig-detekt-rule:publishToMavenLocal
   ```
   Verify the build succeeds before touching the consumer project.

3. **Resolve the consumer project path**:
   - Use the path provided by the user (e.g., `../MovieDB-App`).
   - If no path was provided, ask the user for the target project path before proceeding.

4. **Inspect and wire the consumer project**:
   - Check `settings.gradle.kts` (or `build.gradle.kts`) in the consumer project to ensure `mavenLocal()` is included in `repositories` (inside `dependencyResolutionManagement` / `pluginManagement` / `repositories`).
   - Check `detekt` plugin configuration (`build.gradle.kts` / `gradle/libs.versions.toml`) to ensure it depends on `io.github.codandotv:popcornguineapig-detekt-rule:<VERSION>`.
   - Check `detekt.yml` to ensure `popcorn_guineapig_rules` and `ArchitectureRulesRule` are active with `config` pointing to the JSON rules file (e.g., `config: "config/detekt/popcorngp-config.json"`).
   - If any of these are missing or point to an older version, record the original state and temporarily update them for the test run.

5. **Run the basic scenario testing all three rule types**:
   Inspect the consumer project's package structure (base package and layer directories) and ensure a test JSON configuration covers all three rule types, adapting `packagePrefix` and `filePattern` regexes to the consumer project:
   ```json
   {
     "packagePrefix": "<consumer.base.package>",
     "debug": true,
     "rules": [
       {
         "filePattern": "^.*/domain/models/.+\\.kt$",
         "dependenciesAllowed": false
       },
       {
         "filePattern": "^.*/domain/.+\\.kt$",
         "forbiddenDependencies": ["^.*\\.data\\..*$"]
       },
       {
         "filePattern": "^.*/presentation/.+\\.kt$",
         "exclusiveDependencies": ["^.*\\.domain\\..*$"]
       }
     ]
   }
   ```
   Execute both checks in the consumer project:
   - **Pass check**: Run `./gradlew detekt --refresh-dependencies` and verify the plugin loads (`debug: true` logs rule evaluation) and clean files pass without unexpected plugin errors.
   - **Violation check (all 3 rules)**: Temporarily introduce (or verify existing) one violating internal import per rule (`dependenciesAllowed: false`, `forbiddenDependencies`, and `exclusiveDependencies`), run `./gradlew detekt --refresh-dependencies`, and confirm `ArchitectureRulesRule` reports all 3 violations.

6. **Restore the consumer project**:
   - Revert all temporary edits made to the consumer project (`git checkout -- ...` and remove any temporary config files created for the test) so the consumer project's working tree is clean.

7. **Report results**:
   - Summarize the published version, the consumer project path, and the pass/violation result for each of the 3 rule types (`dependenciesAllowed`, `forbiddenDependencies`, `exclusiveDependencies`).
