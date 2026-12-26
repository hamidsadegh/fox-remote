# Connecting a TV

## Setup

On first launch, choose a TV in Settings. Tap the TV name or gear to switch remotes. Theme changes apply immediately. Tap Done to go back.

Opening Settings starts local discovery. SSDP identifies compatible Samsung, Sony and LG advertisements. Android TV Remote services use DNS-SD. The app does not automatically pair with devices. A sleeping TV, multicast filtering or network isolation can prevent discovery. Add Samsung or Sony by private IPv4 address if needed. For Android and LG, choose a configured Home Assistant entity.

| Profile | Connection | Controls |
| --- | --- | --- |
| Samsung Tizen | Local WebSocket on port 8002, approve pairing on TV | Pointer, swipe, keyboard, browser, power, volume, media |
| Sony BRAVIA | Local IP control with a TV pre-shared key | Swipe and keys from the TV's IRCC list, text on models supporting setTextForm |
| Android / Google TV | Home Assistant Android TV Remote, remote entity | Swipe, text, deep links, volume and media |
| LG webOS | Home Assistant webOS integration, media_player entity | Swipe, webOS buttons, browser and keyboard commands where permitted |
| Samsung via Home Assistant | Samsung remote entity | Remote keys including swipe, media and volume |
| Other media players | Home Assistant media_player entity | Power, playback, volume and mute when the entity supports them |

Sony IP control uses HTTP. Only use it on a trusted LAN. For compatible Sony displays see [IRCC-IP](https://pro-bravia.sony.net/remote-display-control/ircc-ip/).

## Home Assistant

1. Configure the [Android TV Remote](https://www.home-assistant.io/integrations/androidtv_remote/), [LG webOS](https://www.home-assistant.io/integrations/webostv/), Samsung or other media integration on your server first.
2. In your Home Assistant profile under Security, create a long-lived access token. In Fox Remote choose Settings → Home Assistant. Enter the server base URL and token on the phone. Prefer a trusted HTTPS endpoint. HTTP is accepted only for private IPv4 addresses and sends the token in cleartext.
3. Choose Find entities, filter by name, select the entity and its control profile. Repeat to add another. A blank token reuses a saved credential for the same server. Sony and Home Assistant credentials are encrypted with an Android Keystore key. Forget TV removes that profile's stored credential. Revoke tokens separately on your server.
4. The app reads entity states and calls services through the [REST API](https://developers.home-assistant.io/docs/api/rest/). A TV app may ignore text or browser requests. Use Swipe and OK with its keyboard. Android TV text and link launching require the remote integration to support them.

## Direct Samsung controls

Check the TV address in Settings. Approve Fox Remote on the TV. The first accepted pairing pins the TV's public key and stores the pairing token in app-private storage. Reset pairing only after checking the TV address.

- The power icon is red when the remote is connected (send power), green when disconnected (send Wake-on-LAN), and neutral while connecting. A disconnected TV can also be unreachable. For wake, enable Power On with Mobile where supported and check the active adapter's MAC in Settings. The app attempts to learn it while paired.
- Pointer moves and clicks in compatible apps. Swipe sends direction keys. Tap in Swipe or use OK to select. For apps with their own keyboard, navigate letters using Swipe and OK.
- Open sends a search or URL to Samsung Internet. Send types into a selected field in apps that accept Samsung keyboard events.
- Play/Pause alternates commands, beginning with Pause. Hold to explicitly pick Play or Pause when another controller changes playback.
- Slide the tuning wheel up or down for volume, or tap its ends. The line indicates movement, not an absolute level. Hardware volume buttons work while connected.
- Settings offers Old, Classic and Modern themes. Save applies the selected theme.
