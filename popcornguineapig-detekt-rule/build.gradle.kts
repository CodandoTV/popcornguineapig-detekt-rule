import java.io.DataInputStream
import java.util.Properties
import java.util.zip.ZipFile
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.KotlinVersion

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
    if (project.hasProperty("signingInMemoryKey") || project.hasProperty("signing.keyId")) {
        signAllPublications()
    }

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

java {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
}

tasks.withType<JavaCompile>().configureEach {
    options.release.set(11)
}

kotlin {
    explicitApi()
    jvmToolchain(21)
    compilerOptions {
        // detekt 1.23.8 runs on Kotlin 2.0.21; do not emit calls into 2.1/2.2 stdlib APIs.
        languageVersion.set(KotlinVersion.KOTLIN_2_0)
        apiVersion.set(KotlinVersion.KOTLIN_2_0)
        // Emit JVM 11 bytecode (major version 55) and restrict JDK APIs to Java 11.
        jvmTarget.set(JvmTarget.JVM_11)
        freeCompilerArgs.add("-Xjdk-release=11")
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
    description = "Fails when kotlin-stdlib leaks onto the runtime classpath or module.json targets the wrong JVM version."
    dependsOn("generatePomFileForMavenPublication", "generateMetadataFileForMavenPublication")
    val runtimeClasspath = configurations.runtimeClasspath
    val pomFile = layout.buildDirectory.file("publications/maven/pom-default.xml")
    val moduleMetadataFile = layout.buildDirectory.file("publications/maven/module.json")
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

        val moduleMetadata = groovy.json.JsonSlurper().parse(moduleMetadataFile.get().asFile) as Map<*, *>
        val variants = (moduleMetadata["variants"] as List<*>).filterIsInstance<Map<*, *>>()
        for (variantName in listOf("apiElements", "runtimeElements")) {
            val variant = variants.firstOrNull { it["name"] == variantName }
            checkNotNull(variant) {
                "Published module.json is missing variant $variantName"
            }
            val attributes = variant["attributes"] as Map<*, *>
            val jvmVersion = (attributes["org.gradle.jvm.version"] as? Number)?.toInt()
            check(jvmVersion == 11) {
                "Published module.json variant $variantName declares org.gradle.jvm.version=$jvmVersion, expected 11"
            }
        }
        println("OK: runtime classpath, published POM, and module.json (JVM 11) are valid.")
    }
}

val verifyBytecodeVersion by tasks.registering {
    group = "verification"
    description = "Fails unless all classes in the plugin JAR target JVM 11 bytecode (major version 55)."
    val jarFile = tasks.jar.flatMap { it.archiveFile }
    dependsOn(tasks.jar)
    doLast {
        val expectedMajorVersion = 55 // Java 11
        val expectedEntry = "com/github/codandotv/popcorngpdetekt/presentation/rules/ArchitectureRulesRule.class"
        val mismatchedClasses = mutableListOf<String>()
        var foundExpectedEntry = false

        ZipFile(jarFile.get().asFile).use { zip ->
            val classEntries = zip.entries().asSequence()
                .filter { !it.isDirectory && it.name.endsWith(".class") }
                .toList()
            check(classEntries.isNotEmpty()) {
                "No .class files found in ${jarFile.get().asFile}"
            }
            for (entry in classEntries) {
                if (entry.name == expectedEntry) {
                    foundExpectedEntry = true
                }
                DataInputStream(zip.getInputStream(entry)).use { input ->
                    val magic = input.readInt()
                    check(magic == 0xCAFEBABE.toInt()) {
                        "Invalid class file header in ${entry.name}: 0x${magic.toUInt().toString(16)}"
                    }
                    input.readUnsignedShort() // minor version
                    val majorVersion = input.readUnsignedShort()
                    if (majorVersion != expectedMajorVersion) {
                        mismatchedClasses += "${entry.name} (major=$majorVersion)"
                    }
                }
            }
        }

        check(foundExpectedEntry) {
            "Expected class $expectedEntry was not found in ${jarFile.get().asFile}"
        }
        check(mismatchedClasses.isEmpty()) {
            "Expected JVM 11 bytecode (major version $expectedMajorVersion), but found:\n" +
                mismatchedClasses.joinToString("\n") { " - $it" }
        }
        println("OK: all classes in ${jarFile.get().asFile.name} target JVM 11 bytecode (major version $expectedMajorVersion).")
    }
}

tasks.koverHtmlReport {
    dependsOn("test") // Ensure tests are run before generating the report
}
