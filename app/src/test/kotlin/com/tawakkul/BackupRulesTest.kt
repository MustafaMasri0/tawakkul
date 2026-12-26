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
    fun theCityNeverGoesToTheCloudAndPutAsideWarningsStayOnThisPhone() {
        val place = "file/datastore/prayer_place.preferences_pb"
        val hidden = "file/datastore/hidden_problems.preferences_pb"

        assertEquals(setOf(place, hidden), paths("backup_rules", "full-backup-content", "exclude"))
        assertEquals(setOf(place, hidden), paths("data_extraction_rules", "cloud-backup", "exclude"))
        assertEquals(setOf(hidden), paths("data_extraction_rules", "device-transfer", "exclude"))
    }

    private companion object {
        val BACKED_UP = setOf(
            "database/${UserDatabase.FILE_NAME}",
            "database/${UserDatabase.FILE_NAME}-wal",
            "file/datastore/",
        )
    }
}
