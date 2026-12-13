<p align="center">
  <img src="docs/logo.svg" alt="Bridge logo" width="112">
</p>

<h1 align="center">Bridge</h1>

<p align="center">
  <b>Your WhatsApp and Telegram, on a keypad phone.</b><br>
  Bridge turns your chats into plain text messages and lets you answer from the keypad.
</p>

<p align="center">
  <a href="https://github.com/HackerXMindset/WhatsApp-to-sms/releases/latest/download/Bridge.apk"><img alt="Download Bridge.apk" src="https://img.shields.io/badge/Download-Bridge.apk-1F2814?style=for-the-badge&logo=android&logoColor=C3CF9A"></a>
</p>

<p align="center">
  <a href="https://github.com/HackerXMindset/WhatsApp-to-sms/releases/latest"><img alt="Latest release" src="https://img.shields.io/github/v/release/HackerXMindset/WhatsApp-to-sms?style=flat-square&color=4D5E33&labelColor=1F2814"></a>
  <a href="https://github.com/HackerXMindset/WhatsApp-to-sms/releases"><img alt="Downloads" src="https://img.shields.io/github/downloads/HackerXMindset/WhatsApp-to-sms/total?style=flat-square&color=4D5E33&labelColor=1F2814"></a>
  <img alt="Android 8.0 and up" src="https://img.shields.io/badge/Android-8.0%2B-4D5E33?style=flat-square&labelColor=1F2814&logo=android&logoColor=white">
  <img alt="Kotlin and Jetpack Compose" src="https://img.shields.io/badge/Kotlin-Compose-4D5E33?style=flat-square&labelColor=1F2814&logo=kotlin&logoColor=white">
  <img alt="No internet permission" src="https://img.shields.io/badge/internet%20permission-none-4D5E33?style=flat-square&labelColor=1F2814">
</p>

<p align="center">
  <a href="https://github.com/HackerXMindset/WhatsApp-to-sms/releases">All versions and what changed</a>
</p>

---

## How it works

<p align="center">
  <img src="docs/flow.svg" alt="WhatsApp and Telegram messages go through Bridge on your Android as SMS to a keypad phone, and replies travel back the same way" width="760">
</p>

Bridge lives on your Android phone and reads the notifications of your chat apps. Each new message goes to the keypad phone as a short SMS. Text an answer back and Bridge sends it into the same chat.

No accounts, no servers, no cloud. The app has no internet permission at all.

## What you get

