# PassPlay — Google Play Console Submission & Setup Guide

Complete technical and policy checklist matching the exact code in `come.shritechkit.passplay`.

---

## 1. Visual Assets Included (`/playstore-kit/images/`)

All assets are pre-sized to exact Google Play Console pixel specifications (8-bit sRGB PNG):

| Play Console Slot | File Path | Exact Dimensions | Aspect Ratio |
| :--- | :--- | :--- | :--- |
| **App Icon** | `playstore-kit/images/app_icon_512x512.png` | `512 × 512 px` | `1:1` |
| **Feature Graphic** | `playstore-kit/images/feature_graphic_1024x500.png` | `1024 × 500 px` | `~2.05:1` |
| **Phone Screenshot 1 (Home / 6 Games)** | `playstore-kit/images/screenshot_01_home_1080x1920.png` | `1080 × 1920 px` | `9:16` |
| **Phone Screenshot 2 (Guess the Word)** | `playstore-kit/images/screenshot_02_guess_word_1080x1920.png` | `1080 × 1920 px` | `9:16` |
| **Phone Screenshot 3 (Truth or Dare)** | `playstore-kit/images/screenshot_03_truth_or_dare_1080x1920.png` | `1080 × 1920 px` | `9:16` |
| **Phone Screenshot 4 (Secret Identity)** | `playstore-kit/images/screenshot_04_secret_identity_1080x1920.png` | `1080 × 1920 px` | `9:16` |
| **Phone Screenshot 5 (Scoreboard & MVP)** | `playstore-kit/images/screenshot_05_scoreboard_1080x1920.png` | `1080 × 1920 px` | `9:16` |

*(Optional: For 7-inch and 10-inch tablet slots in Play Console, you may also upload these 9:16 screenshots or capture landscape/portrait tablet previews from Android Studio.)*

---

## 2. In-App Products Setup (Monetize → Products → In-app products)

Create all **6 one-time (non-consumable)** managed products using these **exact Product IDs** from `GameModels.kt`:

| Product ID (Exact) | Display Name | Suggested Price (INR / USD) | Description |
| :--- | :--- | :--- | :--- |
| `remove_ads` | Remove Ads | ₹99 / $1.99 | Permanently removes all banner and app-open ads in PassPlay. |
| `pack_college` | College Chaos Pack | ₹79 / $0.99 | Hostel life, exam myths, and campus laughs across party modes. |
| `pack_couples` | Couples Night Pack | ₹79 / $0.99 | Date night secrets, sweet dares, and couple dilemmas. |
| `pack_family` | Family Fun Pack | ₹79 / $0.99 | Wholesome, clean laughs designed for all generations. |
| `pack_spicy` | Spicy 18+ Pack | ₹99 / $1.99 | Bold, flirty party prompts strictly for adults aged 18 and older. |
| `pack_all_access` | All-Access Bundle | ₹249 / $3.99 | Unlocks all 4 themed packs plus permanent ad removal at best value. |

---

## 3. AdMob & Ads Declaration

- **Play Console → App content → Ads:** Select **Yes, my app contains ads**.
- **Active Ad Formats:** Banner Ads (Home, Custom Questions, Premium Packs) + App Open Ads (return launches, 4-hour cooldown, never during gameplay, never on first launch).
- **Production AdMob IDs configured in `release` build:**
  - App ID: `ca-app-pub-6160291948538914~3816441095`
  - Banner: `ca-app-pub-6160291948538914/1266299377`
  - App Open: `ca-app-pub-6160291948538914/3546156352`
- **UMP Consent:** Google User Messaging Platform (UMP) is integrated for EEA/UK/Switzerland GDPR consent, with a **Privacy & Ad Choices** button in Settings. Publish your GDPR message in the AdMob console under **Privacy & messaging** before production rollout.
- **app-ads.txt:** Host your AdMob publisher `app-ads.txt` at the root of your developer website domain linked in Play Console.

---

## 4. Data Safety Form Answers (App content → Data safety)

