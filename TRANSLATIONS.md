# Translating NexFusion

NexFusion and its patch bundles use standard Android XML string resources (`strings.xml` and per-app `<app>_patch_strings.xml`) designed to work seamlessly with **Weblate** as well as direct GitHub Pull Requests.

---

## Contributing via Weblate

1. Open the **NexFusion** project on **Hosted Weblate** (`https://hosted.weblate.org` — link coming once Libre hosting approval is active).
2. Choose either the **NexFusion App** component or any app-specific patch component (`youtube`, `music`, `reddit`, `tiktok`, `whatsapp`, etc.).
3. Translate strings in your language — Weblate automatically checks format placeholders (`%s`, `%d`, `%1$s`) and opens batched Pull Requests to GitHub.

### Style Guidelines
- Keep format placeholders (`%s`, `%d`, `%1$s`, `%2$d`) and XML escapes (`\'`, `&amp;`, `\n`) intact.
- Prefer natural, everyday phrasing over overly formal or literal translations.
- Keep app names, brand names, and technical terms (e.g. `NexFusion`, `LSPosed`, `DexKit`, `AMOLED`, `QUIC`) clear and recognizable.

---

## Contributing Directly via GitHub PR

### 1. NexFusion App
1. Copy [`app/src/main/res/values/strings.xml`](app/src/main/res/values/strings.xml) to `app/src/main/res/values-<lang>/strings.xml` (e.g. `values-es/strings.xml`, `values-fr/strings.xml`, `values-pt-rBR/strings.xml`).
2. Omit entries marked `translatable="false"`.
3. Open a Pull Request — Gradle automatically discovers new `values-<lang>/strings.xml` directories at build time and displays the language by its native name in **Settings**.

### 2. Patch Bundles (`Nexfusion-Patches` & `NexFusion-Extras`)
Patch strings live in modular per-app XML files:
- `Nexfusion-Patches`: `bundles/nexfusion/src/main/res/values/<app>_patch_strings.xml`
- `NexFusion-Extras`: `bundles/extras/src/main/res/values/<app>_patch_strings.xml`

Copy the files you want to translate into `values-<lang>/` and open a Pull Request in the respective repository.

---

## Weblate Maintainer Setup Reference

When registering repositories on **Hosted Weblate** (`Libre` plan):

| Repository | Component | File Format | File Mask | Base File |
|---|---|---|---|---|
| `a092devs/NexFusion` | `app` | Android String Resource (XML) | `app/src/main/res/values-*/strings.xml` | `app/src/main/res/values/strings.xml` |
| `a092devs/Nexfusion-Patches` | `strings` | Android String Resource (XML) | `bundles/nexfusion/src/main/res/values-*/strings.xml` | `bundles/nexfusion/src/main/res/values/strings.xml` |
| `a092devs/Nexfusion-Patches` | `<app>` *(e.g. `youtube`, `music`, `reddit`, `spotify`, `common`)* | Android String Resource (XML) | `bundles/nexfusion/src/main/res/values-*/<app>_patch_strings.xml` | `bundles/nexfusion/src/main/res/values/<app>_patch_strings.xml` |
| `a092devs/NexFusion-Extras` | `strings` / `whatsapp_strings` | Android String Resource (XML) | `bundles/extras/src/main/res/values-*/<file>.xml` | `bundles/extras/src/main/res/values/<file>.xml` |
| `a092devs/NexFusion-Extras` | `<app>` *(e.g. `tiktok`, `whatsapp`, `telegram`, `common`)* | Android String Resource (XML) | `bundles/extras/src/main/res/values-*/<app>_patch_strings.xml` | `bundles/extras/src/main/res/values/<app>_patch_strings.xml` |

**Recommended Weblate Settings:**
- **Source language:** `en`
- **Language mapping:** Map `zh_Hans` → `zh-rCN` (and `zh_Hant` → `zh-rTW` if added later)
- **Committer:** Weblate GitHub App / `weblate` (batched PRs with **Auto-merge / Squash** or manual review)
- **Checks:** Enable *Android format* (`%s`, `%1$s`), *XML validity*, and *Unchanged translation* checks
