Download **Notify-v1.1.0.apk** for Android 8.0 or later. This APK uses the same signing certificate as v1.0.8.

## Firebase push notifications

Receive webhook notifications without running the local HTTP server or inbox polling. Push requires Google Play services, notification permission and a configured [Notify Worker](https://github.com/zlyvo/notify-worker#readme).

1. Open **Settings → Firebase Cloud Messaging**.
2. Enter the HTTPS Worker origin and registration token, then tap **Register device**.
3. Copy the webhook URL from Home and send JSON using the separate webhook token.

Push messages use your notification templates and History. The existing local server and inbox polling options remain available. Use **Disconnect device** before uninstalling to remove your registration from the Worker.
