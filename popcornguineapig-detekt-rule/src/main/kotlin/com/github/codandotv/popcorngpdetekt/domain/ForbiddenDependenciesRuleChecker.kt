package com.github.codandotv.popcorngpdetekt.domain

import com.github.codandotv.popcorngpdetekt.domain.models.ArchitectureViolationError

internal class ForbiddenDependenciesRuleChecker {

    fun check(notWith: List<String>, deps: List<String>): ArchitectureViolationError? {
        val patterns = notWith.map { it.toRegex() }
        val affectedRelationship = deps.filter { dep ->
            patterns.any { pattern -> pattern.matches(dep) }
        }
        return if (affectedRelationship.isNotEmpty()) {
            ArchitectureViolationError(
                message = "This file should not depend on $notWith",
                affectedRelationship = affectedRelationship,
            )
        } else {
            null
        }
    }
}

