# Google Play Store Publishing Checklist — TickTock Sky (`v2.1.1`)

Everything in the codebase, build pipeline, privacy compliance, and store artwork is ready. Follow these steps to publish `com.ticktocksky.app` in Google Play Console.

---

## Step 1: Build Your Signed Release Android App Bundle (`.aab`)

Google Play **requires** an `.aab` signed with your private **upload keystore** (it rejects debug-signed builds).

Run the included helper script from `ticktock-sky/`:

```bash
cd ticktock-sky
./play-store/build-play-release.sh
```

What this script does:
1. If `ticktock-sky/keystore.properties` does not exist yet, it prompts you for a password (or generates a strong password), creates `ticktock-sky/upload-keystore.jks` (RSA 2048-bit PKCS12, valid 10,000 days), and writes `ticktock-sky/keystore.properties` (`chmod 600`, gitignored).
2. Builds the R8-minified, resource-shrunk release bundle:
   - **Upload file:** `ticktock-sky/app/build/outputs/bundle/release/app-release.aab`
   - **R8 Mapping file (auto-bundled inside AAB):** `ticktock-sky/app/build/outputs/mapping/release/mapping.txt`
3. Verifies the `.aab` signature with `jarsigner -verify`.

> **CRITICAL BACKUP:** Store `upload-keystore.jks` and `keystore.properties` in a password manager (e.g., 1Password / iCloud Keychain). Never commit them to git.

---

## Step 2: Publish the Public HTTPS Privacy Policy URL (60 seconds)

Google Play Families Policy **requires a live public HTTPS Privacy Policy URL** (not a private repo link or PDF).

Because `etandon-coatue/experimental` is currently a **private** repository, publish `ticktock-sky/play-store/privacy-policy.html` using any free static host:

- **Option A — GitHub Pages (free, fastest):**
  1. Create a tiny public GitHub repo named `ticktock-sky-site` (or `ticktock-sky-privacy`).
  2. Copy `ticktock-sky/play-store/privacy-policy.html` into that repo as `index.html` and push to `main`.
  3. Enable **Settings → Pages → Deploy from branch (`main` / `/root`)**.
  4. Your public HTTPS URL will be `https://<your-github-username>.github.io/ticktock-sky-site/`.
- **Option B — Cloudflare Pages / Netlify Drop:** Drag-and-drop a folder containing `privacy-policy.html` renamed to `index.html` to get an instant `https://*.pages.dev` or `https://*.netlify.app` URL.

Verify the URL loads publicly in an incognito browser before pasting it into Play Console.

---

## Step 3: Set Up Google Play Console

1. Sign in to [Google Play Console](https://play.google.com/console) (one-time **$25 USD** developer registration fee if you don't already have an account).
   - **Account Type Note:**
     - **Personal accounts created on or after Nov 13, 2023** must run a **Closed Test** with at least **12 opted-in testers continuously for 14 days** before applying for Production access (recruit ~15–20 friends/family so dropouts don't reset the 14-day clock).
     - **Organization accounts** (with a D-U-N-S number) and **Personal accounts created before Nov 13, 2023** can publish directly to Production.
2. Click **Create app**:
   - App name: `TickTock Sky: Kids Clock`
   - Default language: `English (United States)`
   - App or game: `App`
   - Free or paid: `Free`
   - Accept Developer Program Policies & US export laws.

---

## Step 4: Complete App Content & Store Listing

Use the pre-written answers in `play-store/STORE_LISTING.md`:
1. **Policy → App content:**
   - **Privacy policy:** Paste your public HTTPS URL from Step 2.
   - **App access:** All functionality available without restrictions.
   - **Ads:** No.
   - **Content ratings (IARC):** Complete questionnaire (`Education`, No to all sensitive content → `Everyone`).
   - **Target audience and content:** Select **Ages 6–8** (Designed for Families compliant).
   - **Data safety:** **No** data collected or shared.
   - **Advertising ID:** **No**.
2. **Grow → Store presence → Main store listing:**
   - Copy **App name**, **Short description**, and **Full description** from `STORE_LISTING.md`.
   - Upload graphics from `play-store/graphics/`:
     - **App icon (512×512 PNG):** `play-store/graphics/icon-512x512.png`
     - **Feature graphic (1024×500 PNG):** `play-store/graphics/feature-graphic-1024x500.png`
     - **Phone screenshots:** `play-store/graphics/screenshots/phone_*.png`
     - **10-inch Tablet screenshots:** `play-store/graphics/screenshots/tablet_*.png` (also reuse for 7-inch Tablet slot to earn the **Designed for Tablets** badge!)

---

## Step 5: Upload `app-release.aab` & Roll Out

1. Go to **Release → Testing → Closed testing** (required first for post-Nov-2023 personal accounts) or **Release → Production** (for Organization / older personal accounts).
2. Opt into **Play App Signing** (recommended & required for new apps — Google manages the final distribution key while your `upload-keystore.jks` signs uploads).
3. Upload `ticktock-sky/app/build/outputs/bundle/release/app-release.aab`.
4. Paste the **Release notes** from `STORE_LISTING.md`.
5. Click **Next → Save → Send changes for review**.

### Pre-Flight Verification Already Completed
- `targetSdk = 35` (Android 15 — meets Google Play 2025/2026 requirement)
- `minSdk = 26` (Android 8.0+)
- Zero network permissions (`INTERNET` absent), zero `AD_ID`, zero third-party tracking SDKs
- 16 KB page-size ELF alignment verified (`PT_LOAD p_align = 16384` on `arm64-v8a` & `x86_64`)
- R8 minification + resource shrinking enabled (~2.8 MB `.aab` with bundled `proguard.map`, ~1.2 MB user download)
- In-app Privacy Policy accessible behind the 3-second Parent Gate
- Verified across 6 screen form factors × Portrait & Landscape × up to 1.5× font scale
