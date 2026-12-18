package com.jimmyjim.ironsync.domain

import com.jimmyjim.ironsync.data.local.dao.PersonalRecordWithExercise
import com.jimmyjim.ironsync.data.local.dao.PrEntryHistoryWithExercise
import com.jimmyjim.ironsync.data.local.entity.BodyMeasurementEntity
import com.jimmyjim.ironsync.data.local.entity.BodyWeightEntity
import com.jimmyjim.ironsync.data.local.entity.ProfileEntity
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.math.roundToInt

/**
 * Generates a real Office Open XML (.xlsx) workbook with zero external dependencies.
 */
object ExcelWorkbookExporter {

    sealed interface Cell {
        data class Text(val value: String, val bold: Boolean = false) : Cell
        data class Num(val value: Double, val bold: Boolean = false) : Cell
    }

    data class SheetData(
        val name: String,
        val headers: List<String>,
        val rows: List<List<Cell>>
    )

    data class ExportPayload(
        val profile: ProfileEntity?,
        val weightUnit: WeightUnit,
        val measurementUnit: MeasurementUnit,
        val workoutSplit: Map<SplitDay, List<SplitMuscleGroup>>,
        val records: List<PersonalRecordWithExercise>,
        val entries: List<PrEntryHistoryWithExercise>,
        val bodyWeights: List<BodyWeightEntity>,
        val bodyMeasurements: List<BodyMeasurementEntity>,
        val exportedAtMs: Long = System.currentTimeMillis()
    )

