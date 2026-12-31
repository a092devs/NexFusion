<div align="center">
  <img src="assets/icon.png" width="128" height="128" alt="NexFusion Logo" />
  <h1>NexFusion</h1>
  <p><strong>Apply patches to your favorite Android apps without modifying or reinstalling them.</strong></p>
  <p>
    <a href="https://github.com/a092devs/NexFusion/releases"><img src="https://img.shields.io/github/v/release/a092devs/NexFusion?style=flat&color=1f6feb&labelColor=21262d&logo=github&label=Release" alt="Latest Release" /></a>
    <a href="https://github.com/a092devs/NexFusion/releases"><img src="https://img.shields.io/github/downloads/a092devs/NexFusion/total?style=flat&color=238636&labelColor=21262d&logo=github&label=Downloads" alt="Total Downloads" /></a>
    <img src="https://img.shields.io/badge/Android-8.1%2B-238636?style=flat&labelColor=21262d&logo=android&logoColor=white" alt="Android 8.1+" />
    <img src="https://img.shields.io/badge/Requires-Root%20%2B%20LSPosed-8957e5?style=flat&labelColor=21262d" alt="Requires Root + LSPosed" />
    <a href="https://t.me/NexFusion"><img src="https://img.shields.io/badge/Telegram%20Channel-@NexFusion-2f81f7?style=flat&labelColor=21262d&logo=telegram&logoColor=white" alt="Telegram Channel" /></a>
    <a href="https://t.me/a092devs"><img src="https://img.shields.io/badge/Telegram-@a092devs-2f81f7?style=flat&labelColor=21262d&logo=telegram&logoColor=white" alt="Telegram Support" /></a>
    <a href="LICENSE"><img src="https://img.shields.io/badge/License-GPL--3.0-d29922?style=flat&labelColor=21262d" alt="GPL-3.0" /></a>
  </p>
</div>

---

## What is NexFusion?

**NexFusion** lets you customize supported Android apps without editing or reinstalling their APK files.

- **Keep official apps:** Your apps stay untouched and can still be updated from the Google Play Store.
- **Toggle features anytime:** Turn patches on or off whenever you like.
- **Easy updates:** Patch bundles update directly inside the NexFusion app.

> **Requirements:** Android 8.1+ with **Root** and **LSPosed** installed.

---

## How to Use

