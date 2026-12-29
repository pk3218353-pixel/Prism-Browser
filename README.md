# Prism Browser

A modern, native Kotlin & Jetpack Compose web browser targeting **Android Phones** and **Android TV** in a single adaptive APK. Built with a translucent glassmorphic UI, DuckDuckGo/Cromite/Fulguris-inspired privacy protections, a 3-mode embedded VPN & Tor suite, and an in-app media sniffer + `yt-dlp`/`FFmpeg` downloader.

> **Current Version:** `1.4.0` (`versionCode = 7`) · **License:** GPL-3.0 · **Min SDK:** Android 8.0 (`26`) · **Target/Compile SDK:** Android 15 (`35`) · **ABIs:** `arm64-v8a`, `armeabi-v7a`, `x86_64`, `universal`

---

## Features

### 1. Adaptive Mobile & Android TV Glassmorphic UI
- **Single Adaptive APK**: Supports both handheld devices and Android TV (`LEANBACK_LAUNCHER` + `tv_banner.xml`, optional `touchscreen` and `leanback` hardware features).
- **Translucent Glass Design**: Multi-layer `AuroraBackdrop` gradients (pauses animation during fullscreen web browsing for GPU efficiency) + custom gallery wallpaper support and specular `GlassSurface` panels.
- **Themes, Palettes & Intensity**: **System**, **Light Glass**, and **Dark Glass** modes paired with 6 color palettes (**Aurora Ocean**, **Sunset Ember**, **Emerald Tide**, **Royal Violet**, **Crimson Dusk**, **Obsidian Mono**) and **Subtle**, **Balanced**, and **Frosted** glass intensity levels.
- **Edge-to-Edge Fullscreen & Visual Tabs**: Auto-hiding top address bar while scrolling, zero bottom bar on webpages, double-back-to-exit protection, and a **Thumbnail Tab Grid** switcher across workspaces.
- **TV D-Pad & Virtual Glass Pointer**: Top command rail for 10-foot screens with D-pad focus highlights and a toggleable **Pointer / Scroll** virtual cursor for desktop/non-TV websites.

### 2. Privacy, Ad Blocking & Fingerprinting Shield
- **Tracker & Ad Blocker**:
  - Domain-level third-party tracker matching (`TrackerBlocklist`) across **Advertising**, **Analytics & Telemetry**, **Social Tracking**, and **Session Replay / Fingerprinting**.
  - Path/query filter matching and custom **AdBlock Plus (ABP)** filter rules (`FilterListEngine`), with per-tab tracker counts and a per-site Shields Pause toggle.
- **Anti-Fingerprinting (`AntiFingerprintShield`)**: Mitigates Canvas 2D readbacks, masks WebGL unmasked vendor/renderer strings, and normalizes `navigator.hardwareConcurrency` and `deviceMemory`.
- **Per-Site Controls & Userscripts**: Toggle JavaScript, cookies, and anti-fingerprinting per host (`SiteRule`), and run custom `UserscriptItem` scripts on matching URLs.
- **Transport & Hygiene**: Automatic HTTPS upgrade with redirect-loop protection, tracking query-parameter stripping (`utm_*`, `fbclid`, `gclid`, `si`, etc.), `Sec-GPC: 1` and `DNT: 1` headers, third-party cookie blocking, Private/Incognito tabs, Tab Workspaces (**Personal**, **Work**, **Media**), and one-tap **Fire Wipe** (`WebDataWiper`).

### 3. Embedded 3-Mode VPN & Privacy Routing
1. **Tor Onion VPN (`TorProxyManager`)**: Embeds Guardian Project's `tor-android` (`libtor.so` via `TorService`) and routes WebView traffic + DNS over SOCKS5 via AndroidX `ProxyController`—genuinely changing your exit IP and country without needing an external server.
2. **Local DoH Shield (`PrismLocalDnsVpnService`)**: Zero-server Android `VpnService` that intercepts DNS traffic locally (`10.111.222.2/32`), blocks tracker domains before resolution, and forwards clean queries via IP-literal **DNS-over-HTTPS** (**Cloudflare** `1.1.1.1`, **AdGuard DNS** `94.140.14.14`, **Quad9** `9.9.9.9`) with protected UDP fallback.
3. **Own WireGuard VPN (`WireGuardTunnelManager`)**: Embeds `wireguard-android` (`GoBackend`) to connect standard WireGuard `.conf` profiles with optional **browser-only split tunneling**. Includes [`server/setup-wireguard.sh`](server/setup-wireguard.sh) to provision your own Ubuntu/Debian VPS or Raspberry Pi WireGuard exit node.
- **Live IP Check (`IpCheckRepository`)**: Verifies visible public IP, city, country, and ISP via GeoJS (with `ipify` fallback), automatically routing checks through Tor's SOCKS5 proxy when Tor mode is active.

### 4. Media Sniffer & `yt-dlp` / `FFmpeg` Downloader
- **Stream Sniffer (`MediaSniffer`)**: Detects progressive videos/audio, HLS (`.m3u8`), and DASH (`.mpd`) streams during page loads, tagging muxed vs. video-only/audio-only tracks.
- **Extractor Engine (`VideoExtractorEngine`)**: Wraps `youtubedl-android` (`yt-dlp` + `FFmpeg`) for reliable format extraction and stream muxing, with background auto-updates on launch (`PrismApplication`).
- **Downloads & Storage (`PrismDownloadService` + `MediaDownloader`)**: Runs downloads inside an Android Foreground Service with live notification progress and **Cancel** (`YoutubeDL.destroyProcessById`), saving into `Downloads/PrismBrowser` or a user-selected SAF folder with a persistent **Downloads** manager supporting tap-to-open and share.

