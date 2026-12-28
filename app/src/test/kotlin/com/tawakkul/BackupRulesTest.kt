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
    fun theCityNeverGoesToTheCloudAndWhatThisPhoneDidStaysOnIt() {
        val place = "file/datastore/prayer_place.preferences_pb"
        val thisPhone = setOf(
            "file/datastore/hidden_problems.preferences_pb",
            "file/datastore/alert_arrivals.preferences_pb",
        )

        assertEquals(thisPhone + place, paths("backup_rules", "full-backup-content", "exclude"))
        assertEquals(thisPhone + place, paths("data_extraction_rules", "cloud-backup", "exclude"))
        assertEquals(thisPhone, paths("data_extraction_rules", "device-transfer", "exclude"))
    }

    private companion object {
        val BACKED_UP = setOf(
            "database/${UserDatabase.FILE_NAME}",
            "database/${UserDatabase.FILE_NAME}-wal",
            "file/datastore/",
        )
    }
}
