package com.github.codandotv.popcorngpdetekt.presentation.rules

import com.github.codandotv.popcorngpdetekt.presentation.PopcornRuleSetProvider
import io.github.detekt.test.utils.compileContentForTest
import io.gitlab.arturbosch.detekt.rules.KotlinCoreEnvironmentTest
import io.gitlab.arturbosch.detekt.test.lint
import io.gitlab.arturbosch.detekt.test.yamlConfigFromContent
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.writeText
import com.github.codandotv.popcorngpdetekt.domain.models.DependencyRulesConfig
import com.github.codandotv.popcorngpdetekt.domain.models.RuleConfig
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@KotlinCoreEnvironmentTest
class ArchitectureRulesRuleTest {

    private val violatingCode = """
        package com.example.app.domain.model

        import com.example.app.data.UserRepository

        class User
    """.trimIndent()

    private fun writeRulesConfig(): Path {
        val tempDir = Files.createTempDirectory("popcorngp-test").apply {
            toFile().deleteOnExit()
        }
        val configFile = tempDir.resolve("popcorngp-config.json")
        configFile.toFile().deleteOnExit()
        configFile.writeText(
            """
            {
              "packagePrefix": "com.example.app",
              "rules": [
                {
                  "filePattern": ".*\\.domain\\.model\\..+\\.kt$",
                  "exclusiveDependencies": [
                    ".*\\.domain\\.model\\..*"
                  ]
                }
              ]
            }
            """.trimIndent()
        )
        return configFile
    }

    @Test
    fun `lint reports violation when active key is absent in detekt config`() {
        val rulesConfig = writeRulesConfig()
        val detektConfig = yamlConfigFromContent(
            """
            popcorn_guineapig_rules:
              config: "$rulesConfig"
            """.trimIndent()
        ).subConfig("popcorn_guineapig_rules")

        val rule = PopcornRuleSetProvider().instance(detektConfig).rules.single() as ArchitectureRulesRule
        val ktFile = compileContentForTest(violatingCode, filename = "domain/model/User.kt")

        val findings = rule.lint(ktFile)

        assertEquals(1, findings.size)
    }

    @Test
    fun `lint reports no findings when ArchitectureRulesRule active is false`() {
        val rulesConfig = writeRulesConfig()
        val detektConfig = yamlConfigFromContent(
            """
            popcorn_guineapig_rules:
              config: "$rulesConfig"
              ArchitectureRulesRule:
                active: false
            """.trimIndent()
        ).subConfig("popcorn_guineapig_rules")

        val rule = PopcornRuleSetProvider().instance(detektConfig).rules.single() as ArchitectureRulesRule
        val ktFile = compileContentForTest(violatingCode, filename = "domain/model/User.kt")

        val findings = rule.lint(ktFile)

        assertEquals(0, findings.size)
    }

    @Test
    fun `lint reports violation when ArchitectureRulesRule active is true`() {
        val rulesConfig = writeRulesConfig()
        val detektConfig = yamlConfigFromContent(
            """
            popcorn_guineapig_rules:
              config: "$rulesConfig"
              ArchitectureRulesRule:
                active: true
            """.trimIndent()
        ).subConfig("popcorn_guineapig_rules")

        val rule = PopcornRuleSetProvider().instance(detektConfig).rules.single() as ArchitectureRulesRule
        val ktFile = compileContentForTest(violatingCode, filename = "domain/model/User.kt")

        val findings = rule.lint(ktFile)

        assertEquals(1, findings.size)
    }

    @Test
    fun `given qualified name filePattern when file imports forbidden dependency then reports violation`() {
        val config = DependencyRulesConfig(
            packagePrefix = "com.example",
            rules = listOf(
                RuleConfig(
                    filePattern = ".*\\.domain\\..+\\.kt$",
                    forbiddenDependencies = listOf(".*\\.data\\..+"),
                )
            ),
        )
        val ktFile = compileContentForTest(
            content = """
                package com.example.domain

                import com.example.data.Repository

                class UseCase
            """.trimIndent(),
            filename = "UseCase.kt",
        )

        val findings = ArchitectureRulesRule(config).lint(ktFile)

        assertEquals(1, findings.size)
    }

    @Test
    fun `lint skips files matching excludes and still reports other files`() {
        val rulesConfig = writeRulesConfig()
        val detektConfig = yamlConfigFromContent(
            """
            popcorn_guineapig_rules:
              config: "$rulesConfig"
              ArchitectureRulesRule:
                excludes:
                  - "ignored/**"
            """.trimIndent()
        ).subConfig("popcorn_guineapig_rules")

        val rule = PopcornRuleSetProvider().instance(detektConfig).rules.single() as ArchitectureRulesRule
        val excludedFile = compileContentForTest(violatingCode, filename = "ignored/domain/model/User.kt")
        val includedFile = compileContentForTest(violatingCode, filename = "domain/model/User.kt")

        assertEquals(0, rule.lint(excludedFile).size)
        assertEquals(1, rule.lint(includedFile).size)
    }

