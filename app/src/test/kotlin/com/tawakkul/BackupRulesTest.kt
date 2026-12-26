package com.tawakkul

import com.tawakkul.BackupRules.paths
import com.tawakkul.core.database.UserDatabase
import org.junit.Assert.assertEquals
import org.junit.Test

class BackupRulesTest {
    @Test
    fun backsUpTheUserDatabaseAndSettingsAndNothingElse() {
        BackupRules.sections.forEach { (file, sections) ->
            sections.forEach { section -> assertEquals(section, BACKED_UP, paths(file, section, "include")) }
        }
    }

    @Test
    fun theCityNeverGoesToTheCloud() {
        val place = setOf("file/datastore/prayer_place.preferences_pb")

        assertEquals(place, paths("backup_rules", "full-backup-content", "exclude"))
        assertEquals(place, paths("data_extraction_rules", "cloud-backup", "exclude"))
        assertEquals(emptySet<String>(), paths("data_extraction_rules", "device-transfer", "exclude"))
    }

    private companion object {
        val BACKED_UP = setOf(
            "database/${UserDatabase.FILE_NAME}",
            "database/${UserDatabase.FILE_NAME}-wal",
            "file/datastore/",
        )
    }
}
