package com.rotinafitness.app

import com.rotinafitness.app.data.local.AppThemeMode
import com.rotinafitness.app.ui.components.UiFormatters
import org.junit.Assert.assertEquals
import org.junit.Test

class UiFormattingAndMetricsTest {

    @Test
    fun greetingForHourCoversAllBoundaries() {
        assertEquals("Boa noite", UiFormatters.greetingForHour(0))
        assertEquals("Boa noite", UiFormatters.greetingForHour(4))
        assertEquals("Bom dia", UiFormatters.greetingForHour(5))
        assertEquals("Bom dia", UiFormatters.greetingForHour(11))
        assertEquals("Boa tarde", UiFormatters.greetingForHour(12))
        assertEquals("Boa tarde", UiFormatters.greetingForHour(17))
        assertEquals("Boa noite", UiFormatters.greetingForHour(18))
        assertEquals("Boa noite", UiFormatters.greetingForHour(23))
    }

    @Test
    fun calculateDailyCompletionPercentAveragesActivePillarsOnly() {
        // Water only (50%)
        assertEquals(
            50,
            UiFormatters.calculateDailyCompletionPercent(
                waterMl = 1250,
                waterGoalMl = 2500,
                completedSets = 0,
                targetSets = 0,
                takenMeds = 0,
                totalMeds = 0,
                doneRoutines = 0,
                totalRoutines = 0
            )
        )

        // All four pillars active: water 100%, workout 50%, meds 100%, routines 50% => avg 75%
        assertEquals(
            75,
            UiFormatters.calculateDailyCompletionPercent(
                waterMl = 3000,
                waterGoalMl = 2500,
                completedSets = 6,
                targetSets = 12,
                takenMeds = 2,
                totalMeds = 2,
                doneRoutines = 1,
                totalRoutines = 2
            )
        )

        // Zero goal guard
        assertEquals(
            100,
            UiFormatters.calculateDailyCompletionPercent(
                waterMl = 100,
                waterGoalMl = 0,
                completedSets = 0,
                targetSets = 0,
                takenMeds = 0,
                totalMeds = 0,
                doneRoutines = 0,
                totalRoutines = 0
            )
        )
    }

    @Test
    fun formatRestTimeFormatsMinutesAndSeconds() {
        assertEquals("00:00", UiFormatters.formatRestTime(0))
        assertEquals("00:00", UiFormatters.formatRestTime(-15))
        assertEquals("00:45", UiFormatters.formatRestTime(45))
        assertEquals("01:15", UiFormatters.formatRestTime(75))
        assertEquals("02:00", UiFormatters.formatRestTime(120))
    }

    @Test
    fun formatSourceLabelTranslatesKnownSources() {
        assertEquals("WhatsApp", UiFormatters.formatSourceLabel("whatsapp"))
        assertEquals("Código TR-2026", UiFormatters.formatSourceLabel("share_code", "TR-2026"))
        assertEquals("Código curto", UiFormatters.formatSourceLabel("share_code", null))
        assertEquals("Arquivo JSON", UiFormatters.formatSourceLabel("json"))
        assertEquals("Ficha manual", UiFormatters.formatSourceLabel("manual"))
        assertEquals("Personalizado", UiFormatters.formatSourceLabel("other"))
    }

    @Test
    fun formatMlPtFormatsThousandsSeparatorInPtBr() {
        assertEquals("0 ml", UiFormatters.formatMlPt(-5))
        assertEquals("250 ml", UiFormatters.formatMlPt(250))
        assertEquals("2.500 ml", UiFormatters.formatMlPt(2500))
        assertEquals("10.000 ml", UiFormatters.formatMlPt(10000))
        assertEquals("—", UiFormatters.formatLitersShortPt(0))
        assertEquals("2L", UiFormatters.formatLitersShortPt(2000))
        assertEquals("2,5L", UiFormatters.formatLitersShortPt(2500))
    }

    @Test
    fun stepWeightKgAndStepIntValueHandleDecimalsAndBounds() {
        assertEquals("22.5", UiFormatters.stepWeightKg("20", 2.5))
        assertEquals("20", UiFormatters.stepWeightKg("22,5", -2.5))
        assertEquals("0", UiFormatters.stepWeightKg("1", -2.5))
        assertEquals("999", UiFormatters.stepWeightKg("998", 5.0))
        assertEquals("10.25", UiFormatters.stepWeightKg("10", 0.25))

        assertEquals("11", UiFormatters.stepIntValue("10", 1, 1, 200, 10))
        assertEquals("1", UiFormatters.stepIntValue("1", -1, 1, 200, 10))
        assertEquals("9", UiFormatters.stepIntValue("abc", -1, 1, 200, 10))
    }

    @Test
    fun appThemeModeRoundTripsAndCyclesInOrder() {
        assertEquals(AppThemeMode.SYSTEM, AppThemeMode.fromStorageKey(null))
        assertEquals(AppThemeMode.SYSTEM, AppThemeMode.fromStorageKey("unknown"))
        assertEquals(AppThemeMode.LIGHT, AppThemeMode.fromStorageKey("light"))
        assertEquals(AppThemeMode.DARK, AppThemeMode.fromStorageKey("DARK"))

        assertEquals(AppThemeMode.LIGHT, AppThemeMode.SYSTEM.next())
        assertEquals(AppThemeMode.DARK, AppThemeMode.LIGHT.next())
        assertEquals(AppThemeMode.SYSTEM, AppThemeMode.DARK.next())
    }
}