    @Test
    fun `lint only checks files matching includes`() {
        val rulesConfig = writeRulesConfig()
        val detektConfig = yamlConfigFromContent(
            """
            popcorn_guineapig_rules:
              config: "$rulesConfig"
              ArchitectureRulesRule:
                includes:
                  - "included/**"
            """.trimIndent()
        ).subConfig("popcorn_guineapig_rules")

        val rule = PopcornRuleSetProvider().instance(detektConfig).rules.single() as ArchitectureRulesRule
        val includedFile = compileContentForTest(violatingCode, filename = "included/domain/model/User.kt")
        val otherFile = compileContentForTest(violatingCode, filename = "domain/model/User.kt")

        assertEquals(1, rule.lint(includedFile).size)
        assertEquals(0, rule.lint(otherFile).size)
    }

    @Test
    fun `given path-style filePattern when file has forbidden dependency then does not match qualified name`() {
        val config = DependencyRulesConfig(
            packagePrefix = "com.example",
            rules = listOf(
                RuleConfig(
                    filePattern = "^.*/domain/.+\\.kt$",
                    forbiddenDependencies = listOf(".*\\.data\\..+"),
                )
            ),
        )
        val ktFile = compileContentForTest(
            content = """
                package com.example.domain

                import com.example.data.Repository

                class UseCase
            """.trimIndent(),
            filename = "UseCase.kt",
        )

        val findings = ArchitectureRulesRule(config).lint(ktFile)

        assertEquals(0, findings.size)
    }

    @Test
    fun `given zero matching rules when file has imports then reports no findings`() {
        val config = DependencyRulesConfig(
            packagePrefix = "com.example",
            rules = listOf(
                RuleConfig(
                    filePattern = ".*\\.domain\\..+\\.kt$",
                    dependenciesAllowed = false,
                )
            ),
        )
        val ktFile = compileContentForTest(
            content = """
                package com.example.presentation

                import com.example.domain.GetMoviesUseCase

                class MoviesViewModel
            """.trimIndent(),
            filename = "MoviesViewModel.kt",
        )

        val findings = ArchitectureRulesRule(config).lint(ktFile)

        assertEquals(0, findings.size)
    }

    @Test
    fun `given two overlapping matching rules when file violates both then reports each rule once`() {
        val config = DependencyRulesConfig(
            packagePrefix = "com.example",
            rules = listOf(
                RuleConfig(
                    filePattern = ".*\\.domain\\..+",
                    forbiddenDependencies = listOf(".*\\.data\\..+"),
                ),
                RuleConfig(
                    filePattern = ".*UseCase\\.kt",
                    forbiddenDependencies = listOf(".*\\.network\\..+"),
                ),
            ),
        )
        val ktFile = compileContentForTest(
            content = """
                package com.example.domain.usecase

                import com.example.data.Repository
                import com.example.network.Api

                class GetMoviesUseCase
            """.trimIndent(),
            filename = "GetMoviesUseCase.kt",
        )

        val findings = ArchitectureRulesRule(config).lint(ktFile)

        assertEquals(2, findings.size)
        assertTrue(findings[0].message.contains("com.example.data.Repository"))
        assertFalse(findings[0].message.contains("com.example.network.Api"))
        assertTrue(findings[1].message.contains("com.example.network.Api"))
        assertFalse(findings[1].message.contains("com.example.data.Repository"))
    }

    @Test
    fun `given two overlapping matching rules when file violates only first then reports first rule once`() {
        val config = DependencyRulesConfig(
            packagePrefix = "com.example",
            rules = listOf(
                RuleConfig(
                    filePattern = ".*\\.domain\\..+",
                    forbiddenDependencies = listOf(".*\\.data\\..+"),
                ),
                RuleConfig(
                    filePattern = ".*UseCase\\.kt",
                    forbiddenDependencies = listOf(".*\\.network\\..+"),
                ),
            ),
        )
        val ktFile = compileContentForTest(
            content = """
                package com.example.domain.usecase

                import com.example.data.Repository

                class GetMoviesUseCase
            """.trimIndent(),
            filename = "GetMoviesUseCase.kt",
        )

        val findings = ArchitectureRulesRule(config).lint(ktFile)

        assertEquals(1, findings.size)
        assertTrue(findings.single().message.contains("com.example.data.Repository"))
    }
}