    fun export(payload: ExportPayload): ByteArray {
        val dateFmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).apply {
            timeZone = TimeZone.getDefault()
        }
        val dayFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = TimeZone.getDefault()
        }
        fun fmtDateTime(ms: Long): String = if (ms > 0L) dateFmt.format(Date(ms)) else ""
        fun fmtDay(ms: Long): String = if (ms > 0L) dayFmt.format(Date(ms)) else ""
        fun round2(v: Double): Double = (v * 100.0).roundToInt() / 100.0

        val summaryRows = buildList<List<Cell>> {
            add(listOf(Cell.Text("Athlete Name", bold = true), Cell.Text(payload.profile?.displayName.orEmpty().ifBlank { "Local Lifter" })))
            add(listOf(Cell.Text("Email", bold = true), Cell.Text(payload.profile?.email.orEmpty())))
            add(listOf(Cell.Text("Weight Unit", bold = true), Cell.Text(payload.weightUnit.name)))
            add(listOf(Cell.Text("Measurement Unit", bold = true), Cell.Text(payload.measurementUnit.label)))
            add(listOf(
                Cell.Text("Goal Weight (kg)", bold = true),
                payload.profile?.goalWeightKg?.let { Cell.Num(round2(it)) } ?: Cell.Text("Not set")
            ))
            add(listOf(Cell.Text("Exported At", bold = true), Cell.Text(fmtDateTime(payload.exportedAtMs))))
            add(listOf(Cell.Text("Lifts Tracked", bold = true), Cell.Num(payload.records.size.toDouble())))
            add(listOf(Cell.Text("Total PR Entries", bold = true), Cell.Num(payload.entries.size.toDouble())))
            add(listOf(Cell.Text("Weigh-Ins Logged", bold = true), Cell.Num(payload.bodyWeights.size.toDouble())))
            add(listOf(Cell.Text("Body Measurements Logged", bold = true), Cell.Num(payload.bodyMeasurements.size.toDouble())))
            add(listOf(Cell.Text(""), Cell.Text("")))
            add(listOf(Cell.Text("Weekly Workout Split", bold = true), Cell.Text("Muscles", bold = true)))
            for (day in SplitDay.TRAINABLE_DAYS) {
                val groups = payload.workoutSplit[day].orEmpty()
                add(listOf(
                    Cell.Text(day.fullLabel),
                    Cell.Text(if (groups.isEmpty()) "Rest / Unassigned" else groups.joinToString(", ") { it.label })
                ))
            }
        }

        val prRows = payload.records
            .sortedByDescending { it.best1rmKg }
            .map { rec ->
                listOf(
                    Cell.Text(rec.exerciseName),
                    Cell.Text(rec.bodyPart),
                    Cell.Text(rec.target),
                    Cell.Text(rec.equipment),
                    Cell.Num(round2(rec.maxWeightKg)),
                    Cell.Num(round2(PrEngine.kgToDisplay(rec.maxWeightKg, WeightUnit.LB))),
                    Cell.Num(rec.maxWeightReps.toDouble()),
                    Cell.Text(fmtDay(rec.maxWeightDate)),
                    Cell.Num(round2(rec.best1rmKg)),
                    Cell.Num(round2(PrEngine.kgToDisplay(rec.best1rmKg, WeightUnit.LB))),
                    Cell.Text("${round2(rec.best1rmWeightKg)} kg x ${rec.best1rmReps}"),
                    Cell.Text(fmtDay(rec.best1rmDate)),
                    Cell.Num(rec.maxReps.toDouble()),
                    Cell.Text(fmtDay(rec.maxRepsDate))
                )
            }

        val entryRows = payload.entries
            .sortedByDescending { it.achievedAt }
            .map { e ->
                listOf(
                    Cell.Text(fmtDateTime(e.achievedAt)),
                    Cell.Text(e.exerciseName),
                    Cell.Text(e.bodyPart),
                    Cell.Text(e.target),
                    Cell.Num(round2(e.weightKg)),
                    Cell.Num(round2(PrEngine.kgToDisplay(e.weightKg, WeightUnit.LB))),
                    Cell.Num(e.reps.toDouble()),
                    Cell.Num(round2(e.estimated1rmKg)),
                    Cell.Num(round2(PrEngine.kgToDisplay(e.estimated1rmKg, WeightUnit.LB))),
                    Cell.Text(e.note)
                )
            }

        val weightRows = payload.bodyWeights
            .sortedByDescending { it.measuredAt }
            .map { bw ->
                listOf(
                    Cell.Text(fmtDateTime(bw.measuredAt)),
                    Cell.Num(round2(bw.weightKg)),
                    Cell.Num(round2(PrEngine.kgToDisplay(bw.weightKg, WeightUnit.LB))),
                    Cell.Text(bw.note)
                )
            }

        val measurementRows = payload.bodyMeasurements
            .sortedByDescending { it.measuredAt }
            .map { m ->
                val site = BodyMeasurementSite.fromId(m.siteId)
                listOf(
                    Cell.Text(fmtDateTime(m.measuredAt)),
                    Cell.Text(site.label),
                    Cell.Num(round2(m.valueCm)),
                    Cell.Num(round2(MeasurementCodec.cmToDisplay(m.valueCm, MeasurementUnit.IN))),
                    Cell.Text(m.note)
                )
            }

        val sheets = listOf(
            SheetData(
                name = "Summary",
                headers = listOf("Field", "Value"),
                rows = summaryRows
            ),
            SheetData(
                name = "Personal Records",
                headers = listOf(
                    "Exercise", "Body Part", "Target Muscle", "Equipment",
                    "Max Weight (kg)", "Max Weight (lb)", "Max Weight Reps", "Max Weight Date",
                    "Best Est. 1RM (kg)", "Best Est. 1RM (lb)", "Best 1RM Set", "Best 1RM Date",
                    "Max Reps", "Max Reps Date"
                ),
                rows = prRows
            ),
            SheetData(
                name = "All PR Entries",
                headers = listOf(
                    "Date & Time", "Exercise", "Body Part", "Target Muscle",
                    "Weight (kg)", "Weight (lb)", "Reps", "Est. 1RM (kg)", "Est. 1RM (lb)", "Note"
                ),
                rows = entryRows
            ),
            SheetData(
                name = "Body Weight",
                headers = listOf("Date & Time", "Weight (kg)", "Weight (lb)", "Note"),
                rows = weightRows
            ),
            SheetData(
                name = "Body Measurements",
                headers = listOf("Date & Time", "Site", "Value (cm)", "Value (in)", "Note"),
                rows = measurementRows
            )
        )

        return buildWorkbookZip(sheets)
    }

    internal fun buildWorkbookZip(sheets: List<SheetData>): ByteArray {
        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zip ->
            fun writeEntry(path: String, xml: String) {
                zip.putNextEntry(ZipEntry(path))
                zip.write(xml.toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }

            writeEntry("[Content_Types].xml", buildContentTypesXml(sheets.size))
            writeEntry("_rels/.rels", ROOT_RELS_XML)
            writeEntry("xl/workbook.xml", buildWorkbookXml(sheets))
            writeEntry("xl/_rels/workbook.xml.rels", buildWorkbookRelsXml(sheets.size))
            writeEntry("xl/styles.xml", STYLES_XML)
            sheets.forEachIndexed { idx, sheet ->
                writeEntry("xl/worksheets/sheet${idx + 1}.xml", buildSheetXml(sheet))
            }
        }
        return baos.toByteArray()
    }

    private fun buildContentTypesXml(sheetCount: Int): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">""")
        append("""<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>""")
        append("""<Default Extension="xml" ContentType="application/xml"/>""")
        append("""<Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>""")
        append("""<Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>""")
        for (i in 1..sheetCount) {
            append("""<Override PartName="/xl/worksheets/sheet$i.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>""")
        }
        append("</Types>")
    }

    private fun buildWorkbookXml(sheets: List<SheetData>): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">""")
        append("<sheets>")
        sheets.forEachIndexed { idx, s ->
            val safeName = sanitizeSheetName(s.name)
            append("""<sheet name="${xmlEscape(safeName)}" sheetId="${idx + 1}" r:id="rId${idx + 1}"/>""")
        }
        append("</sheets></workbook>")
    }

    private fun buildWorkbookRelsXml(sheetCount: Int): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">""")
        for (i in 1..sheetCount) {
            append("""<Relationship Id="rId$i" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet$i.xml"/>""")
        }
        append("""<Relationship Id="rId${sheetCount + 1}" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>""")
        append("</Relationships>")
    }

    private fun buildSheetXml(sheet: SheetData): String = buildString {
        val allRows = buildList<List<Cell>> {
            add(sheet.headers.map { Cell.Text(it, bold = true) })
            addAll(sheet.rows)
        }
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">""")

        // Reasonable column widths based on max text length per column
        val colCount = allRows.maxOfOrNull { it.size } ?: 0
        if (colCount > 0) {
            append("<cols>")
            for (c in 0 until colCount) {
                val maxLen = allRows.maxOfOrNull { row ->
                    when (val cell = row.getOrNull(c)) {
                        is Cell.Text -> cell.value.length
                        is Cell.Num -> cell.value.toString().length
                        null -> 0
                    }
                } ?: 10
                val width = (maxLen + 4).coerceIn(12, 40)
                append("""<col min="${c + 1}" max="${c + 1}" width="$width" customWidth="1"/>""")
            }
            append("</cols>")
        }

        append("<sheetData>")
        allRows.forEachIndexed { rowIdx, cells ->
            val rNum = rowIdx + 1
            append("""<row r="$rNum">""")
            cells.forEachIndexed { colIdx, cell ->
                val ref = "${colLetter(colIdx)}$rNum"
                when (cell) {
                    is Cell.Text -> {
                        val styleAttr = if (cell.bold) """ s="1"""" else ""
                        val escaped = xmlEscape(cell.value)
                        append("""<c r="$ref"$styleAttr t="inlineStr"><is><t>$escaped</t></is></c>""")
                    }
                    is Cell.Num -> {
                        val styleAttr = if (cell.bold) """ s="1"""" else ""
                        val formattedNum = if (cell.value.isFinite()) {
                            if (cell.value % 1.0 == 0.0 && kotlin.math.abs(cell.value) < 1e12) {
                                cell.value.toLong().toString()
                            } else {
                                cell.value.toString()
                            }
                        } else {
                            "0"
                        }
                        append("""<c r="$ref"$styleAttr t="n"><v>$formattedNum</v></c>""")
                    }
                }
            }
            append("</row>")
        }
        append("</sheetData></worksheet>")
    }

    private fun sanitizeSheetName(name: String): String =
        name.replace(Regex("[\\\\/?*\\[\\]:]"), " ").trim().take(31).ifBlank { "Sheet" }

    private fun colLetter(index: Int): String {
        val sb = StringBuilder()
        var n = index
        while (n >= 0) {
            sb.append(('A' + (n % 26)))
            n = (n / 26) - 1
        }
        return sb.reverse().toString()
    }

    private fun xmlEscape(raw: String): String {
        val sb = StringBuilder(raw.length + 8)
        for (ch in raw) {
            when (ch) {
                '&' -> sb.append("&amp;")
                '<' -> sb.append("&lt;")
                '>' -> sb.append("&gt;")
                '"' -> sb.append("&quot;")
                '\'' -> sb.append("&apos;")
                '\t', '\n', '\r' -> sb.append(ch)
                else -> if (ch.code >= 0x20) sb.append(ch)
            }
        }
        return sb.toString()
    }

    private const val ROOT_RELS_XML =
        """<?xml version="1.0" encoding="UTF-8" standalone="yes"?><Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/></Relationships>"""

    private const val STYLES_XML =
        """<?xml version="1.0" encoding="UTF-8" standalone="yes"?><styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><fonts count="2"><font><sz val="11"/><name val="Calibri"/></font><font><b/><sz val="11"/><name val="Calibri"/></font></fonts><fills count="2"><fill><patternFill patternType="none"/></fill><fill><patternFill patternType="solid"><fgColor rgb="FFE8E8E8"/><bgColor indexed="64"/></patternFill></fill></fills><borders count="1"><border><left/><right/><top/><bottom/><diagonal/></border></borders><cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs><cellXfs count="2"><xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/><xf numFmtId="0" fontId="1" fillId="1" borderId="0" xfId="0" applyFont="1" applyFill="1"/></cellXfs></styleSheet>"""
}
