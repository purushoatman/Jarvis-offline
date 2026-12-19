# JARVIS Offline Android v2

This project adds local Android actions to the offline starter.

## Commands
- `set alarm for 6 AM` or `wake me at 6:30 PM` — asks the Android Clock app to create an alarm; Clock may show its own confirmation UI.
- `disable alarm` / `show alarms` — opens the Clock app's alarm list. Android does not let an ordinary third-party app reliably disable arbitrary alarms created by another app.
- `open WhatsApp` / `open Instagram` — launches a matching installed app when Android exposes it to the app.
- `play my music` / `open music` — asks Android for the default music app, then falls back to a launcher app whose name contains “music”.
- `call Alex` — looks up the contact and opens the dialer with the number. User taps Call.
- `send msg to Alex saying Hello` — opens the SMS app with recipient and draft. User reviews and taps Send.
- `enable DND` / `disable DND` — requires the user to grant Notification Policy Access in Android settings first.
- `what time is it` / `what is the date` — reads the local device time/date.

## Safety and Android restrictions
- Calls and messages are not sent automatically; the dialer/SMS app is opened for user review.
- READ_CONTACTS and RECORD_AUDIO are requested at runtime.
- DND requires special user-granted Notification Policy Access.
- Third-party apps cannot toggle every Quick Settings tile. This app only implements DND; other system tiles require user interaction with Android settings.
- Disabling arbitrary alarms created by the Clock app is not reliably available through public Android APIs; JARVIS opens the alarm list instead.
- Speech recognition uses Android's service with `EXTRA_PREFER_OFFLINE`. This is only a preference, not a guarantee. Offline English language data must be available on the device.
- This is an offline command assistant, not a local Claude model. Claude requires internet and is not included.

## Build
Open in Android Studio, sync Gradle using JDK 17, then Build > Build APK(s).
