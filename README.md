# Nokia Bridge (step 1: forwarder)

Forwards chosen WhatsApp chats to your Nokia as plain SMS. Replying from the Nokia comes in step 2.

## Install
1. Build the APK: open this folder in Android Studio and run it, or push it to a GitHub repo
   (Actions builds `app-debug.apk` for you; see the Actions tab, artifact `nokia-bridge-debug-apk`).
2. Open the app, go to Home and enter the Nokia's number.
3. Fix the three setup rows (on Android 13+ you may first need App info > three dots > Allow restricted settings).
4. Tap Send test SMS.
5. Get a WhatsApp message while notification access is on. The chat appears in Chats. Switch it on.

## Notes
- WhatsApp message previews must be on, or there is nothing to read.
- Muted chats and chats open on the screen make no notification, so they are not forwarded.
- The log keeps the text of SMS that were sent. Clear it from the Log tab.
- Sideload only: Google Play does not allow this SMS use.
