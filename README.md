# Bridge

Forwards your WhatsApp and Telegram chats to a keypad phone as SMS, and lets you answer from its keypad.

## Install
1. Build the APK in Android Studio, or push to GitHub (Actions builds `app-debug.apk`).
2. Home: enter the Nokia's number, then fix the three setup rows.
3. Send test SMS.

## Using it
Every chat is on by default. Switch off the ones you do not want in the Chats tab.
A forwarded SMS looks like `2 Mama: are you coming?`. The number is the chat's tag.
A `-` instead of a number means that chat cannot be answered from the Nokia.

Answer by texting this phone's number from the Nokia:
- `r hello` answers the latest chat
- `r 2 hello` answers chat 2
- `list` shows the chats you can answer
- `pause` / `resume` stop and start forwarding
- `help`

A chat can be answered while its WhatsApp notification is still showing and inside the reply window.
Opening or dismissing the chat on the phone ends it. Then Bridge texts back "open WhatsApp".
Set a PIN to make Bridge ignore any text that does not start with it.

## Reply confirmations
After a reply Bridge waits up to 12 seconds for WhatsApp to react:
- WhatsApp shows your text in the chat notification: `sent to Mama`
- the chat notification just disappears: `probably sent to Mama`
- nothing happens: `not sure it reached Mama, check WhatsApp`
The Log tab records the same result.

## Telegram
Works the same way as WhatsApp, through Telegram's notifications. Telegram messages are marked `TG`, for example `2 TG Anna: lunch?`.
Telegram (Play Store or telegram.org version), Telegram Beta and Telegram X are all recognised.
Message previews must be on in Telegram's notification settings.
Switch WhatsApp or Telegram off as a whole on the Home tab, or single chats in the Chats tab.

## Releases and updates
Every push to `main` builds a signed APK and publishes it on the repo's Releases page, with the notes from `CHANGELOG.md`.
To update the phone: open Releases, download `Bridge-<version>.apk`, install. It installs over the old copy and keeps your settings.
The signing key is `bridge.keystore` in this repo. Keep the repo private: anyone with the key can build an app that Android treats as an update of Bridge.
To ship a change: raise `versionCode` and `versionName` in `app/build.gradle.kts` and add a `## <versionName>` section to `CHANGELOG.md`.

## Keys
In the Keys tab, give a code an action. Text the code from the Nokia and Bridge runs it and texts back what happened.
Ready-made: `find`, `bat`, `loc`. Add your own, for example `5` = play or pause Spotify.
Anything after the code is passed along as text to Tasker or MacroDroid (broadcast action `dev.nokiabridge.KEY`, extras `code` and `text`).

Find my phone: pick the sound and how long it rings (until you open Bridge, or a set time). Open the Autostart button on the Home tab once on Xiaomi phones.
A shortcut can have a secret key: text `find 4821`. Without the key Bridge stays silent.

Find my phone also has an Extra loudness setting (up to +18 dB, the default) and plays on the built-in speaker. Loud, distorted sound played for a long time can strain a small speaker.

## Phrase from any number
A shortcut can have a secret phrase. Text exactly that phrase from any phone and the action runs, even without the Nokia.
Anyone who knows the phrase can run the action, and it sits in the SMS inbox of both phones, so use a long private one and change it if it leaks.
Bridge texts the Nokia that it ran, and from which number.
