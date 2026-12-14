package com.github.codandotv.popcorngpdetekt.data

import com.github.codandotv.popcorngpdetekt.domain.models.DependencyRulesConfig
import com.github.codandotv.popcorngpdetekt.domain.models.RuleConfig
import java.io.File
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class PopcornGuineapigDetektRuleRepositoryImplTest {

    private val repository = PopcornGuineapigDetektRuleRepositoryImpl()
    private val tempDirectory: File = Files.createTempDirectory("popcorngp-config-test").toFile()

    @AfterTest
    fun tearDown() {
        tempDirectory.deleteRecursively()
    }

    @Test
    fun `given an existing config file when loading then returns the parsed configuration`() {
        val configFile = File(tempDirectory, "popcorngp-config.json")
        configFile.writeText(
            """
            {
              "packagePrefix": "com.example",
              "debug": true,
              "rules": [
                {
                  "filePattern": "^.*/domain/.+\\.kt$",
                  "dependenciesAllowed": false
                }
              ]
            }
            """.trimIndent()
        )

        val config = repository.load(configFile.absolutePath)

        assertEquals(
            DependencyRulesConfig(
                packagePrefix = "com.example",
                rules = listOf(
                    RuleConfig(
                        filePattern = "^.*/domain/.+\\.kt$",
                        dependenciesAllowed = false,
                    )
                ),
                debug = true,
            ),
            config
        )
    }

    @Test
    fun `given a missing config file when loading then the error names the configured, resolved and working directories`() {
        val configuredPath = "build/popcorngp-config-does-not-exist.json"

        val error = assertFailsWith<IllegalStateException> {
            repository.load(configuredPath)
        }

        val workingDirectory = assertNotNull(System.getProperty("user.dir"))
        val message = error.message.orEmpty()
        assertTrue(message.contains("not found or is not a regular file"), message)
        assertTrue(message.contains("Configured path: $configuredPath"), message)
        assertTrue(message.contains("Resolved absolute path: ${File(configuredPath).absolutePath}"), message)
        assertTrue(message.contains("Working directory: $workingDirectory"), message)
    }

    @Test
    fun `given a directory path when loading then the error names the resolved path`() {
        val directoryPath = File(tempDirectory, "config").apply { mkdirs() }.path

        val error = assertFailsWith<IllegalStateException> {
            repository.load(directoryPath)
        }

        val message = error.message.orEmpty()
        assertTrue(message.contains("not found or is not a regular file"), message)
        assertTrue(message.contains("Configured path: $directoryPath"), message)
        assertTrue(message.contains("Resolved absolute path: ${File(directoryPath).absolutePath}"), message)
    }
}