| | |
|---|---|
| **Messages on the keypad phone** | New chats start on, or off if you prefer, separately for WhatsApp and Telegram. Switch chats off one by one, or a whole app. Groups show who wrote: `Family/Anna V.: dinner at six?` |
| **Answer from the keypad** | Text `r 2 on my way` and it goes to chat 2 (beta, see [Good to know](#good-to-know)) |
| **Call alerts** | Bridge texts you who called and when: `Missed call: Mama, 14:32`. Optionally also the moment it starts ringing: `Calling: Mama, 14:32` |
| **Telegram too** | Telegram chats are marked `TG`, for example `2 TG Anna: lunch?` (beta) |
| **Key shortcuts** | Text a code to ring your Android, get its battery level or its location, control a music app, press a button on an app's notification, or open an app |
| **A secret key and a secret phrase** | Protect any shortcut with a key only you know. Or give it a phrase that works from any phone, even if your keypad phone is lost |
| **Find my phone, as loud as it gets** | Pick the sound, how long it rings, an extra loudness boost on top of full alarm volume, and a stop code that only you know |
| **Nothing leaves your phone** | Everything runs on your Android. Only the SMS themselves travel, through your own SIM |

## Install

1. **[Download Bridge.apk](https://github.com/HackerXMindset/WhatsApp-to-sms/releases/latest/download/Bridge.apk)**, open it and allow installs from your browser or file manager.
2. Open Bridge. It walks you through setup one step at a time: the keypad phone's number, SMS permission, notification access, and keeping Bridge running.
3. Tap **Send test SMS**. The text should arrive on the keypad phone.
4. Get a chat message. The chat appears under **Chats**, switched on unless you changed that in Settings.

> **Greyed-out switch?** On Android 13 and newer, open Bridge's App info, tap the three dots and choose *Allow restricted settings*. Then try again.
>
> **Xiaomi, Redmi or POCO?** Open *Settings*, *Setup and help*, tap *Autostart* and switch Bridge on, or Android may stop it in the background.

## If a switch is greyed out

From Android 13, an app installed from outside the Play Store can't be given notification access until you allow it once. The switch then says *Controlled by restricted setting*. Bridge shows an animated guide for this: in the notification step of the setup, or under *Settings*, *Setup and help*, **Show me how**. The steps:

| Your Android | What to do |
|---|---|
| 12 or older | Nothing is blocked. Switch notification access on |
| 13, 14, 15, 16 | Tap the greyed switch once. Then Settings, Apps, Bridge, the three dots, **Allow restricted settings**, **Allow**. Then switch notification access on |

The three-dot menu can stay hidden until you have tapped the greyed switch once. Installing with `adb install` skips the check. Only allow restricted settings for apps you trust.

## Using it

### What the keypad phone receives

```
2 Mama: are you coming?
2 TG Anna: lunch?
- Papa: call me
```

The number is the chat's tag, used for answering. `TG` marks Telegram. A `-` means that chat can't be answered from the keypad phone.

### Commands

Text these from the keypad phone to your Android's number:

| Text | Does |
|---|---|
| `r hello` | Answers the latest chat |
| `r 2 hello` | Answers chat 2 |
| `list` | Shows the chats you can answer |
| `pause` / `resume` | Stops and starts forwarding |
| `help` | Lists the commands |

Bridge texts back `sent to Mama` when it sees the message go out, `probably sent` when the chat vanished from the notifications, or `not sure it reached Mama, check WhatsApp` when it saw nothing. Only texts from your keypad phone's number count, and you can add a PIN.

### Key shortcuts

Open the **Keys** tab to give a code an action. Three are ready-made:

| Code | Does |
|---|---|
| `find` | Rings your Android, even on silent. Text it again to stop |
| `bat` | Texts back the battery level |
| `loc` | Texts back where the phone is |

Add your own, for example `5` to play or pause Spotify:

- **Control a music app**: play, pause, next, previous
- **Press a button on an app's notification**: Snooze, Mark as read, Skip
- **Open an app**
- **Signal for Tasker or MacroDroid**: Bridge broadcasts `io.github.hackerxmindset.bridge.KEY` with the extras `code` and `text`

### Find my phone

- Choose the sound: any ringtone, or an audio file on the phone
- Choose how long it rings: until you enter the stop code in the app, or 1, 5 or 15 minutes, or 1 hour
- Set a **stop code**: while it rings, opening Bridge shows a popup that asks for it. Only the right code silences it, and three wrong tries lock the popup for a while
- Extra loudness up to +18 dB on top of the maximum alarm volume, played on the built-in speaker even if headphones are connected
- A **secret key** per shortcut: the text must then read `find 4821`. Without the key Bridge stays silent
- A **phrase that works from any number**: text exactly that phrase from any phone and the action runs. Bridge texts your keypad phone which number used it

Anyone who knows a phrase can run its action, and the phrase sits in the SMS inbox of both phones. Use a long private one, and change it if it leaks.

## Call alerts

Under *Settings*, *Calls*, switch on **Tell me about missed calls** and Bridge texts the keypad phone with the caller's name and the time. **Tell me when someone calls** does the same the moment the phone starts ringing. A call you decline yourself is not reported. Unknown callers show as their number. **Remind me again** sends one more text after the time you choose (for example 15 minutes) if the call log shows you haven't called back, like `Reminder: missed call from Mama at 14:32`. It is off until you set a number of minutes. In deep sleep it can arrive a few minutes late. Call alerts count in the daily SMS limit and stop while forwarding is paused. Android asks for phone, call log and contacts permissions the first time.

## Permissions

| Permission | Why |
|---|---|
| Notification access | To read your chat notifications |
| Send SMS | To text the keypad phone |
| Receive SMS | To read your answers and commands |
| Battery unrestricted, Autostart | So Android doesn't stop Bridge |
| Location, all the time (optional) | Only for a `loc` shortcut |
| Display over other apps (optional) | Only for an *Open an app* shortcut |
| Phone, call log and contacts (optional) | Only for call alerts: to see that a call came in, who called, and their name |
| Wake lock | Keeps the phone awake while it rings |

There is no internet permission. Bridge can't send your messages anywhere except by SMS.

## Good to know

- **Replying and Telegram are beta.** Replying uses each chat app's own reply button on the notification, so it only works while that notification is showing, inside the reply window (30 minutes by default). Opening or dismissing the chat on the Android ends it. You can't start a new chat, send photos or send voice notes this way.
- Muted chats, and chats open on the screen, make no notification, so they aren't forwarded.
- Message previews must be on in WhatsApp and Telegram, or there is nothing to read.
- SMS are not encrypted. The *Shorten names* setting keeps full names out of them.
- Normal SMS rates of your SIM apply. The *Most SMS per day* setting stops a busy group from running up a bill.
- The Log tab keeps the text of the SMS that were sent. Clear it any time.

## Updating

Open the [Releases page](https://github.com/HackerXMindset/WhatsApp-to-sms/releases), download the newest `Bridge.apk` and install it. Every release is signed with the same key, so it installs over the old one and keeps your settings. The notes of each release say what changed.

<details>
<summary><b>Build it yourself</b></summary>

<br>

Open the folder in Android Studio and run it. A local build is signed with your own debug key.

**Releases** are built by GitHub Actions on every push to `main`. To ship a change, raise `versionCode` and `versionName` in `app/build.gradle.kts` and add a `## <versionName>` section to `CHANGELOG.md`. That section becomes the release notes.

**The signing key is never stored in the repo.** Create one and add it as four repository secrets (*Settings, Secrets and variables, Actions*):

```
keytool -genkeypair -keystore bridge.keystore -storetype PKCS12 -alias bridge \
        -keyalg RSA -keysize 2048 -validity 10000
base64 -w0 bridge.keystore
```

| Secret | Value |
|---|---|
| `KEYSTORE_BASE64` | the output of the `base64` command |
| `KEYSTORE_PASSWORD` | the password you chose |
| `KEY_ALIAS` | `bridge` |
| `KEY_PASSWORD` | the same password |

Keep a backup of the keystore. If it is lost, every user has to uninstall Bridge once and install it again.

</details>

---

<p align="center">
  <a href="CHANGELOG.md">Changelog</a>
</p>
