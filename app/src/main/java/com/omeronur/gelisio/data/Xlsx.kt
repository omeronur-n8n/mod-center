package com.omeronur.gelisio.data

import java.io.OutputStream
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Bağımlılıksız, küçük bir .xlsx yazıcı: sayılar, metinler, formüller, tarih,
 * birkaç hücre biçimi, renk skalası ve çizgi / sütun grafikleri.
 */
object XStyle {
    const val NONE = 0
    const val HEAD = 1
    const val PCT = 2
    const val INT = 3
    const val TL = 4
    const val DEC = 5
    const val DATE = 6
    const val TITLE = 7
    const val GROUP = 8
    const val BOLD = 9
    const val MUTED = 10
}

class F(val formula: String, val cached: Double? = null)

class XChart(
    val title: String,
    val bar: Boolean,
    /** Kategori aralığı, örn. 'Pano'!$B$4:$M$4 */
    val cats: String,
    /** (seri adı hücresi, değer aralığı) */
    val series: List<Pair<String, String>>,
    val fromCol: Int, val fromRow: Int, val toCol: Int, val toRow: Int,
)

class XSheet(val name: String) {
    internal val cells = sortedMapOf<Int, java.util.TreeMap<Int, Pair<Any, Int>>>()
    internal val widths = sortedMapOf<Int, Double>()
    internal val scales = mutableListOf<String>()
    internal val charts = mutableListOf<XChart>()
    var freezeRow = 0
    var freezeCol = 0

    /** r, c 0 tabanlı. value: String, Number, LocalDate, F ya da null (boş). */
    fun set(r: Int, c: Int, value: Any?, style: Int = XStyle.NONE) {
        if (value == null && style == XStyle.NONE) return
        cells.getOrPut(r) { java.util.TreeMap() }[c] = (value ?: "") to style
    }
    fun width(c: Int, w: Double) { widths[c] = w }
    /** 0–100 arası değerler için kırmızı-sarı-yeşil skala. */
    fun colorScale(range: String) { scales += range }
    fun chart(ch: XChart) { charts += ch }
}

fun colName(c: Int): String {
    var n = c + 1; val sb = StringBuilder()
    while (n > 0) { val m = (n - 1) % 26; sb.insert(0, ('A' + m)); n = (n - 1) / 26 }
    return sb.toString()
}
fun ref(r: Int, c: Int) = "${colName(c)}${r + 1}"
fun absRef(sheet: String, r1: Int, c1: Int, r2: Int = r1, c2: Int = c1): String {
    val a = "'$sheet'!\$${colName(c1)}\$${r1 + 1}"
    return if (r1 == r2 && c1 == c2) a else "$a:\$${colName(c2)}\$${r2 + 1}"
}

private fun esc(s: String) = buildString {
    s.forEach {
        when (it) {
            '&' -> append("&amp;"); '<' -> append("&lt;"); '>' -> append("&gt;"); '"' -> append("&quot;")
            else -> if (it.code < 0x20 && it != '\n' && it != '\t') append(' ') else append(it)
        }
    }
}

private fun num(d: Double): String = if (d == d.toLong().toDouble() && kotlin.math.abs(d) < 1e15) d.toLong().toString() else d.toString()

private val EPOCH = LocalDate.of(1899, 12, 30)

object Xlsx {
    private const val COLORS_CSV = "C2185B,7E57C2,F5A623,26A69A,5C6BC0"
    private val COLORS = COLORS_CSV.split(',')

    fun write(out: OutputStream, sheets: List<XSheet>) {
        ZipOutputStream(out).use { z ->
            fun put(path: String, text: String) { z.putNextEntry(ZipEntry(path)); z.write(text.toByteArray(Charsets.UTF_8)); z.closeEntry() }
            var chartNo = 0
            val chartPaths = mutableListOf<String>()
            val drawingPaths = mutableListOf<String>()

            put("_rels/.rels", """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/></Relationships>""")

            put("xl/workbook.xml", buildString {
                append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?><workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships"><sheets>""")
                sheets.forEachIndexed { i, s -> append("""<sheet name="${esc(s.name)}" sheetId="${i + 1}" r:id="rId${i + 1}"/>""") }
                append("""</sheets><calcPr calcId="191029" fullCalcOnLoad="1"/></workbook>""")
            })
            put("xl/_rels/workbook.xml.rels", buildString {
                append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?><Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">""")
                sheets.forEachIndexed { i, _ -> append("""<Relationship Id="rId${i + 1}" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet${i + 1}.xml"/>""") }
                append("""<Relationship Id="rId${sheets.size + 1}" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/></Relationships>""")
            })
            put("xl/styles.xml", STYLES)

