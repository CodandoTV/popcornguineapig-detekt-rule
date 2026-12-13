package com.github.codandotv.popcorngpdetekt.data

import com.github.codandotv.popcorngpdetekt.domain.PopcornGuineapigDetektRuleRepository
import com.github.codandotv.popcorngpdetekt.domain.models.DependencyRulesConfig
import kotlinx.serialization.json.Json
import java.io.File

internal class PopcornGuineapigDetektRuleRepositoryImpl : PopcornGuineapigDetektRuleRepository {
    private val json = Json { prettyPrint = true }

    override fun load(filePath: String): DependencyRulesConfig {
        val configFile = File(filePath)
        if (!configFile.isFile) {
            error(missingFileMessage(configuredPath = filePath, configFile = configFile))
        }

        val dependencyRulesConfig = json.decodeFromString<DependencyRulesConfig>(
            configFile.readText()
        )
        return dependencyRulesConfig
    }

    private fun missingFileMessage(configuredPath: String, configFile: File): String {
        val workingDirectory = System.getProperty("user.dir") ?: "<unknown>"
        return """
            |Something went wrong. Popcornguineapig configuration file was not found or is not a regular file.
            |
            |Configured path: $configuredPath
            |Resolved absolute path: ${configFile.absolutePath}
            |Working directory: $workingDirectory
            |
            |Relative paths are resolved against the working directory of the detekt process.
            |Prefer an absolute path so the result does not depend on how detekt is launched.
        """.trimMargin()
    }
}
