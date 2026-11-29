package com.mashal.daybook.ui

import android.content.Context
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BackupRecoveryTest {
    @Test
    fun missingStoreFailsPreflightWithoutChangingAnyLocalStore() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val local = context.getSharedPreferences("daybook_local_data", Context.MODE_PRIVATE)
        val personal = context.getSharedPreferences("daybook_personal_v1", Context.MODE_PRIVATE)
        val original = DaybookBackup.export(context)
        try {
            local.edit().putString("phase6_recovery_marker", "before-local").commit()
            personal.edit().putString("phase6_recovery_marker", "before-personal").commit()
            val backup = JSONObject(DaybookBackup.export(context))
            backup.getJSONObject("preferences").remove("daybook_prayer_v1")

            local.edit().putString("phase6_recovery_marker", "current-local").commit()
            personal.edit().putString("phase6_recovery_marker", "current-personal").commit()

            assertThrows(IllegalStateException::class.java) {
                DaybookBackup.restore(context, backup.toString())
            }
            assertEquals("current-local", local.getString("phase6_recovery_marker", null))
            assertEquals("current-personal", personal.getString("phase6_recovery_marker", null))
        } finally {
            DaybookBackup.restore(context, original)
        }
    }

    @Test
    fun unsupportedVersionsAndWrongFormatsAreRejectedBeforeRestore() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val local = context.getSharedPreferences("daybook_local_data", Context.MODE_PRIVATE)
        val original = DaybookBackup.export(context)
        try {
            local.edit().putString("phase6_guard", "preserve-me").commit()
            val unsupported = JSONObject(original).put("version", 999).toString()
            assertThrows(IllegalArgumentException::class.java) { DaybookBackup.restore(context, unsupported) }
            val wrongFormat = JSONObject(original).put("format", "other-app").toString()
            assertThrows(IllegalArgumentException::class.java) { DaybookBackup.restore(context, wrongFormat) }
            assertEquals("preserve-me", local.getString("phase6_guard", null))
        } finally {
            DaybookBackup.restore(context, original)
        }
    }
}
