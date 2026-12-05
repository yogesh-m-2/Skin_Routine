# Skin Routine (Android)

An alarm-style reminder app for the 8-week acne plan.

## Features
- Morning and night alarms that ring like an alarm (and can show over the lock screen)
- Notification buttons: **✓ Applied**, **⏰ Later (30 min)**, **✕ Skip today**
- In the app, "Later" offers 15 min / 30 min / 1 hr / 2 hrs
- The plan is built in: B-Diff A on Mon/Wed/Fri, niacinamide from week 2, Demelan on Tue/Thu/Sat from week 3
- **Wash-off timer:** when you mark B-Diff A as applied, it reminds you to wash it off 1 hour later
- Tips on every alarm (keep the gel off your beard and eyebrows, sunscreen, a Sunday progress photo)
- Banners for week changes, the week 8 review and maintenance mode
- Daily skin notes, a streak, progress counts, a this-week grid, history, and sharing the log
- Settings: alarm times, plan start date, "keep ringing until I answer"
- Alarms come back after a phone restart

## Build an APK with GitHub (no computer setup needed)
1. Create a new GitHub repository and upload everything in this folder, including the `.github` folder.
2. Open the **Actions** tab. The "Build APK" workflow runs on its own; you can also start it with **Run workflow**.
3. When it finishes, open the run and download **SkinRoutine-apk**. Unzip it to get `app-debug.apk`.
4. On your phone, open the APK and allow "Install unknown apps" when asked.

## Build with Android Studio
Open this folder in Android Studio, then choose **Build → Build APK(s)**.

## After installing
- Allow notifications when the app asks.
- Settings → "Open battery & app settings" → set battery usage to **Unrestricted**, so alarms aren't delayed.
- Press **Test alarm** once to check that it rings.
