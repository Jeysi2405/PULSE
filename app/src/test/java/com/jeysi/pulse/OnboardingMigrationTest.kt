package com.jeysi.pulse

import androidx.sqlite.db.SupportSQLiteDatabase
import com.jeysi.pulse.data.local.PulseDatabase
import com.jeysi.pulse.data.local.entity.UserSettingsEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.lang.reflect.Proxy

class OnboardingMigrationTest {

    @Test
    fun newUserSettingsDefaultsToOnboardingIncomplete() {
        val defaults = UserSettingsEntity()
        assertFalse(defaults.hasCompletedOnboarding)
        assertEquals(28, defaults.defaultCycleLength)
        assertEquals(5, defaults.defaultPeriodLength)
        assertFalse(defaults.remindersEnabled)
    }

    @Test
    fun migration3To4AddsOnboardingColumnWithDefaultTrue() {
        val migration = PulseDatabase.MIGRATION_3_4
        assertEquals(3, migration.startVersion)
        assertEquals(4, migration.endVersion)

        val executedSql = mutableListOf<String>()
        val fakeDb = Proxy.newProxyInstance(
            SupportSQLiteDatabase::class.java.classLoader,
            arrayOf(SupportSQLiteDatabase::class.java)
        ) { _, method, args ->
            if (method.name == "execSQL" && args != null && args.isNotEmpty()) {
                executedSql.add(args[0] as String)
            }
            null
        } as SupportSQLiteDatabase

        migration.migrate(fakeDb)

        assertTrue(
            executedSql.any { sql ->
                sql.contains("ALTER TABLE user_settings", ignoreCase = true) &&
                    sql.contains("hasCompletedOnboarding", ignoreCase = true) &&
                    sql.contains("INTEGER NOT NULL DEFAULT 1", ignoreCase = true)
            }
        )
    }
}