1. **Install NexFusion:** Download the latest APK from [Releases](https://github.com/a092devs/NexFusion/releases) and install it.
2. **Enable in LSPosed:** Open LSPosed Manager → **Modules** → enable **NexFusion**, then check the apps you want to patch.
3. **Install Patch Bundles:** Open NexFusion → **Patches** tab → tap **Install** on **NexFusion Patches**.
   - For extra apps, tap **Add Source**, enter `a092devs/NexFusion-Extras`, and install **NexFusion Extras**.
4. **Pick Your Features:** Go to the **Home** tab, tap any app, and toggle the patches you want.
5. **Restart the App:** Tap **Force Stop** and reopen the app for changes to apply.

---

## Appearance & Troubleshooting

- **Appearance:** Go to **Settings → Appearance** to change the theme (**Light**, **Dark**, or **Follow System**), switch between **Material 3** and **Miuix** styles, or toggle the **Floating Navigation Bar** (Miuix).
- **Bug Reports & Logs:** Go to **Settings → Export Logs** to share logs when reporting an issue. You can also turn on **Verbose** logging in **Settings** if more detailed logs are needed.

---

## Supported Apps

### NexFusion Patches (`a092devs/Nexfusion-Patches`)

<details>
<summary><b>Core Apps (9 Targets)</b> — <i>Gboard, Gmail, Google Discover, Google Maps, Google Photos, Reddit, Spotify, YouTube, YouTube Music</i></summary>
<br>

| App | Package | What's Included |
|---|---|---|
| **Gboard** | `com.google.android.inputmethod.latin` | Rounded keys, Google Sans Flex font, AI writing tools, voice typing, OCR scan, clipboard & emoji improvements |
| **Gmail** | `com.google.android.gm` | Hide promotional ad cards in your inbox |
| **Google (Discover)** | `com.google.android.googlequicksearchbox` | Hide sponsored cards and shopping ads |
| **Google Maps** | `com.google.android.apps.maps` | Hide sponsored pins/ads, unlock high refresh rate, AMOLED black theme |
| **Google Photos** | `com.google.android.apps.photos` | Unlimited original-quality backup spoofing |
| **Reddit** | `com.reddit.frontpage` | Hide ads, remove subreddit & profile NSFW warning dialogs, clean share links, Redgifs audio, custom feed sorting, separate search button |
| **Spotify** | `com.spotify.music` | Skip/mute ads, hide upsells and Premium tab, clean share links, show unavailable tracks |
| **YouTube** | `com.google.android.youtube` | Ad-free playback, SponsorBlock, background play, DeArrow, swipe controls, custom speed/quality, miniplayer, ambient mode, hide layout clutter |
| **YouTube Music** | `com.google.android.apps.youtube.music` | Ad-free audio, background play, lyrics, glass navigation bar, hide upgrade prompts |

</details>

### NexFusion Extras (`a092devs/NexFusion-Extras`)

<details>
<summary><b>Social & Messaging (12 App Families)</b> — <i>Discord, Facebook, Facebook Lite, Instagram, LinkedIn, Pinterest, Telegram, TikTok, TikTok Lite, Truecaller, WhatsApp, WhatsApp Business, X</i></summary>
<br>

| App | Package | What's Included |
|---|---|---|
| **Discord** | `com.discord` | **Valenced** loader for newer Discord versions, live plugin installation, **Themes**, and plugin repositories |
| **Facebook** | `com.facebook.katana` | In-app NexFusion settings, hide ads & feed clutter, hide Stories tray/suggested stories, disable auto-refresh, AMOLED dark theme, background playback, download Reels/Stories/videos, clean share links |
| **Facebook Lite** | `com.facebook.lite` | In-app NexFusion settings (font size, video player, ads, debug log), hide sponsored posts, skip sponsored reels & stories, video download & auto next reel, seek bar, double tap to seek, creator profile redirects, system font, open links in default browser |
| **Instagram** | `com.instagram.android` | Download posts/Reels/Stories/Highlights, hide ads, anonymous Story/DM/Live viewing, clean share links, Ghost mode |
| **LinkedIn** | `com.linkedin.android` | Copy text, save documents as PDF, download media, hide ads/suggested posts, anonymous profile viewing |
| **Pinterest** | `com.pinterest` | Download HD images and videos, hide sponsored pins, clean share links |
| **Telegram** | `org.telegram.messenger` *(+ supported clients)* | Ghost mode, anti-delete messages, bypass restricted content & screenshots, hide ads & sponsored messages |
| **TikTok** | `com.zhiliaoapp.musically` / `com.ss.android.ugc.trill` | Watermark-free downloads, ad blocker, region bypass, playback speed & seekbar controls, clean share links |
| **TikTok Lite** | `com.tiktok.lite.go` | Watermark-free downloads, ad blocker, region bypass, playback controls, clean share links |
| **Truecaller** | `com.truecaller` | Enable Premium, hide ads, telemetry, and update prompts |
| **WhatsApp** | `com.whatsapp` / `com.whatsapp.w4b` | In-app NexFusion settings, Ghost mode, freeze last seen, anti-revoke messages/statuses, edited message history, view-once & status downloader, call blocker, custom theming & adjustable floating bar |
| **X (Twitter)** | `com.twitter.android` | Hide promoted posts/ads, video & GIF download, clean share links, hide Premium upsells |

</details>

<details>
<summary><b>Streaming & Video (3 Apps)</b> — <i>Amazon Prime Video, Crunchyroll, JioHotstar</i></summary>
<br>

| App | Package | What's Included |
|---|---|---|
| **Amazon Prime Video** | `com.amazon.avod.thirdpartyclient` | Skip ads, intros, and recaps; allow screenshots |
| **Crunchyroll** | `com.crunchyroll.crunchyroid` | Picture-in-Picture, custom subtitle styles, auto-skip segments, player gestures, allow screenshots |
| **JioHotstar** | `in.startv.hotstar` | Hide ads, unlock Premium/VIP UI, disable analytics, bypass security/proxy checks |

</details>

<details>
<summary><b>Browsers, Utilities, Productivity, Games & Sports (19 Apps)</b> — <i>1.1.1.1, 1DM, Adobe Scan, Alarmy, APKMirror Installer, Battery Guru, Brave Browser, Chess.com, Google Play Store, Heart Rate Monitor, Life360, MacroDroid, NokoPrint, Proton VPN, Pydroid 3, ReadEra, SofaScore, TDM, WPS Office</i></summary>
<br>

| App | Package | What's Included |
|---|---|---|
| **1.1.1.1** | `com.cloudflare.onedotonedotonedotone` | Spoof WARP+ Unlimited UI, disable telemetry, optional SSL pinning bypass |
| **1DM** | `idm.internet.download.manager` | Remove ads and upgrade banners |
| **Adobe Scan** | `com.adobe.scan.android` | Remove ads/tracking, bypass sign-in gates |
| **Alarmy** | `droom.sleepIfUCan` | Unlock Premium features |
| **APKMirror Installer** | `com.apkmirror.helper.prod` | Unlock Ultimate Ad-Free & Android TV |
| **Battery Guru** | `com.paget96.batteryguru` | Unlock Premium, disable ads & consent, analytics, crash reporting, CrashGuard, and update checks |
| **Brave Browser** | `com.brave.browser` | AMOLED dark theme, external download manager, userscripts, tab & UI customization, privacy and browsing tweaks |
| **Chess.com** | `com.chess` | In-app **More → NexFusion Patches** settings, no ads, disable `FLAG_SECURE`, unlock Premium & Puzzles, offline Lichess puzzles, unlock all bots & themes, unlimited Play Coach & Game Review analysis, Stockfish/Cloud Eval engine arrows & eval bar, board arrows, all-square coordinates |
| **Google Play Store** | `com.android.vending` | Hide ads & promotions, sort search results, clean account & manage menus, customize navigation tabs, block self-updates, AMOLED theme |
| **Heart Rate Monitor** | `heartratemonitor.heartrate.pulse.pulseapp` | Disable AppLovin MAX, AdMob, and Bigo ads and skip splash ad wait |
| **Life360** | `com.life360.android.safetymapd` | Unlock Platinum membership UI, disable ads, faster 1s location update cadence |
| **MacroDroid** | `com.arlosoft.macrodroid` | Unlock Pro features |
| **NokoPrint** | `com.nokoprint` | Block ads & trackers, skip welcome screen |
| **Proton VPN** | `ch.protonvpn.android` | Hide upgrade prompts, unlock NetShield toggles, Guest mode |
| **Pydroid 3** | `ru.iiec.pydroid3` | Unlock Premium features, AMOLED dark theme |
| **ReadEra** | `org.readera` | Remove upgrade prompts, keep background TTS active |
| **SofaScore** | `com.sofascore.results` | Remove ads, unlock VIP/Pro features, customize feed & layout |
| **TDM** | `com.tdm.manager` | Unlock Premium, remove ads, disable telemetry, strict TLS |
| **WPS Office** | `cn.wps.moffice_eng` | Unlock Premium & VIP features |

</details>

---

## Upstream Credits

<details>
<summary><b>View Upstream & Open-Source Credits</b> — <i>Frameworks & Bundle Attribution</i></summary>
<br>

NexFusion and its official patch bundles build on open-source frameworks and GPL-3.0 patches from the community:

- **Per-App Ported Credits:** See the full Upstream Credits tables in [Nexfusion-Patches](https://github.com/a092devs/Nexfusion-Patches#upstream-credits) and [NexFusion-Extras](https://github.com/a092devs/NexFusion-Extras#upstream-credits).
- **Frameworks & Core Libraries:** [LSPosed](https://github.com/LSPosed/LSPosed) • [DexKit](https://luckypray.org/DexKit/en/) • [Morphe](https://morphe.software) ([MorpheApp/morphe-patches](https://github.com/MorpheApp/morphe-patches)) • [ReVanced](https://revanced.app) • [Valenced](https://github.com/Valenced/valenced)

</details>

---

## Links

- **Core Bundle:** [a092devs/Nexfusion-Patches](https://github.com/a092devs/Nexfusion-Patches)
- **Extras Bundle:** [a092devs/NexFusion-Extras](https://github.com/a092devs/NexFusion-Extras)
- **Telegram:** [@NexFusion](https://t.me/NexFusion) • [@a092devs](https://t.me/a092devs)
- **License:** [GPL-3.0](LICENSE)
