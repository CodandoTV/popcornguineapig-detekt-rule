---
name: minimum-requirements
description: Use when the user wants to verify or update the minimum dependency requirements in README.md — Kotlin, JVM, detekt, and Gradle versions.
license: MIT
compatibility: opencode
metadata:
  audience: maintainers
  workflow: release
---

# minimum-requirements

## What I do

Derive this library's minimum dependency requirements from the build files and keep the `README.md` section in sync.

## When to use me

Use when the user asks to check or update minimum requirements, or after a dependency or version bump.

1. Read the submodule `build.gradle.kts` at `popcornguineapig-detekt-rule/build.gradle.kts` to identify all declared dependencies:
   - `compileOnly(libs.detekt.api)` → maps to detekt API version from `gradle/libs.versions.toml`
   - `implementation(libs.kotlinx.serialization.json)` → maps to kotlinx-serialization-json version
   - `testImplementation` deps (not required for users, can be noted as test-only)

2. Read `gradle/libs.versions.toml` to resolve actual version numbers for all dependency references.

3. Derive the minimum requirements split into **To use the plugin** and **To build from source**:
   - **To use the plugin**:
     - **JVM** ≥ the target JVM bytecode version (`jvmTarget` / `targetCompatibility`) from the submodule's build config
     - **detekt** ≥ `1.23.8` (`compileOnly` dep; detekt bundles its own Kotlin runtime)
   - **To build from source**:
     - **JDK** matching `jvmToolchain(...)` in the submodule's build config
     - **Gradle** ≥ the wrapper version from `gradle/wrapper/gradle-wrapper.properties`
     - **Kotlin** from `gradle/libs.versions.toml` (managed by Gradle)

4. Find the current version from `popcornguineapig-detekt-rule/version.properties`.

5. Check the current `README.md` — does it already have a "Minimum Requirements" section? If yes, update it with any new findings; if no, append the section before the existing "Setup" section (or at the end if no Setup section exists).

6. The Minimum Requirements section should look like:

   ```markdown
   ## Minimum Requirements

   ### To use the plugin

   | Dependency | Version |
   |---|---|
   | JVM | 11+ |
   | detekt | 1.23.8+ |

   ### To build from source

   | Dependency | Version |
   |---|---|
   | JDK | 21 |
   | Gradle | 9.0+ (included via `./gradlew`) |
   | Kotlin | 2.2.0 (managed by Gradle) |
   ```

   Adjust values based on the actual findings from the version catalog and build files.
