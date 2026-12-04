package com.swamendu.incrm

import org.xml.sax.Attributes
import org.xml.sax.helpers.DefaultHandler
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.xml.parsers.SAXParserFactory

/**
 * Dependency-free .xlsx support, streaming.
 *
 * The reader uses SAX rather than DOM so a 5,000-row sheet never builds a tree
 * in memory, and reports progress so the UI can show a real progress bar.
 */
object Xlsx {

    /* ---------------------------- reading ---------------------------- */

    fun readSheet(input: InputStream, onProgress: ((Int) -> Unit)? = null): List<List<String>> {
        val entries = HashMap<String, ByteArray>()
        ZipInputStream(input.buffered()).use { zip ->
            var e: ZipEntry? = zip.nextEntry
            while (e != null) {
                val name = e.name
                if (!e.isDirectory && name.endsWith(".xml")) {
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

        return parseSheet(sheetBytes, shared, onProgress)
    }

    private fun firstSheetPath(entries: Map<String, ByteArray>): String? {
        val wb = entries["xl/workbook.xml"] ?: return null
        var firstSheetRid: String? = null
        sax().parse(wb.inputStream(), object : DefaultHandler() {
            override fun startElement(uri: String?, localName: String?, qName: String?, attributes: Attributes?) {
                val t = tag(localName, qName)
                if (t == "sheet" && firstSheetRid == null) {
                    firstSheetRid = attributes?.getValue("r:id") ?: attributes?.getValue("id")
                }
            }
        })
        val rid = firstSheetRid ?: return null
        val rels = entries["xl/_rels/workbook.xml.rels"] ?: return null
        var target: String? = null
        sax().parse(rels.inputStream(), object : DefaultHandler() {
            override fun startElement(uri: String?, localName: String?, qName: String?, attributes: Attributes?) {
                val t = tag(localName, qName)
                if (t == "Relationship" && attributes?.getValue("Id") == rid) {
                    target = attributes.getValue("Target")
                }
            }
        })
        var t = target ?: return null
        t = t.removePrefix("/")
        if (!t.startsWith("xl/")) t = "xl/$t"
        return t
    }

    private fun parseSharedStrings(bytes: ByteArray): List<String> {
        val out = ArrayList<String>()
        sax().parse(bytes.inputStream(), object : DefaultHandler() {
            private val buffer = StringBuilder()
            private var inItem = false
            private var inText = false

            override fun startElement(uri: String?, localName: String?, qName: String?, attributes: Attributes?) {
                when (tag(localName, qName)) {
                    "si" -> { inItem = true; buffer.setLength(0) }
                    "t" -> inText = true
                }
            }

            override fun characters(ch: CharArray, start: Int, length: Int) {
                if (inItem && inText) buffer.append(ch, start, length)
            }

            override fun endElement(uri: String?, localName: String?, qName: String?) {
                when (tag(localName, qName)) {
                    "t" -> inText = false
                    "si" -> {
                        if (inItem) out.add(buffer.toString())
                        inItem = false
                    }
                }
            }
        })
        return out
    }

    private fun parseSheet(
        bytes: ByteArray,
        shared: List<String>,
        onProgress: ((Int) -> Unit)?
    ): List<List<String>> {
        val rows = ArrayList<List<String>>()
        sax().parse(bytes.inputStream(), object : DefaultHandler() {
            private var cells: HashMap<Int, String>? = null
            private var maxCol = 0
            private var currentCol = -1
            private var currentType: String? = null
            private val buffer = StringBuilder()
            private var inValue = false
            private var inInlineText = false
            private var rowCount = 0

            override fun startElement(uri: String?, localName: String?, qName: String?, attributes: Attributes?) {
                when (tag(localName, qName)) {
                    "row" -> { cells = HashMap(); maxCol = 0 }
                    "c" -> {
                        val ref = attributes?.getValue("r")
                        currentCol = if (!ref.isNullOrEmpty()) colIndex(ref) else maxCol
                        currentType = attributes?.getValue("t")
                        currentCol.let { if (it > maxCol) maxCol = it }
                        buffer.setLength(0)
                    }
                    "v" -> inValue = true
                    "t" -> if (currentType == "inlineStr") inInlineText = true
                }
            }

            override fun characters(ch: CharArray, start: Int, length: Int) {
                if (inValue || inInlineText) buffer.append(ch, start, length)
            }

            override fun endElement(uri: String?, localName: String?, qName: String?) {
                when (tag(localName, qName)) {
                    "v" -> inValue = false
                    "t" -> inInlineText = false
                    "c" -> {
                        val raw = buffer.toString().trim()
                        val value = when (currentType) {
                            "s" -> raw.toIntOrNull()?.let { shared.getOrNull(it) } ?: ""
                            "b" -> if (raw == "1") "TRUE" else "FALSE"
                            else -> raw
                        }
                        if (value.isNotBlank()) cells?.set(currentCol, value)
                        buffer.setLength(0)
                    }
                    "row" -> {
                        val row = ArrayList<String>(maxCol + 1)
                        for (i in 0..maxCol) row.add(cells?.get(i) ?: "")
                        rows.add(row)
                        cells = null
                        rowCount++
                        if (rowCount % 250 == 0) onProgress?.invoke(rowCount)
                    }
                }
            }
        })
        onProgress?.invoke(rows.size)
        return rows
    }

    /** XML tag name without any namespace prefix (some exporters write <x:row>). */
    private fun tag(localName: String?, qName: String?): String {
        val raw = localName?.takeIf { it.isNotEmpty() } ?: qName ?: ""
        return raw.substringAfter(':')
    }

    private fun colIndex(ref: String): Int {
        var n = 0
        for (ch in ref) {
            if (ch.isLetter()) n = n * 26 + (ch.uppercaseChar() - 'A' + 1) else break
        }
        return (n - 1).coerceAtLeast(0)
    }

    private fun sax(): javax.xml.parsers.SAXParser = SAXParserFactory.newInstance().apply {
        isNamespaceAware = false
        isValidating = false
    }.newSAXParser()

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
                if (raw.isBlank()) continue
                val ref = colName(c) + (r + 1)
                val numeric = raw.toDoubleOrNull() != null && !raw.startsWith("0") && raw.length < 16
                if (numeric) {
                    sheet.append("<c r=\"$ref\"><v>$raw</v></c>")
                } else {
                    sheet.append("<c r=\"$ref\" t=\"inlineStr\"><is><t xml:space=\"preserve\">")
                    sheet.append(escape(raw))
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
     * Picks the header row: among the first 20 rows, the one with the most
     * short text cells. Title rows ("MOBILE MANIA", "Period : ...") carry a
     * single cell and lose to the real header.
     */
    fun detectHeaderRow(rows: List<List<String>>): Int {
        var best = -1
        var bestScore = -1
        for (i in 0 until minOf(20, rows.size)) {
            val row = rows[i]
            val filled = row.count { it.isNotBlank() }
            if (filled < 3) continue
            val textCells = row.count { it.isNotBlank() && it.toDoubleOrNull() == null && it.length <= 24 }
            val score = filled + textCells * 2
            if (score > bestScore) {
                bestScore = score
                best = i
            }
        }
        if (best >= 0) return best
        return rows.indexOfFirst { row -> row.count { it.isNotBlank() } >= 2 }.coerceAtLeast(0)
    }
}
