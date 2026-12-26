# Contributing to Fox Remote

Bug reports, compatibility results, accessibility improvements and code changes are welcome. Use the device compatibility issue form to report what works on a specific model. For security concerns, see [SECURITY.md](SECURITY.md).

## Build and test

The project uses the Android SDK tools directly. No Gradle wrapper, signing credentials or cloud account is needed for local development.

Use Linux, Bash, JDK 21, `zip`, OpenSSL and Android SDK command-line tools. Set `ANDROID_HOME` to the SDK root and put the JDK on PATH. The build also accepts `ANDROID_SDK_ROOT`. Install the packages if they are missing:

```bash
sdkmanager "platforms;android-35" "build-tools;35.0.1"
./check.sh
./build.sh
```

The JVM tests only need Bash and a JDK. They check layout bounds, gestures, wake packets, SSDP parsing, key mapping and mock HTTP requests. The APK build checks signing and alignment. The GitHub workflow runs both scripts.

The first development build creates a local key under `build/dev-keys/` and outputs `FoxRemote-dev.apk`. Keep that key to update your own installs. Development builds share the release package name but use a different key. Use a separate test device or emulator if you have the release installed. Uninstalling clears saved profiles and pairing data.

Install with `adb install -r FoxRemote-dev.apk`, or run `python3 transfer.py --dev` on a trusted LAN. The optional helper serves just that APK for five minutes. Pass `--host` with your computer's private IPv4 address if routing selects the wrong interface. Installing Python's optional `qrcode` package adds a QR code.

## Find the right code

The Java sources live in [app/src/main/java/local/fox/qremote](app/src/main/java/local/fox/qremote).

| Area | Files |
| --- | --- |
| Activity, settings and touch controls | Main, Settings, Geometry, Orbit, ModeSwitch, Palette, Volume, Tuner |
| Saved devices and secrets | Profile, Vault |
| Samsung transport and wake | Link, Wake |
| Sony and Home Assistant profiles | Session, Bridge, Commands |
| Discovery and HTTP | Network |
| App metadata and icons | [Manifest](app/src/main/AndroidManifest.xml), [resources](app/src/main/res) |

For a new device profile, document pairing, supported controls, network destinations and the behavior when the TV is asleep. Add tests for key translations or response parsing with synthetic fixtures. Keep unsupported controls disabled. Avoid adding permissions without explaining why they are necessary.

## Submit a change

1. Fork the repository, create a branch from `main` and keep each pull request focused on one problem.
2. Run the checks and build. Describe what you tested on physical devices and what remains unverified. Useful checks include reconnecting after a TV restart, switching profiles, typing with the keyboard open, and saving a theme without leaving the remote.
3. For UI changes include redacted screenshots when possible. The optional illustrations in `docs/` can be regenerated after `./check.sh` with `python3 tests/comparison.py` and `python3 tests/settings_preview.py` using PyGObject, librsvg and Pycairo. They are design previews, not hardware tests.
4. Open a pull request describing the user-visible change. Keep keys, live network traces, tokens, private addresses and compiled APKs out of commits.

Be considerate in reviews. Explain disagreements with examples and focus on the change. Contributions are licensed under the project's [MIT license](LICENSE).
