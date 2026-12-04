package com.swamendu.incrm

import org.w3c.dom.Element
import org.w3c.dom.Node
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.xml.parsers.DocumentBuilderFactory

/**
 * Minimal, dependency-free .xlsx support.
 *  - reads the first worksheet (shared strings, inline strings, numbers)
 *  - writes a single-sheet workbook using inline strings
 * Both work on plain Android: javax.xml + java.util.zip are platform APIs.
 */
object Xlsx {

    /* ---------------------------- reading ---------------------------- */

    fun readSheet(input: InputStream): List<List<String>> {
        val entries = HashMap<String, ByteArray>()
        ZipInputStream(input.buffered()).use { zip ->
            var e: ZipEntry? = zip.nextEntry
            while (e != null) {
                val name = e.name
                if (!e.isDirectory && (name.endsWith(".xml") || name.endsWith(".rels"))) {
                    entries[name] = zip.readBytes()
                }
                zip.closeEntry()
                e = zip.nextEntry
            }
        }

        val shared = entries["xl/sharedStrings.xml"]?.let { parseSharedStrings(it) } ?: emptyList()
        val sheetPath = firstSheetPath(entries)
            ?: entries.keys.firstOrNull { it.startsWith("xl/worksheets/") && it.endsWith(".xml") }
            ?: throw IllegalArgumentException("No worksheet found — is this really an .xlsx file?")

        val sheetBytes = entries[sheetPath]
            ?: throw IllegalArgumentException("Worksheet data missing from the workbook.")

        return parseSheet(sheetBytes, shared)
    }

    private fun firstSheetPath(entries: Map<String, ByteArray>): String? {
        val wb = entries["xl/workbook.xml"] ?: return null
        val doc = doc(wb)
        val sheets = doc.getElementsByTagName("sheet")
        if (sheets.length == 0) return null
        val first = sheets.item(0) as? Element ?: return null
        val rid = first.getAttribute("r:id").ifBlank {
            first.getAttribute("id")
        }
        if (rid.isNotBlank()) {
            val rels = entries["xl/_rels/workbook.xml.rels"]
            if (rels != null) {
                val rdoc = doc(rels)
                val rs = rdoc.getElementsByTagName("Relationship")
                for (i in 0 until rs.length) {
                    val rel = rs.item(i) as? Element ?: continue
                    if (rel.getAttribute("Id") == rid) {
                        var target = rel.getAttribute("Target")
                        target = target.removePrefix("/")
                        if (!target.startsWith("xl/")) target = "xl/$target"
                        return target
                    }
                }
            }
        }
        return null
    }

    private fun parseSharedStrings(bytes: ByteArray): List<String> {
        val doc = doc(bytes)
        val out = ArrayList<String>()
        val si = doc.getElementsByTagName("si")
        for (i in 0 until si.length) {
            out.add(textOf(si.item(i)))
        }
        return out
    }

    private fun textOf(node: Node): String {
        val ts = (node as? Element)?.getElementsByTagName("t") ?: return ""
        val sb = StringBuilder()
        for (i in 0 until ts.length) sb.append(ts.item(i).textContent ?: "")
        return sb.toString()
    }

    private fun parseSheet(bytes: ByteArray, shared: List<String>): List<List<String>> {
        val doc = doc(bytes)
        val rows = doc.getElementsByTagName("row")
        val out = ArrayList<List<String>>()
        var maxCols = 0

        for (r in 0 until rows.length) {
            val rowEl = rows.item(r) as? Element ?: continue
            val cells = rowEl.getElementsByTagName("c")
            val map = HashMap<Int, String>()
            var lastIdx = -1
            for (c in 0 until cells.length) {
                val cell = cells.item(c) as? Element ?: continue
                val ref = cell.getAttribute("r")
                val col = if (ref.isNotEmpty()) colIndex(ref) else lastIdx + 1
                lastIdx = col
                val type = cell.getAttribute("t")
                val value = when (type) {
                    "s" -> {
                        val v = firstTag(cell, "v")
                        v.toIntOrNull()?.let { shared.getOrNull(it) } ?: ""
                    }
                    "inlineStr" -> textOf(cell)
                    "b" -> if (firstTag(cell, "v") == "1") "TRUE" else "FALSE"
                    else -> firstTag(cell, "v")
                }
                if (value.isNotBlank()) map[col] = value.trim()
                if (col > maxCols) maxCols = col
            }
            val row = ArrayList<String>(maxCols + 1)
            for (i in 0..maxCols) row.add(map[i] ?: "")
            out.add(row)
        }
        return out
    }

