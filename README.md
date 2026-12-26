# Fox Remote

A one-screen Android remote for switching between TVs, navigating apps and typing from your phone. Connect directly to Samsung Tizen or compatible Sony BRAVIA devices, or use devices already configured in Home Assistant.

**Android 8.0+** · [MIT license](LICENSE) · [Device setup](docs/setup.md) · [Contributing](CONTRIBUTING.md) · [Privacy](PRIVACY.md)

![Design preview showing the touchpad in Pointer and Swipe modes](docs/Modes.png)

## Get started

1. Download `FoxRemote.apk` from **Releases** if a signed build is available, or [build a development APK](CONTRIBUTING.md#build-and-test).
2. Connect your phone to the same network as the TV. Open Settings to find nearby TVs, add a private IPv4 address, or import Home Assistant entities.
3. Approve pairing on the TV if prompted. Tap the TV name to switch between saved devices.

Swipe to move through a menu. Tap to select, or use **OK**. In compatible Samsung apps, switch to **Pointer** to move a cursor. Slide the volume tuner slowly for single steps or quickly for larger changes. Press and hold Play/Pause to choose a specific command.

**Open** sends a web address or search. **Send** types into the active TV field. Apps with their own keyboards may require Swipe and OK to select letters.

## Compatibility

| Device | Connection | What to expect |
| --- | --- | --- |
| Samsung Tizen | Direct | Pairing, pointer, swipe, keyboard, browser, media keys and Wake-on-LAN |
| Compatible Sony BRAVIA | Direct | IP control, device-reported IRCC keys and text where supported |
| Android TV / Google TV | Home Assistant | Remote keys, text and app links |
| LG webOS | Home Assistant | Remote keys, text and browser requests where permitted |
| Samsung TV | Home Assistant | Remote keys and swipe navigation |
| Other media players | Home Assistant | Power, playback and volume according to the entity's capabilities |

These are implemented profiles, not a guarantee for every model. Firmware, TV apps and integration settings affect which commands work. See the [setup guide](docs/setup.md) for pairing, authentication and wake requirements.

<details>
<summary>Preview the Old, Classic and Modern settings themes</summary>

![Settings design previews with fictional devices](docs/Settings.png)

</details>

## Help improve Fox Remote

A useful first contribution is a device report. Tell us the TV model, firmware, app version, connection type and which controls worked. Please remove device identifiers and credentials. See [Contributing](CONTRIBUTING.md) for testing and pull requests, or [Security](SECURITY.md) for private reports.

Fox Remote is an independent project. The device and platform names above identify compatible products.
