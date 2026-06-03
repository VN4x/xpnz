# Expense Tracker (Android)

Personal expense counter for Android: scan receipts, import documents, or enter amounts manually. Syncs to your **PocketBase** server on Fedora over **Tailscale**.

## Features

- **Capture** — Camera → ML Kit OCR → editable form
- **Import** — Image, PDF (first 5 pages), or XML → OCR / text parse
- **Manual entry** — Full CRUD on all fields
- **Fields** — Row #, date, doc number, vendor, reference tag, amount ex VAT, VAT, total inc VAT
- **Tags** — Optional “save to dropdown” (car, materials, …)
- **Search** — Vendor, tag, doc number, date range
- **Reports** — Daily / weekly / monthly / yearly / custom; prominent ex-VAT and inc-VAT totals; per-vendor breakdown; share, export, print

## Build

1. Install [Android Studio](https://developer.android.com/studio) (Ladybug or newer).
2. Open this repo as a Gradle project.
3. Run on device or emulator (API 26+).

```bash
./gradlew :app:assembleDebug
```

## Configure backend

See [pocketbase/README.md](pocketbase/README.md). In the app: **Settings** → Server URL (Tailscale IP, e.g. `http://100.64.0.5:8090`) → Login.

## Project layout

```
app/                    # Android (Kotlin, Compose, Room, ML Kit)
pocketbase/             # Server setup notes
```

## OCR note

OCR uses heuristics (dates, amounts, invoice numbers). Always review the edit screen before saving.

## License

Private / personal use.
