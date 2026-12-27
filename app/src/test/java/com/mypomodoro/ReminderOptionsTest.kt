package com.mypomodoro

import com.mypomodoro.settings.ReminderOptions
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReminderOptionsTest {
    @Test fun tracksOnlyChosenInstalledPackageIdentities() {
        val unconfigured = ReminderOptions()
        assertFalse(unconfigured.tracks("com.instagram.android"))

        val chosen = unconfigured.copy(apps = setOf("com.instagram.lite", "com.example.reader"))
        assertTrue(chosen.tracks("com.instagram.lite"))
        assertTrue(chosen.tracks("com.example.reader"))
        assertFalse(chosen.tracks("com.instagram.android"))
        assertFalse(chosen.tracks(null))
    }
}
