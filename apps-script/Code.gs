// গুগল শিট → Extensions → Apps Script → এই কোড পেস্ট → KEY বদলান → Deploy → New deployment → Web app
// Execute as: Me | Who has access: Anyone → Deploy → প্রথমবার অনুমতি (Sheets + Drive) দিন → URL কপি করে অ্যাপে বসান
const KEY = 'আপনার-গোপন-কী';            // অ্যাপের "সিক্রেট কী" এর সাথে হুবহু এক রাখুন
const FILE = 'expense-tracker-backup.json'; // গুগল ড্রাইভে এই নামে ব্যাকআপ ফাইল থাকবে

function out(o) { return ContentService.createTextOutput(JSON.stringify(o)).setMimeType(ContentService.MimeType.JSON); }
function sh(n) { const s = SpreadsheetApp.getActive(); return s.getSheetByName(n) || s.insertSheet(n); }
function drive() { const it = DriveApp.getFilesByName(FILE); return it.hasNext() ? it.next() : null; }

function doPost(e) {
  try {
    const b = JSON.parse(e.postData.contents);
    if (b.key !== KEY) return out({ ok: false, err: 'কী মেলেনি' });
    const d = b.data, cn = b.cn || {}, json = JSON.stringify(d);

    const x = sh('খরচ'); x.clear();
    x.getRange(1, 1, 1, 4).setValues([['তারিখ', 'ক্যাটাগরি', 'পরিমাণ', 'নোট']]);
    if (d.exp.length) x.getRange(2, 1, d.exp.length, 4).setValues(d.exp.map(r => [r.date, cn[r.cat] || 'অন্যান্য', r.amt, r.note]));

    const y = sh('দেনা-পাওনা'); y.clear();
    y.getRange(1, 1, 1, 7).setValues([['ধরন', 'নাম', 'পরিমাণ', 'তারিখ', 'পরিশোধের তারিখ', 'পরিশোধিত', 'নোট']]);
    if (d.debts.length) y.getRange(2, 1, d.debts.length, 7).setValues(d.debts.map(r => [
      r.type == 'given' ? 'ধার দেওয়া' : 'ধার নেওয়া', r.name, r.amt, r.date, r.due, r.paid ? 'হ্যাঁ' : 'না', r.note]));

    const k = sh('ব্যাংক'); k.clear();
    k.getRange(1, 1, 1, 3).setValues([['ব্যাংক', 'জমা', 'নোট']]);
    const bk = d.banks || [];
    if (bk.length) k.getRange(2, 1, bk.length, 3).setValues(bk.map(r => [r.name, r.bal, r.note]));

    const z = sh('_backup'); z.clear();
    const ch = json.match(/[\s\S]{1,40000}/g) || [''];
    z.getRange(1, 1, ch.length, 1).setValues(ch.map(c => [c]));

    const f = drive();                       // গুগল ড্রাইভ ব্যাকআপ
    if (f) f.setContent(json); else DriveApp.createFile(FILE, json, MimeType.PLAIN_TEXT);
    return out({ ok: true });
  } catch (er) { return out({ ok: false, err: String(er) }); }
}

function doGet(e) {
  if (e.parameter.key !== KEY) return out({ ok: false, err: 'কী মেলেনি' });
  const z = sh('_backup');
  let v = z.getLastRow() ? z.getRange(1, 1, z.getLastRow(), 1).getValues().map(r => r[0]).join('') : '';
  if (!v) { const f = drive(); if (f) v = f.getBlob().getDataAsString(); }
  return v ? out({ ok: true, data: JSON.parse(v) }) : out({ ok: false, err: 'কোনো ব্যাকআপ নেই' });
}
