// Bağımlılıksız .xlsx yazıcı — Android data/Xlsx.kt ile aynı çıktı (sayı, metin, formül, tarih, biçim, renk skalası, grafik).
export const XStyle = { NONE: 0, HEAD: 1, PCT: 2, INT: 3, TL: 4, DEC: 5, DATE: 6, TITLE: 7, GROUP: 8, BOLD: 9, MUTED: 10 };
export class F { constructor(formula, cached = null) { this.formula = formula; this.cached = cached; } }
export class XDate { constructor(s) { this.s = s; } } // "yyyy-mm-dd"

export class XSheet {
  constructor(name) { this.name = name; this.cells = new Map(); this.widths = new Map(); this.scales = []; this.charts = []; this.freezeRow = 0; this.freezeCol = 0; }
  set(r, c, value, style = 0) {
    if ((value === null || value === undefined) && style === 0) return;
    if (!this.cells.has(r)) this.cells.set(r, new Map());
    this.cells.get(r).set(c, [value ?? "", style]);
  }
  width(c, w) { this.widths.set(c, w); }
  colorScale(range) { this.scales.push(range); }
  chart(ch) { this.charts.push(ch); }
}

export function colName(c) { let n = c + 1, s = ""; while (n > 0) { const m = (n - 1) % 26; s = String.fromCharCode(65 + m) + s; n = Math.floor((n - 1) / 26); } return s; }
export const ref = (r, c) => `${colName(c)}${r + 1}`;
export function absRef(sheet, r1, c1, r2 = r1, c2 = c1) { const a = `'${sheet}'!$${colName(c1)}$${r1 + 1}`; return r1 === r2 && c1 === c2 ? a : `${a}:$${colName(c2)}$${r2 + 1}`; }
const esc = (s) => String(s).replace(/[&<>"]/g, (ch) => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;" }[ch])).replace(/[\u0000-\u0008\u000B\u000C\u000E-\u001F]/g, " ");
/** Kotlin Double.toString ile aynı: tam sayılar ".0"suz (num), diğerleri en kısa gösterim. */
function num(d) {
  if (Number.isInteger(d) && Math.abs(d) < 1e15) return String(d);
  const s = String(d);
  if (/e/.test(s)) { const [m, e] = s.split("e"); const mm = m.includes(".") ? m : m + ".0"; return `${mm}E${Number(e)}`; }
  if (Math.abs(d) >= 1e7) { const e = Math.floor(Math.log10(Math.abs(d))); let m = String(d / 10 ** e); if (!m.includes(".")) m += ".0"; return `${m}E${e}`; }
  if (Math.abs(d) < 1e-3 && d !== 0) { const e = Math.floor(Math.log10(Math.abs(d))); let m = String(+(d / 10 ** e).toPrecision(15)); if (!m.includes(".")) m += ".0"; return `${m}E${e}`; }
  return s;
}
const EPOCH = Date.UTC(1899, 11, 30);
const serial = (s) => { const [y, m, d] = s.split("-").map(Number); return Math.round((Date.UTC(y, m - 1, d) - EPOCH) / 86400000); };
const COLORS = ["C2185B", "7E57C2", "F5A623", "26A69A", "5C6BC0"];

