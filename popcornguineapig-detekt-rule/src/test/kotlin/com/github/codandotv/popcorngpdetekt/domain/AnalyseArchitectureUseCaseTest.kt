package com.github.codandotv.popcorngpdetekt.domain

import com.github.codandotv.popcorngpdetekt.domain.models.RuleConfig
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class AnalyseArchitectureUseCaseTest {

    private val useCase = AnalyseArchitectureUseCaseImpl(
        forbiddenDependenciesRuleChecker = ForbiddenDependenciesRuleChecker(),
        exclusiveDependenciesRuleChecker = ExclusiveDependenciesRuleChecker(),
    )

    @Test
    fun `given rule with dependenciesAllowed false and non-empty imports then returns violation`() {
        val ruleConfig = RuleConfig(
            filePattern = ".*\\.data\\..*",
            dependenciesAllowed = false
        )

        val result = useCase.check(
            targetFileName = "com.example.data.SomeFile",
            importsUsedByTheTarget = listOf("com.example.data.Repository"),
            ruleConfig = ruleConfig
        )

        assertNotNull(result)
        assertEquals(
            "com.example.data.SomeFile should not have dependencies",
            result.message
        )
        assertEquals(
            listOf("com.example.data.Repository"),
            result.affectedRelationship
        )
    }

    @Test
    fun `given rule with dependenciesAllowed false and empty imports then returns null`() {
        val ruleConfig = RuleConfig(
            filePattern = ".*\\.domain\\..*",
            dependenciesAllowed = false
        )

        val result = useCase.check(
            targetFileName = "com.example.domain.UseCase",
            importsUsedByTheTarget = emptyList(),
            ruleConfig = ruleConfig
        )

        assertNull(result)
    }

    @Test
    fun `given rule with forbidden dependencies and a violation then returns error`() {
        val ruleConfig = RuleConfig(
            filePattern = ".*\\.domain\\..*",
            forbiddenDependencies = listOf(".*\\.data\\..*")
        )

        val result = useCase.check(
            targetFileName = "com.example.domain.UseCase",
            importsUsedByTheTarget = listOf("com.example.data.Repository"),
            ruleConfig = ruleConfig
        )

        assertNotNull(result)
        assertEquals(
            listOf("com.example.data.Repository"),
            result.affectedRelationship
        )
    }

    @Test
    fun `given rule with forbidden dependencies and no violation then returns null`() {
        val ruleConfig = RuleConfig(
            filePattern = ".*\\.domain\\..*",
            forbiddenDependencies = listOf(".*\\.data\\..*")
        )

        val result = useCase.check(
            targetFileName = "com.example.domain.UseCase",
            importsUsedByTheTarget = listOf("com.example.domain.SomeClass"),
            ruleConfig = ruleConfig
        )

        assertNull(result)
    }

    @Test
    fun `given rule with exclusive dependencies and a violation then returns error`() {
        val ruleConfig = RuleConfig(
            filePattern = ".*\\.domain\\..*",
            exclusiveDependencies = listOf(".*\\.domain\\..*")
        )

        val result = useCase.check(
            targetFileName = "com.example.domain.UseCase",
            importsUsedByTheTarget = listOf("com.example.data.Repository"),
            ruleConfig = ruleConfig
        )

        assertNotNull(result)
        assertEquals(
            listOf("com.example.data.Repository"),
            result.affectedRelationship
        )
    }

    @Test
    fun `given rule with exclusive dependencies and no violation then returns null`() {
        val ruleConfig = RuleConfig(
            filePattern = ".*\\.domain\\..*",
            exclusiveDependencies = listOf(".*\\.domain\\..*")
        )

        val result = useCase.check(
            targetFileName = "com.example.domain.UseCase",
            importsUsedByTheTarget = listOf("com.example.domain.SomeClass"),
            ruleConfig = ruleConfig
        )

        assertNull(result)
    }

    @Test
    fun `given rule with no conditions triggered then returns null`() {
        val ruleConfig = RuleConfig(
            filePattern = ".*\\.domain\\..*",
        )

        val result = useCase.check(
            targetFileName = "com.example.domain.UseCase",
            importsUsedByTheTarget = listOf("com.example.domain.SomeClass"),
            ruleConfig = ruleConfig
        )

        assertNull(result)
    }

    @Test
    fun `given rule with dependenciesAllowed false and forbiddenDependencies then dependenciesAllowed takes precedence`() {
        val ruleConfig = RuleConfig(
            filePattern = ".*\\.domain\\..*",
            dependenciesAllowed = false,
            forbiddenDependencies = listOf(".*\\.data\\..*")
        )

        val result = useCase.check(
            targetFileName = "com.example.domain.UseCase",
            importsUsedByTheTarget = listOf("com.example.domain.SomeClass"),
            ruleConfig = ruleConfig
        )

        assertNotNull(result)
        assertEquals(
            "com.example.domain.UseCase should not have dependencies",
            result.message
        )
    }

    @Test
    fun `given rule with forbiddenDependencies and exclusiveDependencies then forbiddenDependencies takes precedence`() {
        val ruleConfig = RuleConfig(
            filePattern = ".*\\.domain\\..*",
            forbiddenDependencies = listOf(".*\\.data\\..*"),
            exclusiveDependencies = listOf(".*\\.domain\\..*")
        )

        val result = useCase.check(
            targetFileName = "com.example.domain.UseCase",
            importsUsedByTheTarget = listOf("com.example.network.Api"),
            ruleConfig = ruleConfig
        )

        assertNull(result)
    }
}
