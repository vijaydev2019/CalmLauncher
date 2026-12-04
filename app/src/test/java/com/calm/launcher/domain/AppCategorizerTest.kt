package com.calm.launcher.domain

import com.calm.launcher.domain.model.AppCategory.*
import com.calm.launcher.domain.usecase.AppCategorizer
import org.junit.Assert.assertEquals
import org.junit.Test

class AppCategorizerTest {
    private fun c(pkg: String, label: String, sys: Int = -1, game: Boolean = false) =
        AppCategorizer.categorize(pkg, label, sys, game)

    @Test fun gameFlagWins() = assertEquals(GAMES, c("com.whatsapp", "WhatsApp", game = true))
    @Test fun systemCategoryMapsMaps() = assertEquals(NAVIGATION, c("com.example.unknownthing", "Zork", sys = 6))
    @Test fun messagingIsCommunication() = assertEquals(COMMUNICATION, c("com.whatsapp", "WhatsApp"))
    @Test fun instagramIsSocial() = assertEquals(SOCIAL, c("com.instagram.android", "Instagram"))
    @Test fun mapsByKeyword() = assertEquals(NAVIGATION, c("com.google.android.apps.maps", "Maps"))
    @Test fun netflixIsEntertainment() = assertEquals(ENTERTAINMENT, c("com.netflix.mediaclient", "Netflix"))
    @Test fun chromeIsTools() = assertEquals(TOOLS, c("com.android.chrome", "Chrome"))
    @Test fun unknownIsOther() = assertEquals(OTHER, c("com.example.unknownthing", "Zork"))
}