function sheetXml(s) {
  let o = '<?xml version="1.0" encoding="UTF-8" standalone="yes"?><worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">';
  o += '<sheetViews><sheetView workbookViewId="0" showGridLines="0">';
  if (s.freezeRow > 0 || s.freezeCol > 0) {
    const pane = s.freezeRow > 0 && s.freezeCol > 0 ? "bottomRight" : s.freezeRow > 0 ? "bottomLeft" : "topRight";
    o += "<pane"; if (s.freezeCol > 0) o += ` xSplit="${s.freezeCol}"`; if (s.freezeRow > 0) o += ` ySplit="${s.freezeRow}"`;
    o += ` topLeftCell="${ref(s.freezeRow, s.freezeCol)}" activePane="${pane}" state="frozen"/>`;
  }
  o += '</sheetView></sheetViews><sheetFormatPr defaultRowHeight="15"/>';
  if (s.widths.size) { o += "<cols>"; for (const [c, w] of [...s.widths].sort((a, b) => a[0] - b[0])) o += `<col min="${c + 1}" max="${c + 1}" width="${Number.isInteger(w) ? w + ".0" : w}" customWidth="1"/>`; o += "</cols>"; }
  o += "<sheetData>";
  for (const [r, row] of [...s.cells].sort((a, b) => a[0] - b[0])) {
    o += `<row r="${r + 1}">`;
    for (const [c, [v, st]] of [...row].sort((a, b) => a[0] - b[0])) {
      const a = ref(r, c), sAttr = st !== 0 ? ` s="${st}"` : "";
      if (v instanceof F) o += `<c r="${a}"${sAttr}><f>${esc(v.formula)}</f>${v.cached != null && Number.isFinite(v.cached) ? `<v>${num(v.cached)}</v>` : ""}</c>`;
      else if (typeof v === "number") o += Number.isFinite(v) ? `<c r="${a}"${sAttr}><v>${num(v)}</v></c>` : `<c r="${a}"${sAttr}/>`;
      else if (v instanceof XDate) o += `<c r="${a}" s="${st === 0 ? XStyle.DATE : st}"><v>${serial(v.s)}</v></c>`;
      else { const t = String(v); o += t === "" ? `<c r="${a}"${sAttr}/>` : `<c r="${a}"${sAttr} t="inlineStr"><is><t xml:space="preserve">${esc(t)}</t></is></c>`; }
    }
    o += "</row>";
  }
  o += "</sheetData>";
  s.scales.forEach((rg, i) => { o += `<conditionalFormatting sqref="${rg}"><cfRule type="colorScale" priority="${i + 1}"><colorScale><cfvo type="num" val="0"/><cfvo type="num" val="60"/><cfvo type="num" val="100"/><color rgb="FFF4A6A6"/><color rgb="FFFFE699"/><color rgb="FFA9D8B0"/></colorScale></cfRule></conditionalFormatting>`; });
  o += '<pageMargins left="0.5" right="0.5" top="0.6" bottom="0.6" header="0.3" footer="0.3"/>';
  if (s.charts.length) o += '<drawing r:id="rId1"/>';
  return o + "</worksheet>";
}

