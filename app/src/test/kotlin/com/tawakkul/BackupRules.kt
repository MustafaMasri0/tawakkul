package com.tawakkul

import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.w3c.dom.Element

internal object BackupRules {
    val sections = mapOf(
        "backup_rules" to listOf("full-backup-content"),
        "data_extraction_rules" to listOf("cloud-backup", "device-transfer"),
    )

    fun paths(file: String, section: String, rule: String): Set<String> {
        val document = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(
            File("src/main/res/xml/$file.xml"),
        )
        val rules = (document.getElementsByTagName(section).item(0) as Element).getElementsByTagName(rule)
        return (0 until rules.length)
            .map { rules.item(it) as Element }
            .mapTo(mutableSetOf()) { "${it.getAttribute("domain")}/${it.getAttribute("path")}" }
    }

    fun filesSent(filesDir: File, file: String, section: String): List<File> {
        val excluded = filesIn(filesDir, paths(file, section, "exclude"))
        return filesIn(filesDir, paths(file, section, "include")).filterNot { it in excluded }
    }

    private fun filesIn(filesDir: File, paths: Set<String>) = paths
        .filter { it.startsWith(FILE_DOMAIN) }
        .flatMap { File(filesDir, it.removePrefix(FILE_DOMAIN)).walk().filter(File::isFile).toList() }
        .toSet()

    private const val FILE_DOMAIN = "file/"
}
