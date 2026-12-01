# Changelog

Newest first. Each `## version` section becomes the notes of that release.
When the version in `app/build.gradle.kts` changes, add a section here with the same number.

## 0.5
- Updates now install over the old copy. Bridge is signed with one fixed key that lives in this repo.
- Every push builds a signed APK and publishes it on the Releases page with these notes.
- One-time step: remove the old Bridge before installing 0.5, because the older copies were signed with a different key. Settings reset once; never again after this.

## 0.4
- Telegram support: chats are forwarded to the Nokia and can be answered, same as WhatsApp.
- Telegram messages are marked TG, for example `2 TG Anna: lunch?`.
- WhatsApp and Telegram each have an on/off switch on the Home tab.

## 0.3
- Replies no longer claim success straight away. Bridge waits up to 12 seconds for WhatsApp to react, then texts `sent`, `probably sent` or `not sure it reached ..., check WhatsApp`.
- The Log tab shows the same result for each reply.

## 0.2
- Replying from the Nokia: forwarded SMS start with a chat number, answer with `r hello` or `r 2 hello`. Also `list`, `pause`, `resume`, `help`.
- Optional PIN for commands, reply window setting.
- New chats are on by default; switch off what you do not want.
- The app is now called Bridge, with a logo.

## 0.1
- First version: forwards chosen WhatsApp chats to the Nokia as SMS.