function chartXml(ch) {
  let o = '<?xml version="1.0" encoding="UTF-8" standalone="yes"?><c:chartSpace xmlns:c="http://schemas.openxmlformats.org/drawingml/2006/chart" xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships"><c:roundedCorners val="0"/><c:chart>';
  o += `<c:title><c:tx><c:rich><a:bodyPr/><a:p><a:pPr><a:defRPr sz="1200" b="1"/></a:pPr><a:r><a:rPr lang="tr-TR" sz="1200" b="1"/><a:t>${esc(ch.title)}</a:t></a:r></a:p></c:rich></c:tx><c:overlay val="0"/></c:title><c:autoTitleDeleted val="0"/><c:plotArea><c:layout/>`;
  o += ch.bar ? '<c:barChart><c:barDir val="col"/><c:grouping val="clustered"/><c:varyColors val="0"/>' : '<c:lineChart><c:grouping val="standard"/><c:varyColors val="0"/>';
  ch.series.forEach(([name, vals], i) => {
    const col = COLORS[i % COLORS.length];
    o += `<c:ser><c:idx val="${i}"/><c:order val="${i}"/><c:tx><c:strRef><c:f>${esc(name)}</c:f></c:strRef></c:tx>`;
    o += ch.bar ? `<c:spPr><a:solidFill><a:srgbClr val="${col}"/></a:solidFill></c:spPr><c:invertIfNegative val="0"/>`
      : `<c:spPr><a:ln w="28575" cap="rnd"><a:solidFill><a:srgbClr val="${col}"/></a:solidFill><a:round/></a:ln></c:spPr><c:marker><c:symbol val="circle"/><c:size val="5"/><c:spPr><a:solidFill><a:srgbClr val="${col}"/></a:solidFill><a:ln><a:solidFill><a:srgbClr val="${col}"/></a:solidFill></a:ln></c:spPr></c:marker>`;
    o += `<c:cat><c:strRef><c:f>${esc(ch.cats)}</c:f></c:strRef></c:cat><c:val><c:numRef><c:f>${esc(vals)}</c:f></c:numRef></c:val>`;
    if (!ch.bar) o += '<c:smooth val="0"/>';
    o += "</c:ser>";
  });
  o += ch.bar ? '<c:gapWidth val="80"/><c:axId val="500001"/><c:axId val="500002"/></c:barChart>' : '<c:marker val="1"/><c:axId val="500001"/><c:axId val="500002"/></c:lineChart>';
  o += '<c:catAx><c:axId val="500001"/><c:scaling><c:orientation val="minMax"/></c:scaling><c:delete val="0"/><c:axPos val="b"/><c:numFmt formatCode="General" sourceLinked="1"/><c:majorTickMark val="none"/><c:minorTickMark val="none"/><c:tickLblPos val="low"/><c:spPr><a:ln><a:solidFill><a:srgbClr val="BFBFBF"/></a:solidFill></a:ln></c:spPr><c:crossAx val="500002"/><c:crosses val="autoZero"/><c:auto val="1"/><c:lblAlgn val="ctr"/><c:lblOffset val="100"/><c:noMultiLvlLbl val="0"/></c:catAx>';
  o += '<c:valAx><c:axId val="500002"/><c:scaling><c:orientation val="minMax"/></c:scaling><c:delete val="0"/><c:axPos val="l"/><c:majorGridlines><c:spPr><a:ln><a:solidFill><a:srgbClr val="EAEAEA"/></a:solidFill></a:ln></c:spPr></c:majorGridlines><c:numFmt formatCode="#,##0" sourceLinked="0"/><c:majorTickMark val="none"/><c:minorTickMark val="none"/><c:tickLblPos val="nextTo"/><c:spPr><a:ln><a:noFill/></a:ln></c:spPr><c:crossAx val="500001"/><c:crosses val="autoZero"/><c:crossBetween val="between"/></c:valAx>';
  return o + '</c:plotArea><c:legend><c:legendPos val="b"/><c:overlay val="0"/></c:legend><c:plotVisOnly val="1"/><c:dispBlanksAs val="gap"/></c:chart></c:chartSpace>';
}

const STYLES = `<?xml version="1.0" encoding="UTF-8" standalone="yes"?><styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><numFmts count="4"><numFmt numFmtId="164" formatCode="0&quot;%&quot;"/><numFmt numFmtId="165" formatCode="#,##0 &quot;₺&quot;"/><numFmt numFmtId="166" formatCode="0.0"/><numFmt numFmtId="167" formatCode="dd.mm.yyyy"/></numFmts><fonts count="5"><font><sz val="11"/><name val="Calibri"/><family val="2"/></font><font><b/><sz val="11"/><color rgb="FFFFFFFF"/><name val="Calibri"/><family val="2"/></font><font><b/><sz val="16"/><color rgb="FF8E1B45"/><name val="Calibri"/><family val="2"/></font><font><b/><sz val="11"/><name val="Calibri"/><family val="2"/></font><font><i/><sz val="10"/><color rgb="FF808080"/><name val="Calibri"/><family val="2"/></font></fonts><fills count="4"><fill><patternFill patternType="none"/></fill><fill><patternFill patternType="gray125"/></fill><fill><patternFill patternType="solid"><fgColor rgb="FF8E1B45"/><bgColor indexed="64"/></patternFill></fill><fill><patternFill patternType="solid"><fgColor rgb="FFF6E7EC"/><bgColor indexed="64"/></patternFill></fill></fills><borders count="1"><border><left/><right/><top/><bottom/><diagonal/></border></borders><cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs><cellXfs count="11"><xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/><xf numFmtId="0" fontId="1" fillId="2" borderId="0" xfId="0" applyFont="1" applyFill="1"><alignment horizontal="center" vertical="center" wrapText="1"/></xf><xf numFmtId="164" fontId="0" fillId="0" borderId="0" xfId="0" applyNumberFormat="1"/><xf numFmtId="3" fontId="0" fillId="0" borderId="0" xfId="0" applyNumberFormat="1"/><xf numFmtId="165" fontId="0" fillId="0" borderId="0" xfId="0" applyNumberFormat="1"/><xf numFmtId="166" fontId="0" fillId="0" borderId="0" xfId="0" applyNumberFormat="1"/><xf numFmtId="167" fontId="0" fillId="0" borderId="0" xfId="0" applyNumberFormat="1"/><xf numFmtId="0" fontId="2" fillId="0" borderId="0" xfId="0" applyFont="1"/><xf numFmtId="0" fontId="3" fillId="3" borderId="0" xfId="0" applyFont="1" applyFill="1"/><xf numFmtId="0" fontId="3" fillId="0" borderId="0" xfId="0" applyFont="1"/><xf numFmtId="0" fontId="4" fillId="0" borderId="0" xfId="0" applyFont="1"/></cellXfs><cellStyles count="1"><cellStyle name="Normal" xfId="0" builtinId="0"/></cellStyles></styleSheet>`;