PassPlay runs **100% offline** with no developer backend, no login, and no analytics SDK. However, Google AdMob and Google Play Billing SDKs collect standard technical identifiers when online:

| Data Safety Question | Recommended Answer | Reason |
| :--- | :--- | :--- |
| Does your app collect or share any required user data types? | **Yes** | Required because Google Mobile Ads SDK (AdMob) collects device/ad IDs for ad delivery & fraud prevention. |
| Is all user data encrypted in transit? | **Yes** | Google Mobile Ads & Play Billing communicate strictly over HTTPS/TLS. |
| Do you provide a way for users to request that their data be deleted? | **No account created** (app does not support account creation) | All game data (players, scores, custom decks) is stored locally on-device and can be erased anytime via **Settings → Reset All Local Data**. |
| **Data Types Collected / Shared (via AdMob SDK):** | | |
| • Device or other IDs (Advertising ID) | Collected & Shared (Advertising or marketing, Fraud prevention) | Used by Google AdMob (`com.google.android.gms.permission.AD_ID`). |
| • Approximate location | Collected (Advertising or marketing, Analytics/Fraud prevention by AdMob via IP) | Standard Google Mobile Ads SDK disclosure. |
| • App interactions & Diagnostics | Collected (Advertising, Fraud prevention, App functionality) | Standard Google Mobile Ads SDK disclosure. |
| • Financial info → Purchase history | Collected (App functionality — handled by Google Play Billing) | Restoring owned packs & Remove Ads entitlement. |

---

## 5. Content Rating (IARC) & Target Audience

- **Target Age Group:** `13–15`, `16–17`, `18 and over` (**Do NOT select Under 13**, since the app has a 13+ age gate, AdMob max ad content rating is `T`, and an optional 18+ Spicy pack).
- **In-app Age Gates:** Built-in `13+` onboarding gate and separate `18+` confirmation gate for the optional Spicy pack.
- **IARC Questionnaire Notes:**
  - Violence / Gambling / Drugs: **No**
  - Mild suggestive themes / humor: **Yes** (due to Truth or Dare & optional 18+ Spicy pack)
  - User-generated content shared online: **No** (custom questions stay strictly local on-device unless user manually exports JSON via Android share sheet)
  - Digital purchases: **Yes** (In-app purchases)

---

## 6. Permissions Audit (`AndroidManifest.xml`)

| Permission | Purpose | Runtime Prompt? |
| :--- | :--- | :--- |
| `INTERNET` | Google AdMob & Google Play Billing only | No (normal) |
| `ACCESS_NETWORK_STATE` | AdMob connectivity check | No (normal) |
| `com.google.android.gms.permission.AD_ID` | Google AdMob Advertising ID declaration (Android 13+) | No (normal) |
| `VIBRATE` | Haptic feedback on tilt, wheel spin, and score events | No (normal) |
| `WRITE_EXTERNAL_STORAGE` (`maxSdkVersion="28"`) | Legacy gallery save for shareable score cards on Android 9 and below (Android 10+ uses zero-permission `MediaStore`) | Only legacy API ≤ 28 |

---

## 7. Pre-Submission Release Checklist

1. Build signed Release AAB (`app-release.aab`) — `isMinifyEnabled = true` and `proguard-rules.pro` are already configured.
2. Verify release `applicationId` is `come.shritechkit.passplay` and `versionCode = 1`, `versionName = "1.0.0"`.
3. Host `PRIVACY_POLICY.md` at a public HTTPS URL (e.g., GitHub Pages or your website) and paste the URL in **Play Console → App content → Privacy policy**.
4. Upload the 512×512 icon, 1024×500 feature graphic, and 5 screenshots from `/playstore-kit/images/`.
5. Configure the 6 in-app products in Play Console and test purchases using a License Tester account on Internal Testing track.
6. Verify your AdMob GDPR UMP consent form is published and test live banner + app-open ads on a registered test device before promoting to Production.
