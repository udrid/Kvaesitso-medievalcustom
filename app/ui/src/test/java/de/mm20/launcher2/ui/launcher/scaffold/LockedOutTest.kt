package de.mm20.launcher2.ui.launcher.scaffold

import androidx.compose.ui.graphics.Color
import de.mm20.launcher2.preferences.WidgetScreenTarget
import de.mm20.launcher2.ui.launcher.scaffold.components.WidgetsComponent
import de.mm20.launcher2.ui.medieval.MedievalHomeComponent
import io.mockk.mockk
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** T26: build 38 took the new swipe-up page for a launcher without search and showed "you've locked yourself out". */
class LockedOutTest {
    private fun config(swipeUp: ScaffoldGesture?) = ScaffoldConfiguration(
        homeComponent = MedievalHomeComponent, searchComponent = mockk(relaxed = true), swipeUp = swipeUp, backgroundColor = Color.Black,
    )

    @Test fun swipeUpPageHasItsOwnSearch() =
        assertFalse(config(ScaffoldGesture(WidgetsComponent.forTarget(WidgetScreenTarget.Default), ScaffoldAnimation.Push)).isUseless())

    @Test fun noPageAtAllIsStillCaught() = assertTrue(config(null).isUseless())
}
