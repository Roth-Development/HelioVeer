![HelioVeer](app/res/drawable-nodpi/ic_helioveer.png)

# HelioVeer

Your maps, in time with the sun. HelioVeer is a native Android app that adjusts the day/night Maps preference in Android Auto around sunrise and sunset. Use your phone's location or choose a city, set independent offsets, and let the app handle the change when Android Auto is connected and your phone is unlocked.

[Download the latest release](https://github.com/MaskenNetwork/HelioVeer/releases/latest) · [Italiano](docs/README.it.md) · [Privacy](PRIVACY.md)

## Features

* **Sunrise and sunset scheduling**: Solar times are calculated on your phone, without a weather service.
* **Independent offsets**: Adjust each change by up to 120 minutes before or after the solar event, in 5-minute steps.
* **Live home previews**: Compare each natural solar time with the selected Maps change time. Sun, moon and sky follow the slider immediately; tap the natural time to reset it. The home adapts to the available height and remains scrollable on smaller screens or with enlarged text.
* **Worldwide city search**: Find places through Open-Meteo, using GeoNames data, or use your phone's location.
* **Optional offline catalog**: Download a GeoNames catalog to find additional cities without a connection, using available Italian, English and local name variants. Update an older catalog to add these variants. Your saved city works offline even without this download.
* **English, Italian, and German**: HelioVeer includes interface translations in English, Italian, and German (including Android 13+ per-app language settings). Tap the flag in the menu to switch between English, Italian, and German; your selection is saved independently of the phone language and is also available during initial setup.
* **Light and dark appearance**: Choose the app's appearance independently of the Maps theme.
* **Persistent scheduling**: Keep your settings across app restarts and device reboots. Interrupted changes retry after at least 30 seconds.
* **No account required**: No HelioVeer server, advertising, or analytics SDK.

## How to Use

1. **Install the APK** from the [Releases page](https://github.com/MaskenNetwork/HelioVeer/releases/latest).
2. **Choose your location**: Use phone location or search for a city. The interface is available in English, Italian, and German; with Italian selected, names such as *Londra* and *Monaco di Baviera* are supported, while English uses *London* and *Munich*.
3. **Adjust sunrise and sunset** with the sliders, then tap **Save**.
4. **Complete setup** from the menu: enable the HelioVeer accessibility service and allow exact alarms. Background location is optional and helps update times while travelling.
5. **Enable Automation**. With Android Auto connected, HelioVeer opens the Android Auto settings on the unlocked phone and changes the day/night preference.

Use the phone only while parked. HelioVeer does not unlock the phone or turn on its screen. A scheduled change waits until the phone is available. It does not display a notification or popup on the car's screen.

## Setup and Installation

### Install on Android

* Android **9 or later** is required.
* Android Auto must be connected for theme changes. The current automation recognizes Android Auto setting labels in **English, Italian, and German**; changing the HelioVeer language does not change your phone's language.
* This is an early release. Android Auto settings can differ between versions and manufacturers. Confirm the behavior with your phone and car while parked.

Download [HelioVeer 0.4.3 APK](https://github.com/MaskenNetwork/HelioVeer/releases/download/v0.4.3/HelioVeer-0.4.3.apk), open it on the phone, and allow installation from that browser or file manager when Android asks. The APK is also listed under **Assets** on the release page, alongside `SHA256SUMS`.

On Android 13 or later, a manually installed app may need **App info → menu → Allow restricted settings** before you can enable its accessibility service. Review [Android's explanation of restricted settings](https://support.google.com/android/answer/12623953?hl=en), then enable the service only if you trust the app.

The application package is `it.helioveer.app`, with the visible name HelioVeer. Updating an official 0.4.2 installation to 0.4.3 preserves settings and permissions. Locally built debug APKs use a different signing certificate from the official release.

### Build from Source

#### Prerequisites

* Python **3.10 or later**.
* **JDK 17**, available on `PATH` or through `JAVA_HOME`.
* Android SDK **Platform 36** and **Build Tools 36.0.0**. Set `ANDROID_HOME` or `ANDROID_SDK_ROOT` to your SDK directory.

This project uses Java, Android Views and Canvas. No Gradle, Kotlin, web framework, Python packages, or dedicated backend are required.

#### 1. Clone the Repository

```bash
git clone https://github.com/MaskenNetwork/HelioVeer.git
cd HelioVeer
```

#### 2. Run the Checks

```bash
python scripts/check.py
```

This runs 1,208 JVM checks for automation, solar scheduling, scene geometry, adaptive sizing, appearance, event timing, navigation, language handling and offline names, plus 14 SQLite search checks, and validates the 216 English/Italian/German string resources.

#### 3. Build a Development APK

```bash
python scripts/build.py --debug
```

The APK is written to `app/build/HelioVeer-0.4.3-debug.apk`. A development signing key is created locally in the ignored build directory. You can pass `--jdk`, `--sdk`, `--android-jar` or `--build-tools` to use explicit tool locations.

#### 4. Build a Signed Release

Set `HELIOVEER_KEYSTORE`, `HELIOVEER_KEY_ALIAS` and `HELIOVEER_STORE_PASSWORD` in your local environment, then run:

```bash
python scripts/build.py --release
```

If the key password differs from the store password, also set `HELIOVEER_KEY_PASSWORD`. The script disables debugging, verifies the APK signature and writes a checksum file. Release signing keys and passwords are never included in this repository. Building your own signed release requires your own key; it cannot update an official installation signed with the maintainer's key.

## Credits

* **[Open-Meteo Geocoding](https://open-meteo.com/en/docs/geocoding-api)** provides online city search based on GeoNames data. The free API is used for this non-commercial app; its [service terms](https://open-meteo.com/en/terms) apply independently of the source-code license.
* **[GeoNames](https://www.geonames.org/)** provides geographic data and the optional [offline catalog](https://download.geonames.org/export/dump/), under [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/). Geographic data is not bundled with the APK.
* **Android Geocoder** can provide the name of the phone's location through the device's geocoding provider. See [Privacy](PRIVACY.md) for what is sent to external services.

HelioVeer is an independent project and is not affiliated with Google, Android Auto, Google Maps, Open-Meteo or GeoNames.

## Contributing

Contributions are welcome! Open an issue or submit a pull request. Run `python scripts/check.py` before submitting changes. Please remove coordinates, device identifiers, credentials and private app data from any screenshots or logs you choose to share.

## Support the Project

If you find this app useful and would like to support me, consider making a donation.

<p>
  <a href="https://paypal.me/maskennetwork">
    <img src="https://img.shields.io/badge/Donate-PayPal-blue?style=for-the-badge&logo=paypal" alt="Donate via PayPal">
  </a>
</p>

## License

This project's source code is released under the [MIT License](LICENSE). Third-party services, data and trademarks retain their respective terms.
