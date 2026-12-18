<p align="center">
  <a href="docs/notify-logo-hd.png"><img src="docs/logo.svg" width="96" height="96" alt="Notify logo"></a>
</p>

<h1 align="center">Notify</h1>

<p align="center">Turn webhooks into notifications on Android 8.0 and later.</p>

Choose a delivery method from **Home**. **Network** accepts requests over local Wi-Fi and **FCM** receives push messages over the internet. Customize the title, message, sound and icon for incoming notifications.

## Getting started

1. Install the signed APK from [Releases](https://github.com/zlyvo/notify/releases/latest). Allow notifications when Android asks.
2. Open **Home → Network** and set a token. Keep the default port and path for the example below.
3. Turn on **Server** in **Network**. From Home, tap **Send test notification** to check notification permissions.
4. Copy the local address under **Network → Endpoint**. From another device on the same trusted Wi-Fi network, replace the example address and token below and run the command.
5. Open **History** and tap the new entry to inspect its payload.

```sh
curl 'http://192.168.1.10:8080/webhook' \
  -H 'Content-Type: application/json' \
  -H 'X-Webhook-Token: replace-with-your-token' \
  -d '{"title":"Order received","message":"Ready to pack","order":{"id":123}}'
```

English is the default. To switch to Indonesian, open **Settings → Appearance → Language**. Under **Appearance**, choose one of eight accent colors or tap **Custom color**. Enter a six-digit HEX value such as `#00A8B5` or adjust the red, green and blue sliders. Tap **Apply** to save the preview. The notification LED color is configured separately.

## Webhook endpoints

| Request | Behavior |
| --- | --- |
| `POST /webhook` | Accepts JSON, form data or plain text up to 1 MiB. Change the path in Network. |
| `POST /` | Accepts the same payload and requires the same token. |
| `GET /health` or `GET /healthz` | Returns the listening port and configured path. |
| `OPTIONS` | Handles CORS preflight requests. |

Use `X-Webhook-Token` or `Authorization: Bearer <token>` for authenticated requests. Query tokens are supported but URLs may appear in logs. Send a known content length. Chunked uploads are unsupported.

## Notification templates

In **Settings**, choose a notification preset or customize the title and body. With the sample request above, `Order #{{order.id}}` becomes **Order #123**. Use `{{title}}`, `{{message}}`, `{{source}}` or `{{time}}` for common fields. Use `{{raw}}` or `{{json}}` only if the entire payload can appear in a notification.

## Sound and notification color

In **Settings → Notification**, turn on **Sound** and tap **Choose local audio**. Pick an audio file using Android’s file picker. Notify remembers read access to the selected file. Keep it on your device and try **Home → Send test notification**. If the file is missing, Notify uses the system sound. Tap **Use system default** to reset the selection. Low notification importance, Do Not Disturb and Android channel settings can silence alerts.

Under **Notification color & LED**, choose white, blue, red or green, or tap **Custom color** to use HEX or RGB. Android controls how notification colors and LEDs appear on your device. The eight app accent colors are independent.

## Push notifications with Firebase

Notify supports FCM data messages through a separate [Cloudflare Worker and D1 setup guide](https://github.com/zlyvo/notify-worker#readme). On a device with Google Play services, allow notifications and open **Home → FCM**. Enter your Worker HTTPS origin and registration token. Tap **Register device** and copy your device webhook URL from the FCM screen. Send JSON using the Worker’s separate bearer token. The local server can stay off. A progress bar appears while the app registers or disconnects your device. Push messages use the same templates and History as local webhooks.

**Disconnect device** removes the registration from the Worker. Disconnect before uninstalling. The Worker receives the payload and forwards it to Google FCM. Avoid sending sensitive content.

## Internet delivery

- **Tunnel** — Forward an HTTPS tunnel or reverse proxy to the phone’s local server. Enter its public URL in Network to use it for sharing and sample requests. Entering a URL alone creates no tunnel.

## Privacy and storage

The local server listens on all network interfaces. Without a token, anyone who can reach it can post notifications. Local HTTP traffic is unencrypted. Use a trusted network and protect public access with HTTPS. Check the sample request before sharing screenshots or clipboard contents because it can include your token.

Notify stores settings and up to 200 history entries, including payloads, in app preferences. Use **History → Clear all → Delete** to remove all entries. Tap **Cancel** to keep them. Removing one entry also requires confirmation.

## Build and release

Use JDK 17, Android SDK 35 and Build Tools 34.0.0. The Firebase Android client configuration for `com.zlyvo.notify` is included in `app/google-services.json`. Local builds and GitHub Actions use this file directly. Keep the Firebase Admin SDK private key in Cloudflare Secrets only.

```sh
bash gradlew testDebugUnitTest lintDebug assembleDebug assembleRelease
```

[GitHub Actions](https://github.com/zlyvo/notify/actions/workflows/build.yml) runs tests, lint and builds on pull requests and pushes to `main`. The workflow installs the signed APK on Android 8.0 (API 26) and Android 13 (API 33) emulators, launches Notify and checks Home, Network, FCM, history confirmation and audio settings. Pull requests and builds without a signed APK test the debug build. The Android-preview artifacts include screenshots and UI dumps. API 33 also checks dark mode.

For a new release, increment both `versionCode` and `versionName` in [app/build.gradle.kts](app/build.gradle.kts). Push to `main` or run the workflow manually on `main`. Both emulator checks and signing must pass before GitHub publishes `v<versionName>` with a SHA-256 checksum. Existing releases are skipped.

### Signing setup

Configure the private [Actions repository secret](https://github.com/zlyvo/notify/settings/secrets/actions) named `NOTIFY_SIGNING`. Its value is the keystore password, a colon and the entire Base64-encoded PKCS12 file on one line. Use Notify’s original release key with alias `notify` and matching store and key passwords. Never commit the key, password or assembled secret.

From a private folder containing `Notify-release.p12` and `password.txt`, use an authenticated GitHub CLI with permission to update Actions secrets.

```bash
set -eo pipefail
keytool -list -storetype PKCS12 -keystore Notify-release.p12 -alias notify -storepass:file password.txt
{ tr -d '\r\n' < password.txt; printf '%s' ':'; base64 < Notify-release.p12 | tr -d '\r\n'; } | gh secret set NOTIFY_SIGNING -R zlyvo/notify
```

The workflow verifies the signing certificate, package name and version. A missing or invalid secret produces an `-unsigned` artifact and skips publication. Only the debug APK is installable in that case. The previous four signing secrets and offline APK branches are no longer used.

## Logo

[Download the 4096 × 4096 PNG](https://raw.githubusercontent.com/zlyvo/notify/main/docs/notify-logo-hd.png) · [Vector SVG](docs/logo.svg)

## Credits

Design and navigation adapted from [WA Bot Engine](https://github.com/zlyvo/wa-bot-engine) under the [MIT license](docs/WA-Bot-Engine-LICENSE). Plus Jakarta Sans is bundled under the [SIL Open Font License](app/src/main/assets/plusjakartasans-OFL.txt).
