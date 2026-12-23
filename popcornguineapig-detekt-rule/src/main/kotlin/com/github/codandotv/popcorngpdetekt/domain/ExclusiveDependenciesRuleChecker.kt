package com.github.codandotv.popcorngpdetekt.domain

import com.github.codandotv.popcorngpdetekt.domain.models.ArchitectureViolationError

internal class ExclusiveDependenciesRuleChecker {
    internal fun check(justWith: List<String>, deps: List<String>): ArchitectureViolationError? {
        val patterns = justWith.map { it.toRegex() }
        val affectedRelationship = deps.filterNot { dep ->
            patterns.any { pattern -> pattern.matches(dep) }
        }
        return if (affectedRelationship.isNotEmpty()) {
            ArchitectureViolationError(
                message = "This file should only depend on $justWith",
                affectedRelationship = affectedRelationship,
            )
        } else {
            null
        }
    }
}
