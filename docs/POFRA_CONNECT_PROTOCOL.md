# POFRA Connect — local device connection protocol

## Purpose

POFRA Connect is separate from Google Cast. It lets an Android phone, tablet, or Android TV device act as a temporary receiver for a media URL sent by another POFRA device on the same trusted local network. It transfers a media URL and title, not the media file, local file URI, full device screen, or remote-control session.

## Device roles

1. Open the connection control and choose **POFRA Connect**.
2. Choose **Show QR code on this device (Receiver)** on the device that should play the media.
3. The receiver opens a temporary local HTTP listener and displays a QR code containing its local IPv4 address, ephemeral port, and six-digit PIN. Each receiver session is device/network-specific. The PIN expires after 10 minutes; **Refresh QR code** stops the old listener and creates a new PIN/QR. Five invalid PIN attempts stop the listener.
4. On the sending device, choose **Scan QR code and connect (Sender)**. Scan the receiver's QR code. The sender submits an internet media URL or an M3U/M3U8 playlist URL and title to the receiver. Direct media URLs keep the existing direct-playback path; playlist URLs are loaded by the receiver's existing playlist parser and shown as a channel list for selection.
5. The receiver validates the PIN and URL, then opens the URL in its existing Media3 player. Both devices must be reachable on the same local network.

The receiving device can also serve the QR URL in a browser. A laptop/desktop can open the URL and submit a media URL and optional title in the locally hosted form.

## Network and security notes

- The receiver binds to the selected private LAN IPv4 address (not all network interfaces), uses a random local port and a six-digit PIN, accepts at most four concurrent client connections, and rejects oversized/malformed requests. The receiver is temporary and closes after the validity window or five failed PIN attempts. Failed PIN attempts against both the receiver-page GET route and the POST submit route share the same lockout counter.
- The local receiver uses plain HTTP. Devices on the same Wi-Fi/LAN may be able to observe the QR, PIN, and submitted media URL. Use a trusted private network; do not share the QR publicly.
- The app does not upload or proxy the media file. The receiver fetches the stream directly from the supplied source URL.
- The receiver validates that the submitted media URL is HTTP or HTTPS. When a user enters a URL without a scheme in the app, POFRA assumes HTTPS first; M3U playlist loading retries HTTP if the HTTPS connection attempt fails, for legacy HTTP-only IPTV providers.
- This implementation does not provide persistent device pairing, full-screen mirroring, Miracast, or a custom Google Cast receiver.

## Google Cast comparison

| Feature | Google Cast | POFRA Connect |
|---|---|---|
| Discovery | Google Play services / Cast SDK | Scan receiver QR code |
| Network | Cast receiver discovery and session | Same local Wi-Fi/LAN |
| Receiver | Compatible Chromecast / Cast receiver | Another POFRA Android device |
| Payload | Supported media URL, metadata, playback commands | Media URL, title, temporary PIN |
| Full-screen mirroring | Not provided by this sender integration | Not provided |
| Custom POFRA Cast receiver | Not implemented/registered | Not applicable |

## React / web integration note

This Android repository does not contain a React application. A React website can offer a button that opens the receiver URL in a new browser tab/window (for example, `window.open(receiverQrUrl, '_blank', 'noopener')`). The receiver-hosted page handles the PIN and form submission locally. Do not assume a React page can `fetch()` the receiver directly: cross-origin browser rules and local-network browser restrictions can block that request unless a separately designed and secured CORS flow is implemented. Never publish or log the QR URL/PIN.

For a React Native app, use the same user flow: display a QR payload in receiver mode, scan the remote device's payload in sender mode, and POST the media URL/title/PIN to the local receiver. Keep the PIN short-lived and do not hard-code a receiver address.


## P0 hardening update — 26 November 2026

- Listener binds only to the chosen private LAN IPv4 address.
- Maximum four concurrent client handlers.
- Request headers are capped at 8 KiB; JSON request bodies are capped at 16 KiB.
- Incomplete requests and unsupported transfer encodings are rejected.
- Failed PIN attempts on both GET and POST paths use the same five-attempt lockout.
- Network-related logs avoid printing media URLs, PINs, request bodies, or exception text.
- The protocol still uses plain HTTP. This is not TLS or end-to-end encryption; only use a trusted private LAN and do not expose the receiver to untrusted networks.
