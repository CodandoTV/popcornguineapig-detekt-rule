package com.github.codandotv.popcorngpdetekt.domain

import com.github.codandotv.popcorngpdetekt.domain.models.ArchitectureViolationError
import com.github.codandotv.popcorngpdetekt.domain.models.RuleConfig

internal interface AnalyseArchitectureUseCase {
    fun check(
        targetFileName: String,
        importsUsedByTheTarget: List<String>,
        ruleConfig: RuleConfig
    ): ArchitectureViolationError?
}

internal class AnalyseArchitectureUseCaseImpl(
    private val forbiddenDependenciesRuleChecker: ForbiddenDependenciesRuleChecker,
    private val exclusiveDependenciesRuleChecker: ExclusiveDependenciesRuleChecker,
) : AnalyseArchitectureUseCase {
    override fun check(
        targetFileName: String,
        importsUsedByTheTarget: List<String>,
        ruleConfig: RuleConfig
    ): ArchitectureViolationError? {
        return when {
            ruleConfig.dependenciesAllowed == false -> {
                if (importsUsedByTheTarget.isNotEmpty()) {
                    ArchitectureViolationError(
                        message = "$targetFileName should not have dependencies",
                        affectedRelationship = importsUsedByTheTarget
                    )
                } else {
                    null
                }
            }

            ruleConfig.forbiddenDependencies.isNotEmpty() -> {
                forbiddenDependenciesRuleChecker.check(
                    notWith = ruleConfig.forbiddenDependencies,
                    deps = importsUsedByTheTarget,
                )
            }

            ruleConfig.exclusiveDependencies.isNotEmpty() -> {
                exclusiveDependenciesRuleChecker.check(
                    justWith = ruleConfig.exclusiveDependencies,
                    deps = importsUsedByTheTarget,
                )
            }

            else -> null
        }
    }

}