# Prism Browser

**A privacy-first, glassmorphic Android web browser & TV launcher featuring an embedded 3-mode VPN (Tor, Local DoH, WireGuard) and built-in `yt-dlp` + `FFmpeg` media downloader.**

![Version](https://img.shields.io/badge/version-1.4.0-6366f1?style=for-the-badge)
![Platform](https://img.shields.io/badge/Android-8.0%2B%20(Mobile%20%26%20TV)-3ddc84?style=for-the-badge&logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-2.0.21-7f52ff?style=for-the-badge&logo=kotlin&logoColor=white)
![Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285f4?style=for-the-badge)
![License](https://img.shields.io/badge/License-GPL--3.0-blue?style=for-the-badge)

Prism Browser targets both **Android Phones** and **Android TV** (`LEANBACK_LAUNCHER` + D-pad virtual cursor) inside a single adaptive Kotlin + Jetpack Compose codebase. It combines frosted aurora glassmorphism with DuckDuckGo/Cromite-inspired anti-tracking, zero-config Tor / DNS-over-HTTPS / self-hosted WireGuard routing, and an integrated multi-resolution stream sniffer & downloader.

---

## Download & Test (v1.4.0 Signed Release APKs)

Download the release-signed, R8-minified APK matching your device from the [`releases/`](releases/) folder:

| Build Variant | Size | Target Device | Download |
| :--- | :--- | :--- | :--- |
| **`arm64-v8a`** | `57.5 MB` | Android Phones & Tablets (64-bit ARM) | [**Download Mobile APK (`arm64-v8a`)**](https://github.com/pk3218353-pixel/Prism-Browser/raw/main/releases/prism-browser-v1.4.0-arm64-v8a-release.apk) |
| **`armeabi-v7a`** | `51.2 MB` | Android TV & 32-bit Android Devices | [**Download TV APK (`armeabi-v7a`)**](https://github.com/pk3218353-pixel/Prism-Browser/raw/main/releases/prism-browser-v1.4.0-armeabi-v7a-release.apk) |

> **Release Signing Certificate (`CN=Prism Browser`):**
> `SHA-256`: `e81e48132db6ab4eec300eb14a49d4b8b77c2986db66756ea029530604c628c3`

---

## Screenshots

| Home Dashboard & Quick Launch | Themes, Wallpapers & Search | Embedded 3-Mode VPN & Tor Hub |
| :---: | :---: | :---: |
| <img src="docs/screenshots/01_home_dashboard.png" alt="Home Dashboard" width="240" /> | <img src="docs/screenshots/02_themes_glass.png" alt="Themes & Settings" width="240" /> | <img src="docs/screenshots/03_vpn_hub.png" alt="Embedded VPN Hub" width="240" /> |
| Glassmorphic dashboard with live Weather, Bookmarks, Quick Launch pins (`+ Add Pin` / `Edit`), Live News carousel & floating dock. | **System / Light / Dark Glass**, 6 color themes, custom background wallpaper, glass intensity presets, and 8 search engines. | Switch between **Tor Onion VPN** (SOCKS5), **Local DoH Shield** (AdGuard / Cloudflare / Quad9), or **WireGuard** with browser-only split tunneling. |

| Edge-to-Edge Quick Menu | Full-Page Print to PDF | Visual Tab Grid & Workspaces |
| :---: | :---: | :---: |
| <img src="docs/screenshots/04_quick_menu.png" alt="Quick Actions Menu over example.org" width="240" /> | <img src="docs/screenshots/05_print_to_pdf.png" alt="Print to PDF of example.org" width="240" /> | <img src="docs/screenshots/06_tab_grid.png" alt="Thumbnail Tab Grid & Workspaces" width="240" /> |
| Translucent top bar + `⋮` actions: **Find in Page**, **Pin to Home**, **Desktop UA**, **Media Sniffer**, **Fire Wipe**. | Export any open webpage directly to multi-page PDF via Android `PrintManager`. | Thumbnail cards across **Personal**, **Work**, and **Media** workspaces. |

### Android TV (`1080p` Leanback & Virtual Pointer)

| TV Home Dashboard & Search Logos | Embedded VPN Hub (TV) | Web Browsing & Virtual Glass Pointer |
| :---: | :---: | :---: |
| <img src="docs/screenshots/tv_01_home.png" alt="Android TV Home Dashboard" width="280" /> | <img src="docs/screenshots/tv_02_vpn_hub.png" alt="Android TV Embedded VPN Hub" width="280" /> | <img src="docs/screenshots/tv_03_web_stage.png" alt="Android TV WebView and Pointer" width="280" /> |
| 10-foot glassmorphic layout with top D-pad rail, Bookmarks, Quick Launch, and search engine logo selector. | Full 3-mode VPN control (Tor Onion, Local DoH Shield, WireGuard `.conf` / KeyPair) tailored for TV remotes. | Edge-to-edge TV browsing on `example.org` with toggleable **Pointer / Scroll** virtual mouse cursor & Print PDF. |

---

## Key Features

### 1. Adaptive Mobile & Android TV Glassmorphic UI
- **Single Adaptive APK**: Supports handheld touchscreens and Android TV (`LEANBACK_LAUNCHER` + `tv_banner.xml`), including a D-pad command rail and toggleable **Pointer / Scroll** virtual mouse cursor.
- **Translucent Glass & Wallpapers**: Multi-layer `AuroraBackdrop` gradients (automatically pauses animation during fullscreen browsing) + custom gallery wallpaper picker and specular `GlassSurface` panels.
- **Themes & Intensity**: **System**, **Light Glass**, and **Dark Glass** modes paired with 6 palettes (**Aurora Ocean**, **Sunset Ember**, **Emerald Tide**, **Royal Violet**, **Crimson Dusk**, **Obsidian Mono**) and **Subtle / Balanced / Frosted** glass intensity.
- **Clean Fullscreen Browsing**: Auto-hiding top address pill while scrolling, zero bottom bar over webpages, double-back-to-exit guard, and a **Thumbnail Tab Grid** across workspaces.

### 2. Privacy, Ad Blocking & Anti-Fingerprinting
- **Tracker & Ad Shield**: Domain-level third-party tracker blocking (`TrackerBlocklist`), AdBlock Plus (ABP) filter-rule matching (`FilterListEngine`), per-tab blocked counts, and one-tap site pause.
- **Anti-Fingerprinting (`AntiFingerprintShield`)**: Mitigates Canvas 2D readback, masks WebGL renderer/vendor strings, and normalizes `navigator.hardwareConcurrency` and `deviceMemory`.
- **Per-Site Rules & Userscripts**: Toggle JavaScript, cookies, and anti-fingerprinting per host (`SiteRule`), and run custom `UserscriptItem` scripts.
- **Hygiene & Safety**: Automatic HTTPS upgrades with loop guard, URL tracking parameter stripping (`utm_*`, `fbclid`, `gclid`, `si`), `Sec-GPC: 1` & `DNT: 1` headers, Private/Incognito tabs, and one-tap **Fire Wipe** (`WebDataWiper`).

### 3. Embedded 3-Mode VPN & Privacy Routing
1. **Tor Onion VPN (`TorProxyManager`)**: Embeds Guardian Project's `tor-android` (`libtor.so` via `TorService`) and routes WebView traffic + DNS over SOCKS5 via AndroidX `ProxyController`—changing your public IP without any external VPS.
2. **Local DoH Shield (`PrismLocalDnsVpnService`)**: Zero-server Android `VpnService` that inspects DNS queries locally (`10.111.222.2/32`), blocks tracker domains pre-resolution, and forwards clean lookups via IP-literal **DNS-over-HTTPS** (**Cloudflare**, **AdGuard DNS**, **Quad9**).
3. **Own WireGuard VPN (`WireGuardTunnelManager`)**: Embeds `wireguard-android` (`GoBackend`) for WireGuard `.conf` profiles with optional **browser-only split tunneling**. Includes [`server/setup-wireguard.sh`](server/setup-wireguard.sh) to provision your own Ubuntu/Debian VPS or Raspberry Pi exit node.
- **Live IP Check (`IpCheckRepository`)**: Verifies public IP, city, country, and ISP via GeoJS (`ipify` fallback), routing checks through Tor's SOCKS5 proxy when Tor mode is active.

### 4. Media Sniffer & `yt-dlp` / `FFmpeg` Foreground Downloader
- **Live Stream Sniffer (`MediaSniffer`)**: Intercepts progressive MP4/audio, HLS (`.m3u8`), and DASH (`.mpd`) streams during page playback.
- **Multi-Format Extractor (`VideoExtractorEngine`)**: Powered by `youtubedl-android` (`yt-dlp` + `FFmpeg`) to extract adaptive/direct streams from supported open-web media pages with estimated sizes and automatic audio/video muxing.
- **Foreground Download Service (`PrismDownloadService`)**: Continues large downloads smoothly in the background with a live notification progress bar, **Cancel** button (`YoutubeDL.destroyProcessById`), persistent **Downloads** history, and direct Open / Share actions.

### 5. Search, Dashboard & Page Tools
- **8 Search Engines + Autocomplete**: `DuckDuckGo`, `Google`, `Bing`, `Brave`, `Startpage`, `Ecosia`, `Yahoo`, and `Wikipedia`.
- **Instant Omnibox Answers**: Live word definitions (`define ephemeral`) and currency conversions (`100 USD to EUR`), alongside instant history/bookmark/speed-dial matches.
- **Home Dashboard**: Local Weather (GPS coarse location or manual city), BBC RSS **Live News** thumbnail carousel (**Top Stories**, **Technology**, **Science**), and customizable **Quick Launch** pins (add, edit, reorder, or pin any active site).
- **Page Utilities**: **Find in Page** with live match counter (`current/total`), **Desktop Site** toggle, Fullscreen video playback, and **Print to PDF**.

---

## Project Structure

```text
prism-browser/
├── app/src/main/java/com/prade/prismbrowser/
│   ├── PrismApplication.kt        # Initializes yt-dlp & FFmpeg and schedules background updates
│   ├── MainActivity.kt            # Single-activity Compose host, permissions, SAF pickers, VPN consent
│   ├── model/                     # BrowserModels (tabs, workspaces, site rules, VPN states, feeds)
│   ├── data/                      # Preferences, Thumbnails, Weather, News RSS, GeoJS IP check
│   ├── media/                     # PrismDownloadService, MediaSniffer, VideoExtractorEngine, MediaDownloader
│   ├── privacy/                   # TrackerBlocklist, FilterListEngine, AntiFingerprintShield, Omnibox, SearchEngine
│   ├── vpn/                       # TorProxyManager, PrismLocalDnsVpnService, DnsPacketCodec, WireGuardTunnelManager
│   ├── webview/                   # PrismWebViewManager (WebViewClient interception, Find in Page, Print-to-PDF)
│   ├── viewmodel/                 # BrowserViewModel & BrowserEvent unidirectional state flow
│   └── ui/                        # Aurora theme, glass components, Home, Stage, Overlays
├── app/src/test/                  # Unit tests (10 suites, 31 tests)
├── docs/screenshots/              # Live device screenshots embedded in README
├── releases/                      # Signed arm64-v8a (Mobile) & armeabi-v7a (TV) APKs for direct testing
├── gradle/libs.versions.toml      # Centralized dependency versions
└── server/setup-wireguard.sh      # One-shot WireGuard exit-server setup script for Debian/Ubuntu
```

---

## Build & Test

### Prerequisites
- Android Studio / Android SDK (`compileSdk 35`, `minSdk 26`, Java `17+`)
- Set `sdk.dir` in `local.properties` (excluded from Git)

### Commands (Windows PowerShell)

```powershell
# Point JAVA_HOME to Android Studio's JBR if java is not in PATH
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"

# Run all unit tests (10 suites, 31 tests)
.\gradlew.bat testDebugUnitTest

# Build debug APK
.\gradlew.bat assembleDebug

# Build signed minified split APKs (requires private keystore.properties)
.\gradlew.bat assembleRelease
```

---

## Self-Hosted WireGuard Server (Optional)

Run your own exit node on an Ubuntu/Debian VPS or Raspberry Pi:

```bash
sudo bash server/setup-wireguard.sh
```

The script configures `wg0`, enables IPv4 forwarding and NAT masquerading, and prints a ready-to-import `[Interface]` / `[Peer]` client profile to paste into **Prism Browser → VPN → Add .conf**.

---

## Acknowledgments & License

- Privacy and UX design inspired by **DuckDuckGo Android**, **Cromite**, **Fulguris**, and **Tor Browser**.
- Embeds [`tor-android`](https://github.com/guardianproject/tor-android), [`wireguard-android`](https://git.zx2c4.com/wireguard-android/), and [`youtubedl-android`](https://github.com/yausername/youtubedl-android) (with `FFmpeg`).
- Optional dashboard/omnibox lookups use public APIs: [GeoJS](https://www.geojs.io/), [wttr.in](https://wttr.in/), [Open-Meteo](https://open-meteo.com/), [BBC RSS](https://www.bbc.co.uk/news), [Free Dictionary API](https://dictionaryapi.dev/), and [Frankfurter](https://www.frankfurter.app/).
- Licensed under the [**GNU General Public License v3.0**](LICENSE).
