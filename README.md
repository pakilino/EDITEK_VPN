# EDITEK VPN

A lightweight native Android VPN client built with Kotlin.

## Current status

This repository is being initialized in stages. The first commit establishes the Android project, application identity, and a deliberately honest starter UI. A visible "connected" state will only be shown after a real protocol engine reports a successful tunnel.

## Planned protocol support

- Xray-compatible V2Ray configurations (subject to the supported protocols of the pinned engine).
- WireGuard tunnels over UDP.
- Manual configuration import.
- A configurable directory of authorized public servers.
- Server health and connection-state reporting.

## Engineering principles

- Native Android UI; avoid unnecessary UI frameworks.
- Keep protocol engines isolated behind adapters.
- Never ship hard-coded public server credentials.
- Do not treat reachability checks as proof that a server is trustworthy.
- Do not claim VPN protection until the tunnel is actually established.
- No advertising SDKs, analytics, or account requirement.

## Build

Open the project in a current Android Studio release with JDK 17 and Android SDK 35 installed, then build the `app` module.

Command line (with a locally installed Gradle compatible with the Android Gradle Plugin):

```bash
gradle :app:assembleDebug
```

The generated debug APK is normally at `app/build/outputs/apk/debug/app-debug.apk`.

## Important implementation note

Android's `VpnService` only creates the local TUN interface. A protocol engine must also encrypt, transport, and return packets to a remote endpoint. The app must not create a dummy TUN and label it connected. Protocol integration and end-to-end testing are release requirements.

## License

License to be selected before public distribution. Third-party protocol engines retain their own licenses and notices.
