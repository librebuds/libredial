<div align="center">

<img src=".github/assets/icon.png" width="128" height="128" alt="LibreDial icon" />

# LibreDial

**One tap on the home screen starts the call. Phone, Signal or WhatsApp.**

</div>

LibreDial is a small speed dial app for Android 13 and newer. Each tile is one person and one way to call them. Tap the tile in the widget or in the app and the call starts.

## Features

- Phone, Signal and WhatsApp calls, plus Signal and WhatsApp video calls
- Resizable home screen widget with 3 to 6 columns and optional names
- Several tiles for the same person, each with its own call method
- Hold a tile in the app for one second to change the call app, change the photo or remove it; drag it to change the order
- Tiles use the contact photo or any picture you choose
- Export and import of tiles as a JSON file
- No ads, no account, no internet permission
- English and Polish

## Install

Download the APK from the [releases page](https://github.com/librebuds/libredial/releases), install it and allow access to contacts and phone calls. Then open **Settings > Add widget to home screen**.

A tap calls at once. There is no confirmation, so an accidental tap calls too.

## WhatsApp confirmation

Some WhatsApp versions ask "Start voice call?" when another app starts a call. LibreDial has an optional accessibility service that presses the call button for you. Turn it on in Android Settings > Accessibility > **LibreDial: WhatsApp calls**.

The service:

- receives events from WhatsApp only
- reads the WhatsApp screen only for up to 8 seconds after you tap a WhatsApp tile
- presses the button only if the dialog title contains the name or the full number of the person you tapped

If Android blocks the switch for an app installed outside a store, open the app info screen for LibreDial and choose **Allow restricted settings** from the menu. Some banking apps warn about any active accessibility service. Without the service, everything works except that WhatsApp calls need one more tap.

A WhatsApp update can change the dialog. If the button is no longer pressed, please open an issue with the dialog text, without names or numbers.

## Permissions

| Permission | Why |
| --- | --- |
| Contacts | Pick people, show photos, find their Signal and WhatsApp call entries |
| Phone | Start calls. WhatsApp also requires it from apps that start its calls |

Tiles are stored on the phone. Android backup may include them if it is turned on. An exported file contains names and numbers, so keep it private. Chosen pictures are not exported.

## Build

JDK 17 and the Android SDK (platform 37) are required.

```bash
./gradlew :app:testDebugUnitTest :app:assembleDebug
```

The `mock` module contains stand-ins for WhatsApp and Signal for emulator tests. Do not install them on a real phone.

## License

[GPL-3.0](LICENSE). LibreDial is not affiliated with WhatsApp or Signal.
