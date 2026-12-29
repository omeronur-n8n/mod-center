// Windows .exe'ye simge ve sürüm bilgisini yazar (wine/rcedit gerektirmez).
// Kullanım: node build/seticon.mjs <exe> <ico> <sürüm>
import fs from "node:fs";
import * as ResEdit from "resedit";
const [exe, ico, ver] = process.argv.slice(2);
const data = fs.readFileSync(exe);
const pe = ResEdit.NtExecutable.from(data, { ignoreCert: true });
const res = ResEdit.NtExecutableResource.from(pe);
const iconFile = ResEdit.Data.IconFile.from(fs.readFileSync(ico));
const groups = ResEdit.Resource.IconGroupEntry.fromEntries(res.entries);
const gid = groups.length ? groups[0].id : 1, lang = groups.length ? groups[0].lang : 1033;
ResEdit.Resource.IconGroupEntry.replaceIconsForResource(res.entries, gid, lang, iconFile.icons.map((i) => i.data));
const vi = ResEdit.Resource.VersionInfo.fromEntries(res.entries)[0];
if (vi) {
  const [a, b, c] = ver.split(".").map(Number);
  vi.setFileVersion(a, b, c, 0, 1033); vi.setProductVersion(a, b, c, 0, 1033);
  vi.setStringValues({ lang: 1033, codepage: 1200 }, { FileDescription: "Gelisio", ProductName: "Gelisio", CompanyName: "Ömer Onur", FileVersion: ver, ProductVersion: ver, LegalCopyright: "© 2026 Ömer Onur" });
  vi.outputToResourceEntries(res.entries);
}
res.outputResource(pe);
fs.writeFileSync(exe, Buffer.from(pe.generate()));
console.log("simge yazıldı:", exe);