    private fun firstTag(el: Element, tag: String): String {
        val list = el.getElementsByTagName(tag)
        if (list.length == 0) return ""
        return list.item(0).textContent ?: ""
    }

    private fun colIndex(ref: String): Int {
        var n = 0
        for (ch in ref) {
            if (ch.isLetter()) n = n * 26 + (ch.uppercaseChar() - 'A' + 1) else break
        }
        return (n - 1).coerceAtLeast(0)
    }

    private fun doc(bytes: ByteArray) =
        DocumentBuilderFactory.newInstance().apply {
            isNamespaceAware = false
            isExpandEntityReferences = false
        }.newDocumentBuilder().parse(bytes.inputStream())

    /* ---------------------------- writing ---------------------------- */

    fun write(headers: List<String>, rows: List<List<String>>): ByteArray {
        val sheet = StringBuilder()
        sheet.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        sheet.append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">""")
        sheet.append("<sheetData>")

        val all = ArrayList<List<String>>(rows.size + 1)
        all.add(headers)
        all.addAll(rows)
        for ((r, row) in all.withIndex()) {
            sheet.append("<row r=\"${r + 1}\">")
            for ((c, raw) in row.withIndex()) {
                val ref = colName(c) + (r + 1)
                val text = raw
                if (text.isBlank()) continue
                val numeric = text.toDoubleOrNull() != null && !text.startsWith("0") && text.length < 16
                if (numeric) {
                    sheet.append("<c r=\"$ref\"><v>$text</v></c>")
                } else {
                    sheet.append("<c r=\"$ref\" t=\"inlineStr\"><is><t xml:space=\"preserve\">")
                    sheet.append(escape(text))
                    sheet.append("</t></is></c>")
                }
            }
            sheet.append("</row>")
        }
        sheet.append("</sheetData></worksheet>")

        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zip ->
            zip.putNextEntry(ZipEntry("[Content_Types].xml"))
            zip.write(
                ("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""" +
                    """<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">""" +
                    """<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>""" +
                    """<Default Extension="xml" ContentType="application/xml"/>""" +
                    """<Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>""" +
                    """<Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>""" +
                    """</Types>""").toByteArray()
            )
            zip.closeEntry()

            zip.putNextEntry(ZipEntry("_rels/.rels"))
            zip.write(
                ("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""" +
                    """<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">""" +
                    """<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>""" +
                    """</Relationships>""").toByteArray()
            )
            zip.closeEntry()

            zip.putNextEntry(ZipEntry("xl/workbook.xml"))
            zip.write(
                ("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""" +
                    """<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" """ +
                    """xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">""" +
                    """<sheets><sheet name="INC CRM" sheetId="1" r:id="rId1"/></sheets></workbook>""").toByteArray()
            )
            zip.closeEntry()

            zip.putNextEntry(ZipEntry("xl/_rels/workbook.xml.rels"))
            zip.write(
                ("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""" +
                    """<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">""" +
                    """<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>""" +
                    """</Relationships>""").toByteArray()
            )
            zip.closeEntry()

            zip.putNextEntry(ZipEntry("xl/worksheets/sheet1.xml"))
            zip.write(sheet.toString().toByteArray(Charsets.UTF_8))
            zip.closeEntry()
        }
        return out.toByteArray()
    }

    private fun colName(index: Int): String {
        var n = index + 1
        val sb = StringBuilder()
        while (n > 0) {
            val rem = (n - 1) % 26
            sb.insert(0, ('A' + rem))
            n = (n - 1) / 26
        }
        return sb.toString()
    }

    fun escape(s: String): String = s
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&apos;")

    /* ------------------------- header detection ---------------------- */

    /**
     * Picks the header row: the row with the most non-empty cells among the
     * first 15, but a row is only accepted as a header if it looks like one
     * (text-heavy) — otherwise the first non-empty row wins.
     */
    fun detectHeaderRow(rows: List<List<String>>): Int {
        var best = -1
        var bestScore = -1
        for (i in 0 until minOf(15, rows.size)) {
            val row = rows[i]
            val filled = row.count { it.isNotBlank() }
            if (filled < 2) continue
            val textCells = row.count { it.isNotBlank() && it.toDoubleOrNull() == null }
            val score = filled + textCells * 2
            if (score > bestScore) {
                bestScore = score
                best = i
            }
        }
        if (best >= 0) return best
        return rows.indexOfFirst { row -> row.any { it.isNotBlank() } }.coerceAtLeast(0)
    }
}