/** Dosyaları [yol, metin] olarak üretir (test ve zip için). */
export function xlsxFiles(sheets) {
  const files = [];
  const put = (p, t) => files.push([p, t]);
  let chartNo = 0; const chartPaths = [], drawingPaths = [];
  put("_rels/.rels", '<?xml version="1.0" encoding="UTF-8" standalone="yes"?>\n<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/></Relationships>');
  put("xl/workbook.xml", '<?xml version="1.0" encoding="UTF-8" standalone="yes"?><workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships"><sheets>'
    + sheets.map((s, i) => `<sheet name="${esc(s.name)}" sheetId="${i + 1}" r:id="rId${i + 1}"/>`).join("") + '</sheets><calcPr calcId="191029" fullCalcOnLoad="1"/></workbook>');
  put("xl/_rels/workbook.xml.rels", '<?xml version="1.0" encoding="UTF-8" standalone="yes"?><Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">'
    + sheets.map((_, i) => `<Relationship Id="rId${i + 1}" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet${i + 1}.xml"/>`).join("")
    + `<Relationship Id="rId${sheets.length + 1}" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/></Relationships>`);
  put("xl/styles.xml", STYLES);
  sheets.forEach((s, si) => {
    const n = si + 1;
    put(`xl/worksheets/sheet${n}.xml`, sheetXml(s));
    if (!s.charts.length) return;
    put(`xl/worksheets/_rels/sheet${n}.xml.rels`, `<?xml version="1.0" encoding="UTF-8" standalone="yes"?><Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/drawing" Target="../drawings/drawing${n}.xml"/></Relationships>`);
    drawingPaths.push(`/xl/drawings/drawing${n}.xml`);
    let rels = '<?xml version="1.0" encoding="UTF-8" standalone="yes"?><Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">';
    let dr = '<?xml version="1.0" encoding="UTF-8" standalone="yes"?><xdr:wsDr xmlns:xdr="http://schemas.openxmlformats.org/drawingml/2006/spreadsheetDrawing" xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main">';
    s.charts.forEach((ch, ci) => {
      chartNo++;
      put(`xl/charts/chart${chartNo}.xml`, chartXml(ch));
      chartPaths.push(`/xl/charts/chart${chartNo}.xml`);
      rels += `<Relationship Id="rId${ci + 1}" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/chart" Target="../charts/chart${chartNo}.xml"/>`;
      dr += `<xdr:twoCellAnchor><xdr:from><xdr:col>${ch.fromCol}</xdr:col><xdr:colOff>0</xdr:colOff><xdr:row>${ch.fromRow}</xdr:row><xdr:rowOff>0</xdr:rowOff></xdr:from><xdr:to><xdr:col>${ch.toCol}</xdr:col><xdr:colOff>0</xdr:colOff><xdr:row>${ch.toRow}</xdr:row><xdr:rowOff>0</xdr:rowOff></xdr:to><xdr:graphicFrame macro=""><xdr:nvGraphicFramePr><xdr:cNvPr id="${ci + 2}" name="Grafik ${ci + 1}"/><xdr:cNvGraphicFramePr/></xdr:nvGraphicFramePr><xdr:xfrm><a:off x="0" y="0"/><a:ext cx="0" cy="0"/></xdr:xfrm><a:graphic><a:graphicData uri="http://schemas.openxmlformats.org/drawingml/2006/chart"><c:chart xmlns:c="http://schemas.openxmlformats.org/drawingml/2006/chart" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships" r:id="rId${ci + 1}"/></a:graphicData></a:graphic></xdr:graphicFrame><xdr:clientData/></xdr:twoCellAnchor>`;
    });
    put(`xl/drawings/_rels/drawing${n}.xml.rels`, rels + "</Relationships>");
    put(`xl/drawings/drawing${n}.xml`, dr + "</xdr:wsDr>");
  });
  put("[Content_Types].xml", '<?xml version="1.0" encoding="UTF-8" standalone="yes"?><Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types"><Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/><Default Extension="xml" ContentType="application/xml"/><Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/><Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>'
    + sheets.map((_, i) => `<Override PartName="/xl/worksheets/sheet${i + 1}.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>`).join("")
    + drawingPaths.map((p) => `<Override PartName="${p}" ContentType="application/vnd.openxmlformats-officedocument.drawing+xml"/>`).join("")
    + chartPaths.map((p) => `<Override PartName="${p}" ContentType="application/vnd.openxmlformats-officedocument.drawingml.chart+xml"/>`).join("") + "</Types>");
  return files;
}

