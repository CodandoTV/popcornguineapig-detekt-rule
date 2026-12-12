import java.util.Properties
import kotlin.apply

plugins {
    alias(libs.plugins.jetbrains.kotlin.jvm)
    alias(libs.plugins.vanniktech.maven.publish)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.kover)
}

repositories {
    mavenCentral()
}

val versionPropertiesFile = file("../popcornguineapig-detekt-rule/version.properties")
val versionProperties = Properties().apply {
    load(versionPropertiesFile.inputStream())
}

val versionPublish = versionProperties.getProperty("VERSION")

mavenPublishing {
    publishToMavenCentral()
    signAllPublications()

    coordinates(
        project.property("GROUP_ID") as String,
        project.property("ARTIFACT_ID") as String,
        versionPublish
    )

    pom {
        name.set(project.property("ARTIFACT_ID") as String)
        description.set(project.property("ARTIFACT_ID") as String)
        inceptionYear.set("2024")
        url.set(project.property("POM_URL") as String)

        licenses {
            license {
                name.set(project.property("POM_LICENSE_NAME") as String)
                url.set(project.property("POM_LICENSE_URL") as String)
            }
        }
        scm {
            connection.set("scm:git@github.com:CodandoTV/popcorn-guineapig.git")
            url.set("https://github.com/CodandoTV/popcorn-guineapig.git")
        }
        developers {
            developer {
                id.set(project.property("POM_DEVELOPER_ID") as String)
                name.set(project.property("POM_DEVELOPER_NAME") as String)
                email.set(project.property("POM_DEVELOPER_EMAIL") as String)
            }
        }
    }
}

kotlin {
    explicitApi()
    compilerOptions {
        // detekt 1.23.8 runs on Kotlin 2.0.21; do not emit calls into 2.1/2.2 stdlib APIs.
        languageVersion.set(org.jetbrains.kotlin.gradle.dsl.KotlinVersion.KOTLIN_2_0)
        apiVersion.set(org.jetbrains.kotlin.gradle.dsl.KotlinVersion.KOTLIN_2_0)
    }
}

dependencies {
    compileOnly(libs.detekt.api)
    // Provided at runtime by detekt's own Kotlin runtime; never published.
    compileOnly(libs.kotlin.stdlib)
    // The serialization runtime must not drag a newer kotlin-stdlib onto detekt's classpath.
    implementation(libs.kotlinx.serialization.json) {
        exclude(group = "org.jetbrains.kotlin", module = "kotlin-stdlib")
    }
    testImplementation(libs.detekt.test)
    testImplementation(libs.kotlin.test)
    testImplementation(libs.kotlin.stdlib)
}

val verifyPublishedMetadata by tasks.registering {
    group = "verification"
    description = "Fails when kotlin-stdlib would leak onto detekt's runtime classpath."
    dependsOn("generatePomFileForMavenPublication")
    val runtimeClasspath = configurations.runtimeClasspath
    val pomFile = layout.buildDirectory.file("publications/maven/pom-default.xml")
    doLast {
        val leakedArtifacts = runtimeClasspath.get().resolvedConfiguration.resolvedArtifacts
            .map { it.moduleVersion.id }
            .filter { it.group == "org.jetbrains.kotlin" && it.name == "kotlin-stdlib" }
        check(leakedArtifacts.isEmpty()) {
            "kotlin-stdlib must be provided by detekt, but it resolves on the plugin's " +
                "runtime classpath: ${leakedArtifacts.joinToString()}"
        }

        val dependencies = javax.xml.parsers.DocumentBuilderFactory.newInstance()
            .newDocumentBuilder()
            .parse(pomFile.get().asFile)
            .getElementsByTagName("dependency")
        for (index in 0 until dependencies.length) {
            val dependency = dependencies.item(index) as org.w3c.dom.Element
            val artifactId = (0 until dependency.childNodes.length)
                .map { dependency.childNodes.item(it) }
                .filterIsInstance<org.w3c.dom.Element>()
                .firstOrNull { it.tagName == "artifactId" }
                ?.textContent
            check(artifactId != "kotlin-stdlib") {
                "The published POM must not declare kotlin-stdlib as a dependency"
            }
        }
        println("OK: runtime classpath and published POM do not leak kotlin-stdlib.")
    }
}

tasks.koverHtmlReport {
    dependsOn("test") // Ensure tests are run before generating the report
}
