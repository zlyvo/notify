<p align="center">
  <img src="docs/logo.svg" width="96" height="96" alt="Notify logo">
</p>

<h1 align="center">Notify</h1>

<p align="center">Turn webhooks into notifications on Android 8.0 and later.</p>

Notify runs a small HTTP server on your phone. Send a request from another device on the same network or connect a compatible inbox to receive events over the internet. Customize the title, message, sound and icon for incoming notifications.

## Getting started

1. Install the signed APK from [Releases](https://github.com/zlyvo/notify/releases/latest). Allow notifications when Android asks.
2. Open **Settings → Server** and set a token. Keep the default port and path for the example below.
3. Turn on **Server** in **Home**. Tap **Send test notification** to check notification permissions.
4. Copy the local address under **Endpoint**. From another device on the same trusted Wi-Fi network, replace the example address and token below and run the command.
5. Open **History** and tap the new entry to inspect its payload.

```sh
curl 'http://192.168.1.10:8080/webhook' \
  -H 'Content-Type: application/json' \
  -H 'X-Webhook-Token: replace-with-your-token' \
  -d '{"title":"Order received","message":"Ready to pack","order":{"id":123}}'
```

English is the default. To switch to Indonesian, open **Settings → Appearance → Language**. Under **Appearance**, choose a preset or tap **Custom color**. Enter a six-digit HEX value such as `#00A8B5` or adjust the red, green and blue sliders. Tap **Apply** to save the preview. The notification LED color is configured separately.

## Webhook endpoints

| Request | Behavior |
| --- | --- |
| `POST /webhook` | Accepts JSON, form data or plain text up to 1 MiB. Change the path in Settings. |
| `POST /` | Accepts the same payload and requires the same token. |
| `GET /health` or `GET /healthz` | Returns the listening port and configured path. |
| `OPTIONS` | Handles CORS preflight requests. |

Use `X-Webhook-Token` or `Authorization: Bearer <token>` for authenticated requests. Query tokens are supported but URLs may appear in logs. Send a known content length. Chunked uploads are unsupported.

## Notification templates

In **Settings**, choose a preset or customize the title and body. With the sample request above, `Order #{{order.id}}` becomes **Order #123**. Use `{{title}}`, `{{message}}`, `{{source}}` or `{{time}}` for common fields. Use `{{raw}}` or `{{json}}` only if the entire payload can appear in a notification.

## Internet delivery

- **Tunnel** — Forward an HTTPS tunnel or reverse proxy to the phone’s local server. Enter its public URL in Settings to use it for sharing and sample requests. Entering a URL alone creates no tunnel.
- **Inbox** — In **Settings → Inbox (polling)**, enable polling and enter your compatible server’s HTTPS base URL, inbox token and route. The default route is `default` and the interval is five seconds. Keep **Server** running. Send events to the server’s `/api/webhook`. Notify polls `GET /api/inbox` and acknowledges events with `POST /api/inbox/ack`.

## Privacy and storage

The local server listens on all network interfaces. Without a token, anyone who can reach it can post notifications. Local HTTP traffic is unencrypted. Use a trusted network and protect public access with HTTPS. Check the sample request before sharing screenshots or clipboard contents because it can include your token.

Notify stores settings and up to 200 history entries, including payloads, in app preferences. Use **History → Clear all** to remove entries. An inbox provider also receives and stores events sent to it.

## Build and release

Use JDK 17, Android SDK 35 and Build Tools 34.0.0.

```sh
bash gradlew testDebugUnitTest lintDebug assembleDebug assembleRelease
```

[GitHub Actions](https://github.com/zlyvo/notify/actions/workflows/build.yml) runs tests, lint and builds on pull requests and pushes to `main`. The workflow installs the signed APK on Android 8.0 (API 26) and Android 13 (API 33) emulators, launches Notify and checks Home and Settings. Pull requests and builds without a signed APK test the debug build. The Android-preview artifacts include screenshots and UI dumps. API 33 also checks dark mode.

For a new release, increment both `versionCode` and `versionName` in [app/build.gradle.kts](app/build.gradle.kts). Configure these private Actions secrets using the same signing key for every update.

| Secret | Value |
| --- | --- |
| `KEYSTORE_BASE64` | Base64-encoded release keystore |
| `KEYSTORE_PASSWORD` | Keystore password |
| `KEY_ALIAS` | Signing key alias |
| `KEY_PASSWORD` | Signing key password |

After both emulators pass, a signed build on `main` creates a release tagged `v<versionName>` with a SHA-256 checksum. Existing releases are skipped. You can also run the workflow manually on `main` or push a matching version tag. For offline signing, place only the signed `Notify-v<versionName>.apk` at the root of branch `signed-apks/v<versionName>` before pushing to `main`. When the keystore secret is absent or signing fails, the workflow checks that file’s signature, certificate, package and version before emulator testing. Without either signing option, publishing is skipped. Never commit signing material.

Design and navigation adapted from [WA Bot Engine](https://github.com/zlyvo/wa-bot-engine) under the [MIT license](docs/WA-Bot-Engine-LICENSE). Plus Jakarta Sans is bundled under the [SIL Open Font License](app/src/main/assets/plusjakartasans-OFL.txt).
