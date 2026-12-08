package com.cst438.team6.project3.config

import jakarta.annotation.PostConstruct
import org.springframework.context.annotation.Profile
import org.springframework.core.env.Environment
import org.springframework.stereotype.Component

@Component
@Profile("e2e")
class E2eProfileGuard(
    private val environment: Environment
) {

    @PostConstruct
    fun rejectProductionCombination() {
        val activeProfiles =
            environment.activeProfiles.toSet()

        check("prod" !in activeProfiles) {
            "The e2e and prod profiles cannot be active together."
        }
    }
}