/* ---- En küçük zip (sıkıştırmasız; Excel ve LibreOffice açar) ---- */
const CRC = (() => { const t = new Uint32Array(256); for (let n = 0; n < 256; n++) { let c = n; for (let k = 0; k < 8; k++) c = c & 1 ? 0xEDB88320 ^ (c >>> 1) : c >>> 1; t[n] = c >>> 0; } return t; })();
const crc32 = (b) => { let c = 0xFFFFFFFF; for (let i = 0; i < b.length; i++) c = CRC[(c ^ b[i]) & 0xFF] ^ (c >>> 8); return (c ^ 0xFFFFFFFF) >>> 0; };
export function zip(files) {
  const enc = new TextEncoder(), parts = [], central = [];
  let off = 0;
  for (const [name, text] of files) {
    const nb = enc.encode(name), data = typeof text === "string" ? enc.encode(text) : text, crc = crc32(data);
    const h = new DataView(new ArrayBuffer(30));
    h.setUint32(0, 0x04034b50, true); h.setUint16(4, 20, true); h.setUint16(6, 0x0800, true); h.setUint16(8, 0, true);
    h.setUint16(10, 0, true); h.setUint16(12, 0x21, true); h.setUint32(14, crc, true); h.setUint32(18, data.length, true); h.setUint32(22, data.length, true);
    h.setUint16(26, nb.length, true); h.setUint16(28, 0, true);
    parts.push(new Uint8Array(h.buffer), nb, data);
    const c = new DataView(new ArrayBuffer(46));
    c.setUint32(0, 0x02014b50, true); c.setUint16(4, 20, true); c.setUint16(6, 20, true); c.setUint16(8, 0x0800, true); c.setUint16(10, 0, true);
    c.setUint16(12, 0, true); c.setUint16(14, 0x21, true); c.setUint32(16, crc, true); c.setUint32(20, data.length, true); c.setUint32(24, data.length, true);
    c.setUint16(28, nb.length, true); c.setUint32(42, off, true);
    central.push(new Uint8Array(c.buffer), nb);
    off += 30 + nb.length + data.length;
  }
  const csize = central.reduce((a, b) => a + b.length, 0);
  const e = new DataView(new ArrayBuffer(22));
  e.setUint32(0, 0x06054b50, true); e.setUint16(8, files.length, true); e.setUint16(10, files.length, true); e.setUint32(12, csize, true); e.setUint32(16, off, true);
  const all = [...parts, ...central, new Uint8Array(e.buffer)];
  const out = new Uint8Array(all.reduce((a, b) => a + b.length, 0)); let p = 0; for (const a of all) { out.set(a, p); p += a.length; }
  return out;
}
export const xlsx = (sheets) => zip(xlsxFiles(sheets));
