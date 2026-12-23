# RupeeLens — Android Expense Tracker

A native **Kotlin + Jetpack Compose + Material 3 + Room + Jetpack Glance** Android app that tracks expenses across:

- **ICICI Bank Credit Cards** (Gmail alert emails, CSV statement import, Share-to-RupeeLens)
- **Axis Bank Credit Cards** (Gmail alert emails, CSV statement import, Share-to-RupeeLens)
- **PhonePe / UPI** (Gmail UPI debit alert emails, CSV statement import, Share-to-RupeeLens, Paste Alert)
- **Manual entries** (quick-add from the app or directly from your Home Screen Widget)

> **v1.0.1 is Play Protect & Work Profile–safe:** It only requests `INTERNET` and `ACCESS_NETWORK_STATE` — **no `READ_SMS`, `RECEIVE_SMS`, or Notification Listener permissions** — so it installs cleanly with Google Play Protect turned **ON**. *(The earlier `v1.0.0` release retains automatic SMS & notification listening if you ever need it on a non-MDM phone.)*

## Features

1. **Dashboard:** Monthly total spend, budget progress bar, today's spend, daily average, month-over-month delta, source cards (**ICICI / Axis / PhonePe**), 14-day bar chart, category donut chart, and recent expenses.
2. **History / Transactions:** Full search (merchant, reference ID, card last 4, notes), source & category filters, month navigation, date-grouped lists, and tap-to-edit/delete with original SMS/Gmail snippet preview.
3. **Insights:** 6-month stacked trend chart (Credit Cards vs UPI), Credit Card vs UPI split bar, top merchants leaderboard, and category breakdown.
4. **Home Screen Widgets (Jetpack Glance):**
   - **RupeeLens Expense Tracker (4×2 / resizable to 4×3):** Month total, budget progress bar, today's spend, ICICI/Axis/PhonePe breakdown, `Sync` button, `+ Add` shortcut, and recent expenses when expanded tall.
   - **RupeeLens Quick Glance (2×2):** Compact monthly spend, today's spend, budget bar, and `+` quick-add button.
5. **Smart Parsing & Deduplication:** Filters out OTPs, failed transactions, statements, and credit card bill payment confirmations (preventing double-counting), and deduplicates transactions imported from both SMS and Gmail.
6. **Privacy & Export:** All data stays locally on your phone in Room SQLite. Gmail OAuth tokens are stored with `EncryptedSharedPreferences`. Export all expenses to CSV anytime.

## Installing on Your Android Phone

### Option A: Install the APK directly on your phone
1. Download `app-debug.apk` to your Android phone.
2. Tap the downloaded APK → if prompted, allow **Install unknown apps** for your file manager/browser.
3. Open **RupeeLens**, go to **Dashboard → Sync SMS** (or **Connect → Grant SMS Access**) to scan your PhonePe, ICICI, and Axis SMS alerts.

### Option B: Install from your computer via USB (`adb`)
```bash
adb install -r app-debug.apk
```

## Adding the Home Screen Widget

- **From inside RupeeLens:** Go to **Connect → Home Screen Widgets → Pin 4×2 Widget** (or **Pin 2×2 Widget**).
- **Or manually:** Long-press an empty spot on your Android home screen → **Widgets** → **RupeeLens** → drag either widget onto your home screen.

## One-Time Gmail OAuth Setup (for ICICI & Axis Emails)

Google requires every Android app reading Gmail via OAuth to be registered in your own Google Cloud project:

1. Open [Google Cloud Console](https://console.cloud.google.com/) and create/select a project.
2. Go to **APIs & Services → Library** and enable **Gmail API**.
3. Go to **OAuth consent screen** → configure as External (Testing) and add your Gmail address as a Test User.
4. Go to **Credentials → Create Credentials → OAuth client ID → Android**.
5. Open **RupeeLens → Connect → Gmail Credit Card Alerts** and copy the displayed **Package name** (`com.rupeelens.tracker`) and **SHA-1 fingerprint** into the credential form.
6. Return to RupeeLens and tap **Connect Gmail** → allow read-only Gmail access.

*(Note: Even before setting up Gmail OAuth, you can use **Paste SMS or Email Alert** inside Connect to test or import any ICICI/Axis alert immediately, and SMS + PhonePe scanning works immediately with zero cloud setup.)*

## Building from Source

```bash
gradle testDebugUnitTest assembleDebug
# APK output: app/build/outputs/apk/debug/app-debug.apk
```
