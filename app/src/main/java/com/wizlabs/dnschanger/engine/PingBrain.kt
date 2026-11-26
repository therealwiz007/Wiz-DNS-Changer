package com.wizlabs.dnschanger.engine

/**
 * Ping's brain: a pure function from app state to what the mascot should do and say.
 * No Android types, so every mapping in the handoff's state table is unit-tested.
 */
enum class PingExpression { NEUTRAL, HAPPY, FOCUSED, SLEEPY, WORRIED, CHEER, EXPLAIN, WINK }

enum class PingAction { IDLE_BREATHE, SCAN_BLINK, HOP, SLOW_BREATHE, SHAKE, PUMP, BURST, WINK_ONCE, WAVE, POINT, NOD, STILL }

/** Colour of the antenna tip. */
enum class PingAntenna { GOOD, WARN, BAD, OFF, PRIMARY }

/** Which speech line to show. The UI maps this to a translated string. */
enum class PingLineKind {
    NONE, OFF_TAP, CONNECTING, PRIVATE_VIA, PAUSED, ERROR, FASTEST, ALL_PASSED, FIX_COUNT, WORKS_MS,
    ONB1, ONB2, ONB3, SPEED_EMPTY, PRIVATE_DNS_HELP, HEALTH_RUNNING,
}

data class PingLine(val kind: PingLineKind, val text: String? = null, val number: Long = 0)

data class PingState(val expression: PingExpression, val action: PingAction, val antenna: PingAntenna, val line: PingLine)

/** Tunnel phase as the brain sees it (mapped from the VPN state by the UI). */
enum class PingPhase { OFF, CONNECTING, CONNECTED, PAUSED, ERROR }

enum class PingScreen { HOME, SPEED, HEALTH, ONBOARDING, PRIVATE_DNS, CUSTOM_SAVED }

data class PingInput(
    val screen: PingScreen = PingScreen.HOME,
    val phase: PingPhase = PingPhase.OFF,
    val provider: String = "",
    val pausedSecs: Long = 0,
    val speedRunning: Boolean = false,
    val speedWinner: String? = null,
    val healthRunning: Boolean = false,
    /** null = no report yet, 0 = all checks passed, n = number of problems. */
    val healthProblems: Int? = null,
    val onboardingPage: Int = 0,
    val customMs: Long = 0,
)

object PingBrain {
    fun decide(i: PingInput): PingState = when (i.screen) {
        PingScreen.HOME -> home(i)
        PingScreen.SPEED -> when {
            i.speedRunning -> PingState(PingExpression.FOCUSED, PingAction.PUMP, PingAntenna.GOOD, PingLine(PingLineKind.NONE))
            i.speedWinner != null -> PingState(PingExpression.CHEER, PingAction.BURST, PingAntenna.GOOD, PingLine(PingLineKind.FASTEST, i.speedWinner))
            else -> PingState(PingExpression.EXPLAIN, PingAction.POINT, PingAntenna.PRIMARY, PingLine(PingLineKind.SPEED_EMPTY))
        }
        PingScreen.HEALTH -> when {
            i.healthRunning -> PingState(PingExpression.FOCUSED, PingAction.SCAN_BLINK, PingAntenna.WARN, PingLine(PingLineKind.HEALTH_RUNNING))
            i.healthProblems == null -> PingState(PingExpression.NEUTRAL, PingAction.IDLE_BREATHE, PingAntenna.OFF, PingLine(PingLineKind.NONE))
            i.healthProblems == 0 -> PingState(PingExpression.HAPPY, PingAction.WINK_ONCE, PingAntenna.GOOD, PingLine(PingLineKind.ALL_PASSED))
            else -> PingState(PingExpression.WORRIED, PingAction.STILL, PingAntenna.WARN, PingLine(PingLineKind.FIX_COUNT, number = i.healthProblems.toLong()))
        }
        PingScreen.ONBOARDING -> when (i.onboardingPage) {
            0 -> PingState(PingExpression.NEUTRAL, PingAction.WAVE, PingAntenna.PRIMARY, PingLine(PingLineKind.ONB1))
            1 -> PingState(PingExpression.EXPLAIN, PingAction.POINT, PingAntenna.PRIMARY, PingLine(PingLineKind.ONB2))
            else -> PingState(PingExpression.HAPPY, PingAction.HOP, PingAntenna.PRIMARY, PingLine(PingLineKind.ONB3))
        }
        PingScreen.PRIVATE_DNS -> PingState(PingExpression.EXPLAIN, PingAction.POINT, PingAntenna.PRIMARY, PingLine(PingLineKind.PRIVATE_DNS_HELP))
        PingScreen.CUSTOM_SAVED -> PingState(PingExpression.HAPPY, PingAction.NOD, PingAntenna.GOOD, PingLine(PingLineKind.WORKS_MS, number = i.customMs))
    }

    private fun home(i: PingInput) = when (i.phase) {
        PingPhase.OFF -> PingState(PingExpression.NEUTRAL, PingAction.IDLE_BREATHE, PingAntenna.OFF, PingLine(PingLineKind.OFF_TAP))
        PingPhase.CONNECTING -> PingState(PingExpression.FOCUSED, PingAction.SCAN_BLINK, PingAntenna.WARN, PingLine(PingLineKind.CONNECTING, i.provider))
        PingPhase.CONNECTED -> PingState(PingExpression.HAPPY, PingAction.HOP, PingAntenna.GOOD, PingLine(PingLineKind.PRIVATE_VIA, i.provider))
        PingPhase.PAUSED -> PingState(PingExpression.SLEEPY, PingAction.SLOW_BREATHE, PingAntenna.WARN, PingLine(PingLineKind.PAUSED, formatClock(i.pausedSecs)))
        PingPhase.ERROR -> PingState(PingExpression.WORRIED, PingAction.SHAKE, PingAntenna.BAD, PingLine(PingLineKind.ERROR))
    }

    /** mm:ss, minutes may exceed 59 (a 60 minute pause reads 60:00). */
    fun formatClock(secs: Long): String {
        val s = secs.coerceAtLeast(0)
        return "%d:%02d".format(java.util.Locale.ROOT, s / 60, s % 60)
    }
}
