# Privacy and network behavior

Fox Remote does not run an analytics service or require a Fox account. Its Android manifest requests Internet access for the connections below.

- **Discovery.** Opening Settings sends SSDP discovery requests to the local network and listens for Android TV Remote services via DNS-SD. Nearby results are temporary until you choose a device.
- **Direct control.** The app sends commands and text to the selected TV. The Samsung connection uses TLS with a self-signed TV certificate. The first accepted pairing pins its public key for subsequent connections. Verify the TV before accepting a new pairing or resetting a pin. Sony IP control uses local HTTP, including the pre-shared key. Use it only on a trusted network.
- **Home Assistant.** When importing devices, the app requests the server's state list and filters it locally for remote and media player entities. It polls the selected entity while in the foreground and sends service calls to your configured server. Prefer HTTPS. A private IPv4 HTTP connection sends the token in cleartext.
- **Browser and text.** Open sends an address to the selected device or integration. Search terms are turned into a Google search URL. Send forwards text to the active field. The TV, destination websites and Home Assistant may retain what you send. Avoid typing passwords with this tool.
- **Wake.** Wake-on-LAN broadcasts a packet containing the TV adapter's MAC address on the LAN.
- **On the phone.** Private app preferences hold device names, network addresses, Samsung pairing data and UI choices. Android Keystore protects the key used to encrypt Sony and Home Assistant credentials. Android backup is disabled. Forget TV removes the profile and its saved credential. Other profiles using the same server can retain their own copies. Revoke long-lived tokens on the server to invalidate them. Clearing app storage removes all local preferences.
