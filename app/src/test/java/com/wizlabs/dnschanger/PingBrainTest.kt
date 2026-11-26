package com.wizlabs.dnschanger

import com.wizlabs.dnschanger.engine.*
import org.junit.Assert.assertEquals
import org.junit.Test

class PingBrainTest {
    private fun st(i: PingInput) = PingBrain.decide(i)

    @Test fun offFirstRun() {
        val s = st(PingInput(phase = PingPhase.OFF))
        assertEquals(PingExpression.NEUTRAL, s.expression); assertEquals(PingAction.IDLE_BREATHE, s.action)
        assertEquals(PingAntenna.OFF, s.antenna); assertEquals(PingLineKind.OFF_TAP, s.line.kind)
    }

    @Test fun connecting() {
        val s = st(PingInput(phase = PingPhase.CONNECTING, provider = "Quad9"))
        assertEquals(PingExpression.FOCUSED, s.expression); assertEquals(PingAction.SCAN_BLINK, s.action)
        assertEquals(PingAntenna.WARN, s.antenna); assertEquals("Quad9", s.line.text)
    }

    @Test fun connected() {
        val s = st(PingInput(phase = PingPhase.CONNECTED, provider = "Cloudflare"))
        assertEquals(PingExpression.HAPPY, s.expression); assertEquals(PingAction.HOP, s.action)
        assertEquals(PingAntenna.GOOD, s.antenna); assertEquals(PingLineKind.PRIVATE_VIA, s.line.kind)
    }

    @Test fun paused() {
        val s = st(PingInput(phase = PingPhase.PAUSED, pausedSecs = 305))
        assertEquals(PingExpression.SLEEPY, s.expression); assertEquals(PingAction.SLOW_BREATHE, s.action)
        assertEquals(PingAntenna.WARN, s.antenna); assertEquals("5:05", s.line.text)
    }

    @Test fun errorOrRefused() {
        val s = st(PingInput(phase = PingPhase.ERROR))
        assertEquals(PingExpression.WORRIED, s.expression); assertEquals(PingAction.SHAKE, s.action)
        assertEquals(PingAntenna.BAD, s.antenna); assertEquals(PingLineKind.ERROR, s.line.kind)
    }

    @Test fun speedRunning() {
        val s = st(PingInput(screen = PingScreen.SPEED, speedRunning = true, speedWinner = "X"))
        assertEquals(PingExpression.FOCUSED, s.expression); assertEquals(PingAction.PUMP, s.action)
        assertEquals(PingAntenna.GOOD, s.antenna); assertEquals(PingLineKind.NONE, s.line.kind)
    }

    @Test fun speedWinner() {
        val s = st(PingInput(screen = PingScreen.SPEED, speedWinner = "Google DNS"))
        assertEquals(PingExpression.CHEER, s.expression); assertEquals(PingAction.BURST, s.action)
        assertEquals("Google DNS", s.line.text)
    }

    @Test fun speedEmpty() {
        assertEquals(PingExpression.EXPLAIN, st(PingInput(screen = PingScreen.SPEED)).expression)
    }

    @Test fun healthAllOk() {
        val s = st(PingInput(screen = PingScreen.HEALTH, healthProblems = 0))
        assertEquals(PingExpression.HAPPY, s.expression); assertEquals(PingAction.WINK_ONCE, s.action)
        assertEquals(PingAntenna.GOOD, s.antenna); assertEquals(PingLineKind.ALL_PASSED, s.line.kind)
    }

    @Test fun healthProblems() {
        val s = st(PingInput(screen = PingScreen.HEALTH, healthProblems = 2))
        assertEquals(PingExpression.WORRIED, s.expression); assertEquals(PingAction.STILL, s.action)
        assertEquals(PingAntenna.WARN, s.antenna); assertEquals(2L, s.line.number)
    }

    @Test fun healthRunningIsInspecting() {
        assertEquals(PingAction.SCAN_BLINK, st(PingInput(screen = PingScreen.HEALTH, healthRunning = true)).action)
    }

    @Test fun onboardingPages() {
        assertEquals(PingExpression.NEUTRAL to PingAction.WAVE, st(PingInput(screen = PingScreen.ONBOARDING, onboardingPage = 0)).let { it.expression to it.action })
        assertEquals(PingExpression.EXPLAIN to PingAction.POINT, st(PingInput(screen = PingScreen.ONBOARDING, onboardingPage = 1)).let { it.expression to it.action })
        assertEquals(PingExpression.HAPPY to PingAction.HOP, st(PingInput(screen = PingScreen.ONBOARDING, onboardingPage = 2)).let { it.expression to it.action })
    }

    @Test fun customSaved() {
        val s = st(PingInput(screen = PingScreen.CUSTOM_SAVED, customMs = 38))
        assertEquals(PingExpression.HAPPY, s.expression); assertEquals(PingAction.NOD, s.action)
        assertEquals(PingAntenna.GOOD, s.antenna); assertEquals(38L, s.line.number)
    }

    @Test fun clockFormat() {
        assertEquals("60:00", PingBrain.formatClock(3600)); assertEquals("0:00", PingBrain.formatClock(-4))
    }
}
