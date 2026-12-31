package com.example

import com.example.engine.KotenRustEngine
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun kotenRustEngine_blocksAdNetworks() {
        val testUrl = "https://pagead2.googlesyndication.com/pagead/js/adsbygoogle.js"
        val decision = KotenRustEngine.shouldBlockUrl(testUrl)
        assertTrue("Expected ad domain to be blocked", decision.isBlocked)
        assertNotNull("Expected block category", decision.category)
    }

    @Test
    fun kotenRustEngine_blocksTrackers() {
        val testUrl = "https://connect.facebook.net/en_US/fbevents.js"
        val decision = KotenRustEngine.shouldBlockUrl(testUrl)
        assertTrue("Expected tracker to be blocked", decision.isBlocked)
        assertTrue(
            "Expected TRACKER_TELEMETRY category",
            decision.category == KotenRustEngine.BlockCategory.TRACKER_TELEMETRY
        )
    }

    @Test
    fun kotenRustEngine_allowsLegitimateSites() {
        val testUrl = "https://www.rust-lang.org/learn"
        val decision = KotenRustEngine.shouldBlockUrl(testUrl)
        assertFalse("Expected legitimate URL to not be blocked", decision.isBlocked)
    }

    @Test
    fun kotenRustEngine_respectsWhitelist() {
        val testUrl = "https://partner.googleadservices.com/ad"
        val decision = KotenRustEngine.shouldBlockUrl(
            rawUrl = testUrl,
            whitelistedDomains = setOf("partner.googleadservices.com")
        )
        assertFalse("Expected whitelisted domain to not be blocked", decision.isBlocked)
    }

    @Test
    fun kotenRustEngine_generatesScripts() {
        val cosmeticHider = KotenRustEngine.getCosmeticAdHiderScript()
        assertTrue("Expected cosmetic hider script to contain style", cosmeticHider.contains("koten-rust-ad-shield-style"))

        val darkScript = KotenRustEngine.getWebDarkModeScript(true)
        assertTrue("Expected dark mode script to contain filter inversion", darkScript.contains("invert(0.92)"))
    }
}
