# Changelog

Newest first. Each `## version` section becomes the notes of that release.
When the version in `app/build.gradle.kts` changes, add a section here with the same number.

## 0.18
- New in Settings, one group for WhatsApp and one for Telegram. Each has Forward chats (the whole app on or off) and **New chats start on**. Turn the second one off and a chat that messages you for the first time waits in Chats, switched off, until you switch it on. Chats you already have are not touched.
- Every switch now slides and changes colour visibly, with a light tap you can feel. On Home the card fades to a quiet grey-green while forwarding is paused.
- A chat no longer jumps to another place in the list the moment you switch it. Rows glide when the list does change.

## 0.17
- Missed calls can now be repeated. Under Settings, Calls, set Remind me again to a number of minutes. If the call log shows you have not called back by then, Bridge texts once more: `Reminder: missed call from Mama at 14:32`. It is off until you set a number.

## 0.16
- New: call alerts. Bridge texts the keypad phone who called and when, for example `Missed call: Mama, 14:32`. A second switch also tells you the moment a call starts ringing.
- They live under Settings, Calls. Unknown callers show as their number, calls you decline yourself are not reported, and the alerts count in the daily SMS limit.
- Calls appear in Activity with a phone icon.

## 0.15
- A calmer, simpler look. One clean sans-serif everywhere, warm paper background, white cards and the soft LCD green kept for the main card. Monospace is now only for codes and SMS text.
- Home shows one thing: a big on/off card with a preview of what your keypad phone gets, two small counters and your latest messages.
- First setup is one step at a time, with a progress bar. It comes back by itself if something stops working.
- Settings has its own tab, in plain groups. The checks, fixes and test text moved to Settings, Setup and help.
- The log is now Activity, behind See all on Home, grouped by day.
- Chats can be filtered by app. Keys are cards, and the editor is a sheet that keeps the secret key and the phrase under More protection.

## 0.14
- A new animated guide for the greyed-out notification access switch ("Controlled by restricted setting"). It opens by itself the first time, and any time from the Show me how button on the Home tab. It adapts to your Android version, and mentions Xiaomi and Samsung where they differ.
- Android 12 and older do not block the switch, so the guide shows one step there.

## 0.13
- A new logo: two chat bubbles, a round one and a pixel one, talking. It is also in the app and in the README.
- Find my phone can now ring until you enter a stop code in the app. Opening Bridge while it rings shows a popup that asks for the code. Three wrong tries lock it for 30 seconds, then longer. This replaces the "until I open Bridge" choice. A shortcut without a stop code still stops when Bridge is opened.
- Icons next to the text everywhere: the tabs, the setup rows, the settings, your shortcuts, the chats and the log.

## 0.12
- Bridge now says "keypad phone" everywhere instead of a brand name, and has its own app id.
- New README with a download button, pictures and guides.
- A link that always gives the newest version: `Bridge.apk` on the Releases page.
- The signing key moved out of the repo into GitHub Secrets, so the repo can be public.
- One-time step: uninstall the old Bridge before installing 0.12. The key and the app id changed, so Android treats this as a new app. Settings reset once; after this, updates install over each other.

## 0.11
- New: a secret phrase that works from any number. In the Keys tab, give a shortcut a phrase (at least 8 characters). Text exactly that phrase from any phone and the action runs, for example `find` ringing your phone from a friend's phone.
- The answer goes to the keypad phone only, with the number the phrase came from. The sender gets nothing back, and texts that do not match are neither answered nor logged.

## 0.10
- Find my phone is now as loud as the phone can make it: the alarm volume at maximum, plus an Extra loudness boost (loudest, +18 dB, by default; Off, +6 and +12 dB are also there), and it asks Android to use the phone's own speaker even if headphones or Bluetooth are connected.
- Phones that do not support the loudness effect play at normal strength.

## 0.9
- Find my phone: choose the sound (any ringtone, or an audio file on the phone) and how long it rings: until you open Bridge, or 1, 5 or 15 minutes, or 1 hour. A Try it button plays it for 5 seconds.
- It rings until you open Bridge, or until you send the same text again.
- Every shortcut can have a secret key only you know. The text must then read `find 4821`; a text without the key gets no answer. Any code can now be renamed, including the ready-made ones.
- Home: an Autostart button for Xiaomi phones, so Android does not stop Bridge while it rings.

## 0.8
- New Keys tab: text a code from the keypad phone and Bridge runs its action.
- Ready-made codes: `find` rings the phone loudly even on silent (text it again to stop), `bat` texts back the battery level, `loc` texts back the location.
- Actions in an app you choose: control a music app (play, pause, next), press a button on an app's notification (Snooze, Mark as read), open an app, or send a signal to Tasker or MacroDroid.
- Location needs location permission set to "all the time". Opening an app needs "Display over other apps".

## 0.7
- New Setup row on Home: Bridge is listening. It is ticked only while Android has really connected Bridge to your notifications. Notification access can look switched on without that.
- The Fix button next to it restarts the listener.
- The Log notes each time the listener connects.

## 0.6
- The Log now explains what Bridge did not forward. Chat notifications from an app Bridge does not know show as `other app, not forwarded` with the app's package name. WhatsApp or Telegram notifications it could not read show as `ignored:` with the reason.
- Errors inside Bridge now show up in the Log instead of vanishing.

## 0.5
- Updates now install over the old copy. Bridge is signed with one fixed key.
- Every push builds a signed APK and publishes it on the Releases page with these notes.
- One-time step: remove the old Bridge before installing 0.5, because the older copies were signed with a different key. Settings reset once; never again after this.

## 0.4
- Telegram support: chats are forwarded to the keypad phone and can be answered, same as WhatsApp.
- Telegram messages are marked TG, for example `2 TG Anna: lunch?`.
- WhatsApp and Telegram each have an on/off switch on the Home tab.

## 0.3
- Replies no longer claim success straight away. Bridge waits up to 12 seconds for WhatsApp to react, then texts `sent`, `probably sent` or `not sure it reached ..., check WhatsApp`.
- The Log tab shows the same result for each reply.

## 0.2
- Replying from the keypad phone: forwarded SMS start with a chat number, answer with `r hello` or `r 2 hello`. Also `list`, `pause`, `resume`, `help`.
- Optional PIN for commands, reply window setting.
- New chats are on by default; switch off what you do not want.
- The app is now called Bridge, with a logo.

## 0.1
- First version: forwards chosen WhatsApp chats to the keypad phone as SMS.
