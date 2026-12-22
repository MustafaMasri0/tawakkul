package com.tawakkul

import com.tawakkul.core.database.UserDatabase
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Test
import org.w3c.dom.Element

class BackupRulesTest {
    @Test
    fun backsUpTheUserDatabaseAndSettingsAndNothingElse() {
        val rules = mapOf(
            "backup_rules" to listOf("full-backup-content"),
            "data_extraction_rules" to listOf("cloud-backup", "device-transfer"),
        )

        rules.forEach { (file, sections) ->
            sections.forEach { section -> assertEquals(section, BACKED_UP, included(file, section)) }
        }
    }

    private fun included(file: String, section: String): Set<String> {
        val document = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(
            File("src/main/res/xml/$file.xml"),
        )
        val includes = (document.getElementsByTagName(section).item(0) as Element).getElementsByTagName("include")
        return (0 until includes.length)
            .map { includes.item(it) as Element }
            .mapTo(mutableSetOf()) { "${it.getAttribute("domain")}/${it.getAttribute("path")}" }
    }

    private companion object {
        val BACKED_UP = setOf(
            "database/${UserDatabase.FILE_NAME}",
            "database/${UserDatabase.FILE_NAME}-wal",
            "file/datastore/",
        )
    }
}
