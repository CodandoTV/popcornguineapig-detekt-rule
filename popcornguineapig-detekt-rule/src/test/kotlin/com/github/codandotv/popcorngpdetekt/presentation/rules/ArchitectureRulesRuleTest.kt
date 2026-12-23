package com.github.codandotv.popcorngpdetekt.presentation.rules

import com.github.codandotv.popcorngpdetekt.domain.models.DependencyRulesConfig
import com.github.codandotv.popcorngpdetekt.domain.models.RuleConfig
import io.github.detekt.test.utils.compileContentForTest
import io.gitlab.arturbosch.detekt.rules.KotlinCoreEnvironmentTest
import io.gitlab.arturbosch.detekt.test.lint
import kotlin.test.Test
import kotlin.test.assertEquals

@KotlinCoreEnvironmentTest
class ArchitectureRulesRuleTest {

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
}