            sheets.forEachIndexed { si, s ->
                val n = si + 1
                put("xl/worksheets/sheet$n.xml", sheetXml(s))
                if (s.charts.isNotEmpty()) {
                    put("xl/worksheets/_rels/sheet$n.xml.rels", """<?xml version="1.0" encoding="UTF-8" standalone="yes"?><Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/drawing" Target="../drawings/drawing$n.xml"/></Relationships>""")
                    drawingPaths += "/xl/drawings/drawing$n.xml"
                    val rels = StringBuilder("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?><Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">""")
                    val dr = StringBuilder("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?><xdr:wsDr xmlns:xdr="http://schemas.openxmlformats.org/drawingml/2006/spreadsheetDrawing" xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main">""")
                    s.charts.forEachIndexed { ci, ch ->
                        chartNo++
                        put("xl/charts/chart$chartNo.xml", chartXml(ch))
                        chartPaths += "/xl/charts/chart$chartNo.xml"
                        rels.append("""<Relationship Id="rId${ci + 1}" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/chart" Target="../charts/chart$chartNo.xml"/>""")
                        dr.append("""<xdr:twoCellAnchor><xdr:from><xdr:col>${ch.fromCol}</xdr:col><xdr:colOff>0</xdr:colOff><xdr:row>${ch.fromRow}</xdr:row><xdr:rowOff>0</xdr:rowOff></xdr:from><xdr:to><xdr:col>${ch.toCol}</xdr:col><xdr:colOff>0</xdr:colOff><xdr:row>${ch.toRow}</xdr:row><xdr:rowOff>0</xdr:rowOff></xdr:to><xdr:graphicFrame macro=""><xdr:nvGraphicFramePr><xdr:cNvPr id="${ci + 2}" name="Grafik ${ci + 1}"/><xdr:cNvGraphicFramePr/></xdr:nvGraphicFramePr><xdr:xfrm><a:off x="0" y="0"/><a:ext cx="0" cy="0"/></xdr:xfrm><a:graphic><a:graphicData uri="http://schemas.openxmlformats.org/drawingml/2006/chart"><c:chart xmlns:c="http://schemas.openxmlformats.org/drawingml/2006/chart" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships" r:id="rId${ci + 1}"/></a:graphicData></a:graphic></xdr:graphicFrame><xdr:clientData/></xdr:twoCellAnchor>""")
                    }
                    put("xl/drawings/_rels/drawing$n.xml.rels", rels.append("</Relationships>").toString())
                    put("xl/drawings/drawing$n.xml", dr.append("</xdr:wsDr>").toString())
                }
            }

