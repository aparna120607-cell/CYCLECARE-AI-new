package com.example.presentation.navigation

import kotlinx.serialization.Serializable

sealed interface CycleCareRoute {
    @Serializable
    data object Onboarding : CycleCareRoute

    @Serializable
    data object Home : CycleCareRoute

    @Serializable
    data object Calendar : CycleCareRoute

    @Serializable
    data object Track : CycleCareRoute

    @Serializable
    data object Insights : CycleCareRoute

    @Serializable
    data object Settings : CycleCareRoute
}
