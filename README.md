# INC CRM — Android

A native Android app (Kotlin + Jetpack Compose) built from the single-file
`INCCRM.html` browser CRM. It runs completely offline, keeps everything in a
file inside the app's private storage, and ships as a normal installable APK.

The original HTML app is kept in [`legacy/INCCRM.html`](legacy/INCCRM.html) for
reference — the Android build does not use it at runtime.

---

## Version 2.0 — insurance CRM rebuild

The first Android build was a straight port. Version 2 is designed around the
job: turning a retail sales export into an insurance calling list.

**Customer = one mobile number.** Every bill in the sheet is grouped by the
customer's 10-digit number, so 5,427 sales rows from one outlet become 3,660
customers, each with a lifetime spend and a purchase history. Buying twice does
not create two records.

**Import that cannot corrupt data**
- Streaming SAX parser — a 5,000-row workbook is read without building a DOM
- Runs on a background thread with a real progress bar, so the app never freezes
- Column guessing understands retail exports: "Customer Name" wins over
  "Product Name", and salesman/branch columns can never become the customer
- Re-importing the same file adds nothing: bills are matched on
  bill number + date + product + amount
- A snapshot is taken before each import, so "Undo last import" is one tap
- Excel serial dates (46115) are converted to real dates

**Insurance pipeline** replaces the old call statuses: New → Contacted →
Interested → Follow-up → Policy sold → Not interested, with a funnel on the
dashboard and policy fields (number, insurer, plan, premium, sum assured,
renewal) on each customer.

**Screens**
- Dashboard — KPI cards, pipeline funnel, top customers by spend
- Customers — search across name, phone, product and bill; stage chips; sort by
  spend, recency or purchase count
- Import — pick file → review mapping → progress → summary with undo
- Settings — export, backup, restore, undo import, delete all

---

## Install

The signed APK is in [`dist/INC-CRM-v1.0.apk`](dist/INC-CRM-v1.0.apk).

1. Copy it to the phone (or download it directly on the phone).
2. Open it and allow "Install unknown apps" for your browser or file manager.
3. It installs as **INC CRM**, package `com.swamendu.incrm`.

Minimum Android 7.0 (API 24). No permissions are requested: contacts, files and
network are never touched, and file import/export goes through the system file
picker.

> The APK is signed with a self-signed release key. Keep the key safe — Android
> only accepts updates signed with the same key.

---

## What it does

**Customers**
- Name, phone, address, purchased value, call status, lead source
- Insurance fields: policy number, insurer, product/plan, premium, sum assured,
  renewal date (with "due within 30 days" and "overdue" warnings)
- Per-customer notes timeline and an activity log (status changes, merges, edits)
- Quick actions: WhatsApp, call, SMS, Google Maps
- Duplicate detection on phone (last 10 digits, so `+91…` matches) and on name

**Money**
- The purchased value can be a formula: `5000 + 3000`, or `1.5 Lakh`, `2 Cr`,
  `75k`, `₹12,000/-` — all parsed correctly
- Merging never adds the same amount twice, so re-importing a sheet is safe
- Dashboard strip: leads, total value, total premium, hot leads, renewals due in
  30 days, overdue renewals

**Import**
- Reads real `.xlsx` files (zip + XML, no external library)
- Header row is detected automatically, then you map columns by hand with a
  sample value shown for each
- Unmapped columns are preserved as "extra" fields on the customer
- Existing customers are merged, not duplicated

**Export / backup**
- Excel (`.xlsx`) or PDF, filtered by status, with selectable columns
- Full JSON backup **and restore** (the HTML version could only write backups)
- Restore also accepts the old browser CRM's `localStorage` JSON export, so
  existing data migrates across: `feedbacks` become notes, `extra` survives

**Layout**
- One codebase, any screen: phones get stacked cards, tablets and landscape get a
  two-pane list + detail layout
- Follows the system light/dark setting

---

## Build

Requirements: JDK 17 and Android Studio (or the Android SDK + Gradle 8.7+).

```bash
# Debug build
./gradlew :app:assembleDebug

# Release build (signed only if incrm.keystore exists in the project root)
./gradlew :app:assembleRelease
```

Signing is optional. If `incrm.keystore` is present in the project root it is
used for release builds; passwords and alias are read from the environment
(`INCRM_STORE_PASSWORD`, `INCRM_KEY_ALIAS`, `INCRM_KEY_PASSWORD`). No key is
committed to this repository.

Stack: AGP 8.5.2 · Kotlin 2.0.21 · Compose BOM 2024.10.01 · compileSdk 35 ·
minSdk 24 · targetSdk 35.

### Project layout

```
app/src/main/java/com/swamendu/incrm/
  Model.kt        data classes, money parser, dates, filtering, totals
  Store.kt        JSON persistence (atomic write) + legacy import
  Xlsx.kt         dependency-free .xlsx reader and writer
  Pdf.kt          PDF table export via android.graphics.pdf
  MainActivity.kt entry point
  ui/
    App.kt        app state, navigation, top bar, dialogs
    ListPane.kt   search, filters, totals, customer list, pagination
    DetailPane.kt policy, notes, activity
    EditorPane.kt add/edit form with duplicate merge
    ImportPane.kt column mapping and merge
    ExportSheet.kt export options
    Theme.kt      colours and typography
    Ui.kt         shared components
    Icons.kt      hand-built vectors (no icon dependency)
```

### Tests

The pure logic (money parsing, merge dedupe, phone matching, date handling,
filtering, totals, and the xlsx reader/writer) is covered by a JVM test harness
that ran during development against real Excel files produced by `openpyxl`.
It is not wired into Gradle in this repo.

---

## Differences from the HTML version

| | HTML CRM | This app |
|---|---|---|
| Storage | `localStorage`, ~5 MB, cleared with browser data | private JSON file, atomic writes |
| Backup | write-only JSON download | backup **and** restore, plus legacy migration |
| Re-import | doubled the value every time | duplicate amounts ignored |
| Values | digits only (`1.5 Lakh` → 1.5) | Lakh / Cr / K aware |
| WhatsApp | `wa.me/91` + digits, broke on `+91` numbers | country code handled once |
| Notes | display-string dates | real timestamps, sortable |
| Status change | silent | written to the activity log |
| Policy data | none (only via imported columns) | first-class fields |
| Offline | needed CDN for Tailwind/SheetJS/jsPDF | everything bundled in the APK |
| Escaping | raw HTML injection from sheet cells | native UI, no markup |

---

## Notes

- All data lives on the device. Uninstalling the app deletes it — take a backup
  first if that matters.
- The PDF export uses the platform renderer; Excel export writes a standard
  single-sheet workbook that opens in Excel, LibreOffice and Google Sheets.