            put("[Content_Types].xml", buildString {
                append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?><Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types"><Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/><Default Extension="xml" ContentType="application/xml"/><Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/><Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>""")
                sheets.indices.forEach { append("""<Override PartName="/xl/worksheets/sheet${it + 1}.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>""") }
                drawingPaths.forEach { append("""<Override PartName="$it" ContentType="application/vnd.openxmlformats-officedocument.drawing+xml"/>""") }
                chartPaths.forEach { append("""<Override PartName="$it" ContentType="application/vnd.openxmlformats-officedocument.drawingml.chart+xml"/>""") }
                append("</Types>")
            })
        }
    }

    private fun sheetXml(s: XSheet) = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?><worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">""")
        append("<sheetViews><sheetView workbookViewId=\"0\" showGridLines=\"0\">")
        if (s.freezeRow > 0 || s.freezeCol > 0) {
            val pane = when { s.freezeRow > 0 && s.freezeCol > 0 -> "bottomRight"; s.freezeRow > 0 -> "bottomLeft"; else -> "topRight" }
            append("<pane")
            if (s.freezeCol > 0) append(" xSplit=\"${s.freezeCol}\"")
            if (s.freezeRow > 0) append(" ySplit=\"${s.freezeRow}\"")
            append(" topLeftCell=\"${ref(s.freezeRow, s.freezeCol)}\" activePane=\"$pane\" state=\"frozen\"/>")
        }
        append("</sheetView></sheetViews><sheetFormatPr defaultRowHeight=\"15\"/>")
        if (s.widths.isNotEmpty()) {
            append("<cols>")
            s.widths.forEach { (c, w) -> append("<col min=\"${c + 1}\" max=\"${c + 1}\" width=\"$w\" customWidth=\"1\"/>") }
            append("</cols>")
        }
        append("<sheetData>")
        s.cells.forEach { (r, row) ->
            append("<row r=\"${r + 1}\">")
            row.forEach { (c, cell) ->
                val (v, st) = cell
                val a = ref(r, c)
                val sAttr = if (st != 0) " s=\"$st\"" else ""
                when (v) {
                    is F -> append("<c r=\"$a\"$sAttr><f>${esc(v.formula)}</f>${v.cached?.let { "<v>${num(it)}</v>" } ?: ""}</c>")
                    is Number -> { val d = v.toDouble(); if (d.isNaN() || d.isInfinite()) append("<c r=\"$a\"$sAttr/>") else append("<c r=\"$a\"$sAttr><v>${num(d)}</v></c>") }
                    is LocalDate -> append("<c r=\"$a\" s=\"${if (st == 0) XStyle.DATE else st}\"><v>${ChronoUnit.DAYS.between(EPOCH, v)}</v></c>")
                    else -> { val t = v.toString(); if (t.isEmpty()) append("<c r=\"$a\"$sAttr/>") else append("<c r=\"$a\"$sAttr t=\"inlineStr\"><is><t xml:space=\"preserve\">${esc(t)}</t></is></c>") }
                }
            }
            append("</row>")
        }
        append("</sheetData>")
        s.scales.forEachIndexed { i, rg ->
            append("<conditionalFormatting sqref=\"$rg\"><cfRule type=\"colorScale\" priority=\"${i + 1}\"><colorScale><cfvo type=\"num\" val=\"0\"/><cfvo type=\"num\" val=\"60\"/><cfvo type=\"num\" val=\"100\"/><color rgb=\"FFF4A6A6\"/><color rgb=\"FFFFE699\"/><color rgb=\"FFA9D8B0\"/></colorScale></cfRule></conditionalFormatting>")
        }
        append("<pageMargins left=\"0.5\" right=\"0.5\" top=\"0.6\" bottom=\"0.6\" header=\"0.3\" footer=\"0.3\"/>")
        if (s.charts.isNotEmpty()) append("<drawing r:id=\"rId1\"/>")
        append("</worksheet>")
    }

    private fun chartXml(ch: XChart) = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?><c:chartSpace xmlns:c="http://schemas.openxmlformats.org/drawingml/2006/chart" xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships"><c:roundedCorners val="0"/><c:chart>""")
        append("""<c:title><c:tx><c:rich><a:bodyPr/><a:p><a:pPr><a:defRPr sz="1200" b="1"/></a:pPr><a:r><a:rPr lang="tr-TR" sz="1200" b="1"/><a:t>${esc(ch.title)}</a:t></a:r></a:p></c:rich></c:tx><c:overlay val="0"/></c:title><c:autoTitleDeleted val="0"/><c:plotArea><c:layout/>""")
        if (ch.bar) append("""<c:barChart><c:barDir val="col"/><c:grouping val="clustered"/><c:varyColors val="0"/>""")
        else append("""<c:lineChart><c:grouping val="standard"/><c:varyColors val="0"/>""")
        ch.series.forEachIndexed { i, (name, vals) ->
            val col = COLORS[i % COLORS.size]
            append("<c:ser><c:idx val=\"$i\"/><c:order val=\"$i\"/><c:tx><c:strRef><c:f>${esc(name)}</c:f></c:strRef></c:tx>")
            if (ch.bar) append("<c:spPr><a:solidFill><a:srgbClr val=\"$col\"/></a:solidFill></c:spPr><c:invertIfNegative val=\"0\"/>")
            else append("<c:spPr><a:ln w=\"28575\" cap=\"rnd\"><a:solidFill><a:srgbClr val=\"$col\"/></a:solidFill><a:round/></a:ln></c:spPr><c:marker><c:symbol val=\"circle\"/><c:size val=\"5\"/><c:spPr><a:solidFill><a:srgbClr val=\"$col\"/></a:solidFill><a:ln><a:solidFill><a:srgbClr val=\"$col\"/></a:solidFill></a:ln></c:spPr></c:marker>")
            append("<c:cat><c:strRef><c:f>${esc(ch.cats)}</c:f></c:strRef></c:cat><c:val><c:numRef><c:f>${esc(vals)}</c:f></c:numRef></c:val>")
            if (!ch.bar) append("<c:smooth val=\"0\"/>")
            append("</c:ser>")
        }
        if (ch.bar) append("""<c:gapWidth val="80"/><c:axId val="500001"/><c:axId val="500002"/></c:barChart>""")
        else append("""<c:marker val="1"/><c:axId val="500001"/><c:axId val="500002"/></c:lineChart>""")
        append("""<c:catAx><c:axId val="500001"/><c:scaling><c:orientation val="minMax"/></c:scaling><c:delete val="0"/><c:axPos val="b"/><c:numFmt formatCode="General" sourceLinked="1"/><c:majorTickMark val="none"/><c:minorTickMark val="none"/><c:tickLblPos val="low"/><c:spPr><a:ln><a:solidFill><a:srgbClr val="BFBFBF"/></a:solidFill></a:ln></c:spPr><c:crossAx val="500002"/><c:crosses val="autoZero"/><c:auto val="1"/><c:lblAlgn val="ctr"/><c:lblOffset val="100"/><c:noMultiLvlLbl val="0"/></c:catAx>""")
        append("""<c:valAx><c:axId val="500002"/><c:scaling><c:orientation val="minMax"/></c:scaling><c:delete val="0"/><c:axPos val="l"/><c:majorGridlines><c:spPr><a:ln><a:solidFill><a:srgbClr val="EAEAEA"/></a:solidFill></a:ln></c:spPr></c:majorGridlines><c:numFmt formatCode="#,##0" sourceLinked="0"/><c:majorTickMark val="none"/><c:minorTickMark val="none"/><c:tickLblPos val="nextTo"/><c:spPr><a:ln><a:noFill/></a:ln></c:spPr><c:crossAx val="500001"/><c:crosses val="autoZero"/><c:crossBetween val="between"/></c:valAx>""")
        append("""</c:plotArea><c:legend><c:legendPos val="b"/><c:overlay val="0"/></c:legend><c:plotVisOnly val="1"/><c:dispBlanksAs val="gap"/></c:chart></c:chartSpace>""")
    }

    private val STYLES = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?><styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><numFmts count="4"><numFmt numFmtId="164" formatCode="0&quot;%&quot;"/><numFmt numFmtId="165" formatCode="#,##0 &quot;₺&quot;"/><numFmt numFmtId="166" formatCode="0.0"/><numFmt numFmtId="167" formatCode="dd.mm.yyyy"/></numFmts><fonts count="5"><font><sz val="11"/><name val="Calibri"/><family val="2"/></font><font><b/><sz val="11"/><color rgb="FFFFFFFF"/><name val="Calibri"/><family val="2"/></font><font><b/><sz val="16"/><color rgb="FF8E1B45"/><name val="Calibri"/><family val="2"/></font><font><b/><sz val="11"/><name val="Calibri"/><family val="2"/></font><font><i/><sz val="10"/><color rgb="FF808080"/><name val="Calibri"/><family val="2"/></font></fonts><fills count="4"><fill><patternFill patternType="none"/></fill><fill><patternFill patternType="gray125"/></fill><fill><patternFill patternType="solid"><fgColor rgb="FF8E1B45"/><bgColor indexed="64"/></patternFill></fill><fill><patternFill patternType="solid"><fgColor rgb="FFF6E7EC"/><bgColor indexed="64"/></patternFill></fill></fills><borders count="1"><border><left/><right/><top/><bottom/><diagonal/></border></borders><cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs><cellXfs count="11"><xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/><xf numFmtId="0" fontId="1" fillId="2" borderId="0" xfId="0" applyFont="1" applyFill="1"><alignment horizontal="center" vertical="center" wrapText="1"/></xf><xf numFmtId="164" fontId="0" fillId="0" borderId="0" xfId="0" applyNumberFormat="1"/><xf numFmtId="3" fontId="0" fillId="0" borderId="0" xfId="0" applyNumberFormat="1"/><xf numFmtId="165" fontId="0" fillId="0" borderId="0" xfId="0" applyNumberFormat="1"/><xf numFmtId="166" fontId="0" fillId="0" borderId="0" xfId="0" applyNumberFormat="1"/><xf numFmtId="167" fontId="0" fillId="0" borderId="0" xfId="0" applyNumberFormat="1"/><xf numFmtId="0" fontId="2" fillId="0" borderId="0" xfId="0" applyFont="1"/><xf numFmtId="0" fontId="3" fillId="3" borderId="0" xfId="0" applyFont="1" applyFill="1"/><xf numFmtId="0" fontId="3" fillId="0" borderId="0" xfId="0" applyFont="1"/><xf numFmtId="0" fontId="4" fillId="0" borderId="0" xfId="0" applyFont="1"/></cellXfs><cellStyles count="1"><cellStyle name="Normal" xfId="0" builtinId="0"/></cellStyles></styleSheet>"""
}
