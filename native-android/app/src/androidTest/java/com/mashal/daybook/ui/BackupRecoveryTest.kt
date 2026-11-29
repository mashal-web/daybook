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


    @Test
    fun legacyBackupVersionsRestoreOnlyTheirOriginalStoreCoverage() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val storeNames = listOf(
            "daybook_local_data", "daybook_personal_v1", "daybook_profile_v1",
            "daybook_budget_v1", "daybook_prayer_v1"
        )
        val original = JSONObject(DaybookBackup.export(context))
        try {
            val legacyCoverage = mapOf(
                1 to storeNames.take(2),
                2 to storeNames.take(3),
                3 to storeNames.take(4)
            )
            legacyCoverage.forEach { (version, included) ->
                storeNames.forEach { name ->
                    context.getSharedPreferences(name, Context.MODE_PRIVATE).edit()
                        .putString("phase6_legacy_marker", "current-$version").commit()
                }
                val backup = JSONObject(original.toString()).put("version", version)
                val sourceStores = original.getJSONObject("preferences")
                val legacyStores = JSONObject()
                included.forEach { name -> legacyStores.put(name, sourceStores.getJSONObject(name)) }
                backup.put("preferences", legacyStores)

                DaybookBackup.restore(context, backup.toString())
                storeNames.forEach { name ->
                    val expected = if (name in included) null else "current-$version"
                    assertEquals(expected,
                        context.getSharedPreferences(name, Context.MODE_PRIVATE)
                            .getString("phase6_legacy_marker", null))
                }
            }
        } finally {
            DaybookBackup.restore(context, original.toString())
        }
    }


    @Test
    fun encryptedBackupRequiresPasswordAndRestoresOriginalData() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val local = context.getSharedPreferences("daybook_local_data", Context.MODE_PRIVATE)
        val original = DaybookBackup.export(context)
        try {
            local.edit().putString("phase8_encrypted_marker", "saved-in-backup").commit()
            val encrypted = DaybookBackup.exportEncrypted(context, "correct horse battery staple")
            assertEquals(true, DaybookBackupCrypto.isEncrypted(encrypted))
            local.edit().putString("phase8_encrypted_marker", "changed-after-export").commit()

            assertThrows(IllegalArgumentException::class.java) {
                DaybookBackupCrypto.decrypt(encrypted, "incorrect password")
            }
            assertEquals("changed-after-export", local.getString("phase8_encrypted_marker", null))

            val plaintext = DaybookBackupCrypto.decrypt(encrypted, "correct horse battery staple")
            DaybookBackup.restore(context, plaintext)
            assertEquals("saved-in-backup", local.getString("phase8_encrypted_marker", null))
        } finally {
            DaybookBackup.restore(context, original)
        }
    }

    @Test
    fun legacyPlaintextBackupRemainsImportable() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val local = context.getSharedPreferences("daybook_local_data", Context.MODE_PRIVATE)
        val original = DaybookBackup.export(context)
        try {
            local.edit().putString("phase8_legacy_marker", "legacy-value").commit()
            val legacy = DaybookBackup.export(context)
            assertEquals(false, DaybookBackupCrypto.isEncrypted(legacy))
            local.edit().putString("phase8_legacy_marker", "changed").commit()
            DaybookBackup.restore(context, legacy)
            assertEquals("legacy-value", local.getString("phase8_legacy_marker", null))
        } finally {
            DaybookBackup.restore(context, original)
        }
    }

}
