package com.wizlabs.dnschanger

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AdsSetupTest {
    @Test fun adsAreOff() = assertFalse(AdsSetup.ENABLED)

    @Test fun noSlotOnANoAdScreen() {
        AdsSetup.slots.forEach { assertFalse("${it.name} on ${it.screen}", it.screen in AdsSetup.noAdScreens) }
        assertTrue(AdsSetup.slots.all { it.screen in AdsSetup.screens })
    }

    @Test fun adScreensAndNoAdScreensDoNotOverlap() = assertTrue(AdsSetup.screens.intersect(AdsSetup.noAdScreens).isEmpty())

    @Test fun listedNoAdScreensExistInTheApp() {
        // Screen ids used by MainActivity (tabs, pushed screens, onboarding, VPN consent dialog).
        val known = setOf("home", "providers", "speed", "settings", "health", "privatedns", "privacy", "about", "onboarding", "consent", "dialog")
        assertTrue(known.containsAll(AdsSetup.noAdScreens))
    }
}