### 5. Search, Live Answers, Home Feed & Utilities
- **8 Search Engines + OpenSearch Autocomplete**: `DuckDuckGo`, `Google`, `Bing`, `Brave`, `Startpage`, `Ecosia`, `Yahoo`, and `Wikipedia`.
- **Instant Omnibox Answers (`OmniboxSuggestionsProvider`)**:
  - Word definitions via `dictionaryapi.dev` (e.g., `define ephemeral` or `meaning serendipity`).
  - Currency conversion via Frankfurter (e.g., `100 USD to EUR`).
  - Instant matching across bookmarks, browsing history, and speed dials.
- **Home Dashboard**:
  - **Live Weather (`WeatherRepository`)**: Uses optional device coarse location (`ACCESS_COARSE_LOCATION`) or manual city override alongside `wttr.in` and Open-Meteo for local forecasts.
  - **Live News (`NewsRepository`)**: Visual BBC RSS thumbnail cards across **Top Stories**, **Technology**, and **Science**.
  - **Custom Quick Launch & Thumbnails**: Customizable 4-column (`Mobile`) / 8-column (`TV`) icon speed dial (add/edit/remove pins) and captured page previews (`ThumbnailStore`) for bookmarks, history, and tabs.
- **Page Tools**: **Find in Page** (match counter + next/prev), Desktop/Mobile User-Agent toggle, Fullscreen Web Video, and **Print to PDF** (`PrintManager`).

---

## Project Structure

```text
prism-browser/
├── app/src/main/java/com/prade/prismbrowser/
│   ├── PrismApplication.kt        # Initializes yt-dlp & FFmpeg and schedules background updates
│   ├── MainActivity.kt            # Single-activity Compose entry, permissions, SAF pickers, VPN consent
│   ├── model/                     # BrowserModels (tabs, workspaces, site rules, VPN states, feeds)
│   ├── data/                      # Preferences, Thumbnails, Weather, News RSS, GeoJS IP check
│   ├── media/                     # MediaSniffer, VideoExtractorEngine (yt-dlp/FFmpeg), MediaDownloader
│   ├── privacy/                   # TrackerBlocklist, FilterListEngine, AntiFingerprintShield, Omnibox, SearchEngine
│   ├── vpn/                       # TorProxyManager, PrismLocalDnsVpnService, DnsPacketCodec, WireGuardTunnelManager
│   ├── webview/                   # PrismWebViewManager (custom WebViewClient, interception, Print-to-PDF)
│   ├── viewmodel/                 # BrowserViewModel & BrowserEvent state orchestration
│   └── ui/                        # Aurora theme, glass components, Home, Stage, Overlays
├── app/src/test/                  # Unit tests (10 suites, 31 tests)
├── gradle/libs.versions.toml      # Centralized dependency versions
└── server/setup-wireguard.sh      # One-shot WireGuard exit-server setup script for Debian/Ubuntu
```

---

## Tech Stack

| Layer | Libraries |
| :--- | :--- |
| Language & Build | Kotlin `2.0.21`, Android Gradle Plugin `8.7.2`, Gradle Wrapper `9.5.0` |
| UI | Jetpack Compose BOM `2024.10.01`, Material 3, Activity Compose `1.9.3` |
| Browser Engine | AndroidX WebKit `1.12.1` (`ProxyController`, `ServiceWorkerController`, algorithmic dark mode) |
| Privacy / VPN | `org.torproject:tor-android` `0.4.8.16`, `com.wireguard.android:tunnel` `1.0.20260102`, Android `VpnService` |
| Media Extraction | `io.github.junkfood02.youtubedl-android` `0.18.1` (`library`, `ffmpeg`) |
| Testing | JUnit `4.13.2` |

---

## Build & Test

### Prerequisites
- Android Studio / Android SDK (`compileSdk 35`, Java 17+)
- Set `sdk.dir` in `local.properties` (excluded from Git via `.gitignore`)

### Commands (Windows PowerShell)

```powershell
# Point JAVA_HOME to Android Studio's JBR if java is not in PATH
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"

# Run all unit tests (10 suites, 31 tests)
.\gradlew.bat testDebugUnitTest

# Build debug APK (mobile + Android TV universal APK)
.\gradlew.bat assembleDebug
```

Built debug APKs are output under `app\build\outputs\apk\debug\`.

---

## Self-Hosted WireGuard Server (Optional)

To run your own exit node for the **Own WireGuard VPN** mode on an Ubuntu/Debian VPS or Raspberry Pi:

```bash
sudo bash server/setup-wireguard.sh
```

The script configures `wg0`, enables IPv4 forwarding/NAT masquerade, and prints a ready-to-import `[Interface]` / `[Peer]` client profile to paste into **Prism Browser → VPN → Add Profile**.

---

## Acknowledgments & Third-Party Notices

- Built with concepts inspired by **DuckDuckGo Android**, **Cromite**, **Fulguris**, and **Tor Browser**.
- Embeds [`tor-android`](https://github.com/guardianproject/tor-android), [`wireguard-android`](https://git.zx2c4.com/wireguard-android/), and [`youtubedl-android`](https://github.com/yausername/youtubedl-android) (with `FFmpeg`).
- Free public endpoints used by optional dashboard/omnibox features: [GeoJS](https://www.geojs.io/), [wttr.in](https://wttr.in/), [Open-Meteo](https://open-meteo.com/), [BBC RSS](https://www.bbc.co.uk/news), [Free Dictionary API](https://dictionaryapi.dev/), and [Frankfurter](https://www.frankfurter.app/).
- **License**: Licensed under the [GNU General Public License v3.0](LICENSE) (aligns cleanly with bundled `FFmpeg` / `youtubedl-android` / `tor-android` components).
