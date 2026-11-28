# Mouse Lite 0.1.0 — source implementation

Native Android Java + Material Components 3, Windows C++17/Win32 with a lightweight Material 3-inspired owner-drawn interface. Three connection methods share a binary input protocol. No accounts, telemetry, cloud service, screen mirroring, or remote command execution. Source is original, not a modified Mousedroid fork.

## Build the Windows EXE (Windows 10/11, x64)

1. Install [Visual Studio 2022 Community](https://visualstudio.microsoft.com/vs/older-downloads/) or VS 2022 Build Tools. Select **Desktop development with C++**, MSVC v143 x64/x86, Windows 10/11 SDK, and C++ CMake tools for Windows. A free Community license is subject to Microsoft's usage terms. Alternatively install standalone [CMake](https://cmake.org/download/).
2. Extract this source ZIP. Open **x64 Native Tools Command Prompt for VS 2022**, and `cd /d` to the extracted `MouseLite` folder (containing `build-windows.bat`).
3. Run `build-windows.bat`. It configures a Release x64 build and copies the result to `release\MouseLite.exe`. Equivalent commands:

```bat
cmake -S windows -B build-windows -G "Visual Studio 17 2022" -A x64
cmake --build build-windows --config Release
```

Direct CMake output: `build-windows\Release\MouseLite.exe`. The script uses the static MSVC runtime, so no separate VC++ redistributable should be needed. The executable is unsigned; Windows may warn about an unknown publisher. Do not run as admin unless needed for a specific controlled use. Native SendInput cannot inject into elevated programs from a standard process, nor the secure desktop/UAC prompt.

4. Download Google's [SDK Platform-Tools for Windows](https://developer.android.com/tools/releases/platform-tools). Extract the whole `platform-tools` folder next to the EXE, or add it to PATH. Bluetooth does not need ADB.

```
release/
  MouseLite.exe
  platform-tools/
    adb.exe
    AdbWinApi.dll
    AdbWinUsbApi.dll
    ... (keep official package intact)
```

Platform-tools are not redistributed here. The app first searches beside the EXE, then PATH. ADB is invoked directly via CreateProcess, not a shell. Windows wireless pairing code is transiently passed to the local adb process; do not share the connection log or code.

## Build the Android APK

- Install [Android Studio](https://developer.android.com/studio) and Android SDK Platform 35 + Build Tools 35.0.0. Use JDK 17 (Android Studio embedded JDK is usually suitable if compatible with Gradle 8.9). Project pins AGP 8.7.3 and Material Components 1.13.0.
- Open the `android` subfolder in Android Studio. If it asks for a Gradle distribution, choose Gradle 8.9 (or compatible supported version). Sync and choose **Build > Generate App Bundles or APKs > Generate APKs** (wording varies by IDE version). Debug APK: `android/app/build/outputs/apk/debug/app-debug.apk`.
- CLI alternative: install Gradle 8.9 from [Gradle releases](https://gradle.org/releases/), add its `bin` to PATH and set `ANDROID_HOME` to your Android SDK path. Run `build-android.bat` from the project root. It uses a local Gradle installation (no wrapper jar is bundled) and copies the debug APK to `release/MouseLite.apk`. To generate a wrapper for subsequent use, run `gradle -p android wrapper --gradle-version 8.9` once.
- Use the debug APK for your own testing. For distribution, use Android Studio's signed APK build with your own signing key. The debug APK is not a production release. Android minimum API 26 (8.0). Target and compile API 35.

## Automatic GitHub builds and releases (no local SDKs required)

1. Create a GitHub repository with `main` as the default branch. Upload the contents of this MouseLite folder, not the outer folder itself. In particular, `.github/workflows/build.yml` must be at the repository root's `.github/workflows/` path. Git CLI is recommended because hidden folders can be missed by drag-and-drop.
2. Under repository **Settings > Actions > General**, ensure Actions is enabled and **Workflow permissions** is set to **Read and write permissions** so the publish job can create releases and push to `main/release/`. If your organization enforces a restrictive policy, ask the administrator. For direct commits to `main/release/`, branch rules must permit the Actions bot to push.
3. Add signing secrets under **Settings > Secrets and variables > Actions**:
   - **Android release signing (required):** Either `KEYSTORE_REPO` + `KEYSTORE_REPO_TOKEN` (fine-grained PAT with `Contents: Read-only` on a private repo containing `mouselite-release.jks`, or set `ANDROID_KEYSTORE_FILE`) or `ANDROID_KEYSTORE_BASE64`, along with `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, and `ANDROID_KEY_PASSWORD`.
   - **Windows Authenticode signing (optional):** `WINDOWS_CERT_BASE64` (base64 `.pfx`) and `WINDOWS_CERT_PASSWORD`. If omitted, `MouseLite.exe` is built unsigned.
4. Push to `main`, or open **Actions > Build and Release Mouse Lite > Run workflow**, select `main`, and run. Manual builds from other branches compile and upload separate artifacts but do not publish or commit releases.
5. Once protocol tests and both builds pass, the publish job creates `release/MouseLite.exe`, `release/MouseLite.apk`, `release/MouseLite.zip`, `release/SHA256SUMS.txt` and `release/BUILD-INFO.txt`. The ZIP contains the two binaries and build information under a `release/` folder.
6. Download individual files or the ZIP from **Releases > Latest**. The same files are committed to `main/release/` and kept as an Actions artifact named `MouseLite-release` (30 days). The `build-N-A` tag points to the exact source revision used. A new release is created for each successful main build; reruns use a new attempt number.

The publish job uses the built-in `GITHUB_TOKEN`, so no personal access token is needed for releasing under normal repository policies. Build jobs have read-only permissions. Generated-only pushes are ignored, and bot commits do not recursively trigger this workflow. A stale build will not overwrite a newer main branch; the GitHub Release is still retained. A protected-branch push failure can make the workflow red even if the GitHub Release was successfully published. If this occurs, download from Releases or configure an approved branch policy; do not disable required security controls merely to publish binaries.

The Android APK is release-signed with your configured keystore so successive builds install as upgrades. The Windows EXE is signed when `WINDOWS_CERT_BASE64` is configured (self-signed certificates may still trigger Windows SmartScreen unless trusted locally). Platform-tools are not bundled, and runtime/device testing is still required.

## Connect by USB ADB

1. On Android, enable Developer options (tap Build number seven times), then USB debugging. Connect a data-capable USB cable. Approve the PC's RSA prompt. Some phones require their vendor USB driver on Windows.
2. Launch MouseLite.exe. Click Discover. `adb devices -l` should list a device with status `device`, not `unauthorized` or `offline`.
3. Leave serial blank if exactly one USB phone is connected; otherwise enter its serial. Click **Prepare USB**. This sets up the reverse TCP tunnel.
4. Open the Android app > Connect > USB ADB. Enter the eight-digit **phone session code** shown on PC, then connect. This is different from ADB wireless pairing code.

Manual equivalent (in the platform-tools directory):

```bat
adb devices -l
adb -d reverse tcp:47123 tcp:47123
```

If multiple devices, `adb -s YOUR_SERIAL reverse tcp:47123 tcp:47123`.

## Connect by Wireless ADB (Android 11+)

1. Connect PC and phone to the same trusted Wi-Fi/LAN. On Android Developer options, enable Wireless debugging, then open **Pair device with pairing code**.
2. On the PC enter the pairing IP:port and six-digit code, click **Pair wireless ADB**. You can click Discover to list mDNS services. If pairing succeeds, close the pairing popup on phone.
3. Enter the IP:port shown on the main Wireless debugging page (a **different port**), click **Wireless connect**. This runs `adb connect` and `adb reverse` for that device.
4. On phone open Mouse Lite > Connect > Wireless ADB, enter the eight-digit PC phone session code.

Manual commands (examples only; replace addresses and code):

```bat
adb pair 192.168.1.20:37123
adb connect 192.168.1.20:39451
adb -s 192.168.1.20:39451 reverse tcp:47123 tcp:47123
```

If mDNS is blocked use the displayed IP and connection port. If ADB connection resets or phone changes network, repeat Wireless connect to restore the reverse tunnel. Android retries the last connection while the app remains foreground; the PC does not currently rebuild lost tunnels automatically. Older Android (8–10) can use USB-assisted `adb tcpip 5555` then `adb connect IP:5555` and `adb reverse`, but legacy TCP/IP ADB is not encrypted; USB or Bluetooth is preferable. Disable debugging when finished.

## Connect by Bluetooth Classic

1. Pair Android and Windows via their system Bluetooth settings. Both need Bluetooth Classic/RFCOMM support; BLE-only adapters are not sufficient.
2. Launch PC app and click **Enable Bluetooth**. Windows registers a custom authenticated, encrypted RFCOMM SDP service.
3. On phone, Connect > Bluetooth; enter PC session code, approve Nearby devices permission if prompted, then select the paired PC. No discovery/location permission is needed for already bonded devices. If the PC is missing, pair in system settings first and reopen Connect.
4. Stop Bluetooth on the PC to stop its listener. If Bluetooth setup fails, check radio, drivers and system pairing. USB/Wireless ADB are fallback modes.

## Use

- Move finger to move pointer; tap to left-click; two quick taps perform native Windows double-click (subject to Windows double-click timing). Two-finger tap right-clicks. Two-finger slide scrolls; hold then move to drag. Dedicated left/right/middle buttons.
- Keyboard toggle opens native IME and shortcut/function/navigation controls. Ctrl/Alt/Shift/Win are toggle modifiers. Text commits are sent as Unicode UTF-16; modifier + ASCII letters/digits are virtual key shortcuts. Some IME composition, hardware keys, and advanced editor operations may differ from a physical keyboard; test your preferred keyboard. No clipboard read/sync. No Ctrl+Alt+Del injection.
- Sensitivity menu includes scroll speed; saved locally. Material 3 theme follows Android system and uses dynamic color where supported. Windows has manual light/dark toggle, native rounded buttons, tonal cards and system tray. Windows uses GDI rather than Direct2D and uses Segoe UI, not bundled Roboto. Controls are fixed-size; high DPI/landscape and accessibility need physical-device testing.
- Disconnect on phone closes connection; app disconnects when backgrounded to save battery and avoid accidental input. Disconnect on PC rotates code to revoke the session. Idle heartbeat only. No wake lock, background service, scanning loop or direct TCP LAN server.
- Exit the PC receiver when finished. For additional cleanup run `adb -s SERIAL reverse --remove tcp:47123`, `adb disconnect IP:PORT`, and disable debugging when not required.

## Scope / status

This is a source-level MVP, not a verified release. Implemented: native mouse input, taps, drag, scroll, Unicode and key events, modifier shortcuts, USB/wireless ADB setup, bonded Bluetooth RFCOMM, session authorization, foreground reconnect, tray, light/dark and Android dynamic colors. Not implemented in this first version: QR pairing, automatic PC tunnel recovery, startup with Windows, pinch zoom, full desktop dynamic-color selector, advanced Material motion, and universal IME/keyboard parity. No APK/EXE binary or platform-tools are included. No runtime performance metrics have been measured. PC/phone integration, native builds and physical Bluetooth testing are required before distribution.

Portable protocol tests (Linux/macOS with C++17 and JDK 17+): `sh tests/run-portable-tests.sh`. The tests validate matching Java/C++ byte fixtures, signed motion and invalid event rejection, not complete application behavior.

## Smoke test on hardware

- Compile both, launch PC, install APK. Connect USB; move cursor, single/double/right clicks, drag and scroll. Type English and Hindi in Notepad, then test Ctrl+C/V and arrow keys.
- Disconnect during a held modifier and drag; verify Windows releases them. Reconnect with new code after PC Disconnect; old code must fail. Try malformed or wrong session code and confirm no input.
- Repeat for modern Wireless ADB and Bluetooth with Wi-Fi turned off. Check Bluetooth disable and PC exit. Test lost cable, screen rotation, app pause, wrong PIN, dark/light, high DPI, multiple displays and keyboard layouts. Check CPU, RAM and battery on real devices before claiming targets.

References: [Android ADB documentation](https://developer.android.com/tools/adb), [Android Bluetooth permissions](https://developer.android.com/develop/connectivity/bluetooth/bt-permissions), [Microsoft RFCOMM sample](https://learn.microsoft.com/en-us/samples/microsoft/windows-classic-samples/bluetooth-connection-sample/), [Material Components setup](https://github.com/material-components/material-components-android/blob/master/docs/getting-started.md).
