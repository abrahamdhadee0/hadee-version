# Play Console + Firebase checklist (sign-in, paid packs, one active phone)

Menu names in Play Console and Firebase change from time to time. If a name below doesn't match what you see, search the console for the quoted words. Nothing below can be tested from the PC: purchases only work in an app installed from Google Play (see Part E).

Project ids used in the code: Firebase project `com-nursingexam-mcq`, package `com.nursingexam.mcq`, server region `asia-south1` (Mumbai).

---
## Part A – Before anything else
- [ ] Revoke the old Gemini API key in Google AI Studio (it was in the repo's `.env.example` files).
- [ ] Back up the signing key: `C:\Users\abrah\keystores\nursingmcq-upload.jks` and the password in `keystore.properties`. Keep copies in two places that are not this PC. Never email them or put them in Git.
- [ ] Create a Google Play developer account (one-time fee) and finish identity verification.
- [ ] **Payments profile / merchant account** (needed to sell anything): Play Console → *Setup* → *Payments profile* (or the prompt on *Monetize with Play*). Add your bank account and tax details. In-app products cannot be created until this is done.
- [ ] Check Console for the current testing requirement for new personal accounts (a closed test with a minimum number of testers for a minimum number of days). Do it early; it can take weeks.

## Part B – Firebase (server side)
1. [ ] **Upgrade to the Blaze (pay-as-you-go) plan**: Firebase Console → project `com-nursingexam-mcq` → *Upgrade*. Cloud Functions need it. At your size the cost is normally near zero; set a budget alert in Google Cloud Console → *Billing* → *Budgets & alerts*.
2. [ ] **Create the database**: Firebase Console → *Build* → *Firestore Database* → *Create database* → **Production mode** → location **asia-south1 (Mumbai)**. (Location can't be changed later.)
3. [ ] **Enable the Play API**: Google Cloud Console (same project) → *APIs & Services* → *Library* → search **Google Play Android Developer API** → *Enable*.
4. [ ] **Install tools and deploy** (once; repeat after any change in `functions/`). In PowerShell, from the project folder `cool-kepler-main`:
   ```powershell
   npm install -g firebase-tools
   firebase login
   cd functions
   npm install
   npm test
   cd ..
   firebase deploy --only functions,firestore:rules
   ```
   `npm test` must say 11 passing. The deploy creates three functions in `asia-south1`: `sync`, `verifyPurchase`, `onUserDeleted`, and locks Firestore so apps can't read or write it directly.
5. [ ] **Find the server's service-account email**: Google Cloud Console → *Cloud Run* → service `sync` → *Security* tab → "Service account" (looks like `1234567890-compute@developer.gserviceaccount.com`). Copy it; you need it in Part C step 6.
6. [ ] **Keep Authentication settings**: *Authentication* → Email/Password and Google enabled; "email enumeration protection" ON.
7. [ ] **Restrict the Android API key** (recommended): Google Cloud Console → *APIs & Services* → *Credentials* → the Android key → restrict to package `com.nursingexam.mcq` + your SHA-1s.

## Part C – Play Console: link Play Integrity and give the server access
1. [ ] Create the app in Play Console: name "Nursing Officer MCQ CBT", App (not game), Free. Package `com.nursingexam.mcq` is permanent once uploaded.
2. [ ] Set up **Play App Signing** when asked and upload `aab\NursingMCQ-<version>-release.aab` to the **Internal testing** track first (you must upload before products can be bought; see Part E). Rebuild the .aab after this change: the current one in `aab\` is the old version without paid packs.
3. [ ] **Add the Play App Signing fingerprints to Firebase.** Play Console → *Test and release* → *App integrity* → *App signing* → copy **SHA-1** and **SHA-256** of the "App signing key certificate". Firebase Console → *Project settings* → *Your apps* → Android app → *Add fingerprint* (add both). Download a fresh `google-services.json` and replace `app/google-services.json`, then rebuild. Without the SHA-1, Google sign-in fails for Play-installed users; without the SHA-256, Play Integrity (App Check) fails.
4. [ ] **Link the Play Integrity API**: Play Console → *Test and release* → *App integrity* → *Play Integrity API* → *Link a Cloud project* → choose `com-nursingexam-mcq`.
5. [ ] **Turn on App Check**: Firebase Console → *Build* → *App Check* → *Apps* → your Android app → choose **Play Integrity** → *Save*. (The server already refuses any call without a valid App Check token.)
6. [ ] **Give the server read/acknowledge access to Play**: Play Console → *Users and permissions* → *Invite new users* → paste the service-account email from Part B step 5 → under *Account permissions* tick **View app information and download bulk reports (read-only)**, **View financial data, orders, and cancellation survey responses** and **Manage orders and subscriptions** → *Invite user*. Permissions can take up to a few hours to start working.
7. [ ] **Debug builds** (for your own phone while developing): install the debug APK, open the app once, then run (adjust the adb path if needed):
   ```powershell
   & "C:\Users\abrah\android-sdk\platform-tools\adb.exe" logcat -d -s DebugAppCheckProvider
   ```
   Copy the token it prints, then Firebase Console → *App Check* → *Apps* → your app → *⋮* → *Manage debug tokens* → *Add debug token*. Debug builds can then call the server. (Real purchases still need a Play-installed build; see Part E.)

## Part D – Create the 6 in-app products
Play Console → your app → *Monetize with Play* → *Products* → **In-app products** → **Create product**. Do this six times. (The older name for this menu is *Monetize → In-app products*.)

For each product:
1. **Product ID**: exactly as in the table (lowercase). It can never be changed or reused.
2. Click *Next*, then fill **Name** and **Description** from the table.
3. Under **Price**, set the default price to **₹50.00** (India) and apply it to other countries or edit them as you like. The app shows whatever price is set here. The `50` in `PackConfig.kt` is only the fallback text.
4. Click **Save**, then **Activate**. A product that isn't *Active* cannot be bought.

| Product ID | Name | Description |
|---|---|---|
| `pack_prometric` | Prometric / DHA / HAAD / MOH pack | Unlocks every test in the Prometric / DHA / HAAD / MOH folder. |
| `pack_rrb` | RRB Nursing Superintendent pack | Unlocks every test in the RRB Nursing Superintendent folder. |
| `pack_pgi` | PGI Mock Tests pack | Unlocks every PGI PYQ and PGI Chandigarh test. |
| `pack_norcet` | NORCET Mock Tests pack | Unlocks every NORCET MSN, Nursing Foundation and Psychiatric mock test. |
| `pack_subjectwise` | Subject-wise Mock Tests pack | Unlocks every subject-wise mock test (all subjects). |
| `pack_target_norcet` | TARGET NORCET 1.0 pack | Unlocks every TARGET NORCET 1.0 (Prelims) test. |

These are one-time ("managed") products. Do not create them as subscriptions. To change the price later, edit the product's price in the console; no app update is needed (and update `PackConfig.PLACEHOLDER_PRICE_INR` next time you release).

## Part E – Licence testers and how to test a purchase
Licence testers can "buy" without being charged. Do this before testing.
1. [ ] **Add licence testers**: Play Console home (the *All apps* page, not inside one app) → *Settings* (gear) → **License testing** → add the Gmail addresses of the Google accounts on the test phones (each tester needs a different Google account from your developer one if you want to test the "not yours" case) → set *License response* to **RESPOND_NORMALLY** → *Save changes*.
2. [ ] **Internal testing track**: *Test and release* → *Testing* → *Internal testing* → *Testers* tab → create a list and add the same Gmail addresses → *Save*. Create a release with the .aab, *Save*, *Review release*, *Start rollout to Internal testing*.
3. [ ] On each test phone, open the **opt-in link** (*Testers* tab → "Copy link"), accept, then install the app **from Google Play** (not the debug APK). Sideloaded APKs can't pass Play Integrity or buy.
4. [ ] Wait up to a few hours after activating products or inviting the service account before testing.

Test plan (record the result of each):
- [ ] Guest: first test of each folder opens; any other test shows "locked"; tapping opens the unlock screen with "sign in to unlock".
- [ ] Sign in, open a locked test's unlock screen, tap **unlock**: Google's test payment sheet appears, complete it; message "Unlocked. Thank you!" and the pack's tests open.
- [ ] Check Firestore (Firebase Console → *Firestore*): `users/<uid>/purchases/<productId>` and `purchaseTokens/<hash>` exist. In Play Console → *Order management* the order shows as acknowledged.
- [ ] Close and reopen the app, airplane mode on: unlocked tests still open.
- [ ] **One active phone:** sign in with the same account on a second phone. Within about a minute (or when you reopen the first phone) the first phone returns to the sign-in screen with the "signed in on another phone" message. The second phone has the pack (no new purchase) after sign-in.
- [ ] Tap **Restore purchase** on a phone signed in with a different app account but the same Google Play account: it must say the purchase belongs to a different account and must NOT unlock.
- [ ] Refund test: in Play Console → *Order management* refund the test order. Within ~24 hours of the next online check, the pack locks again.
- [ ] Delete account in the app: the user disappears from *Authentication*, and `users/<uid>` and the token document disappear from Firestore.

## Part F – Store listing and policy content
- [ ] Paste title, short and full description from `store-listing.md`.
- [ ] Upload `store-assets\play-icon-512.png` (512x512) and `store-assets\feature-graphic-1024x500.png`.
- [ ] Upload at least 2 phone screenshots taken from the real app (the new light/dark look, a locked row, the unlock screen).
- [ ] Support email: adnannazir18@gmail.com. Category: Education.
- [ ] Host `privacy-policy.html` AND `delete-account.html` at public https URLs (for example GitHub Pages). Put the delete-account URL into the privacy policy where it says "paste your hosted delete-account page URL here", re-generate/re-host it.
- [ ] Enter the privacy policy URL in "Privacy policy" and the delete-account URL in the Data safety "data deletion" question.
- [ ] Data safety: answer exactly as in `data-safety-answers.md` (email, name, user ID, purchase history, install ID / IP; encrypted in transit; deletion available).
- [ ] App access: explain that free tests need no login, packs need an account, and give reviewers a test account (create a throwaway email/password account in the app; never your own password).
- [ ] Content rating questionnaire; target audience (not for children); ads: none.
- [ ] Google Cloud Console → *OAuth consent screen*: app name, support email, developer contact; publish to "In production" so anyone can sign in with Google.
- [ ] Firebase → *Authentication* → *Templates*: set the sender name and customise the password-reset email.

## Part G – After launch
- [ ] Handle deletion-request emails: delete the user in Firebase Console → *Authentication* → *Users* (the server then removes their purchase records automatically), reply to confirm, within 30 days.
- [ ] Watch *Firebase Console → Functions → Logs* for errors named `Google Play API error` (usually means the service account in Part C step 6 lacks permission).
- [ ] Keep the same signing setup for every update and raise `versionCode` in `app/build.gradle.kts` each time.

## Known limits (be honest with yourself and testers)
- The one-active-phone check is a polling check (app opening + every minute while open), so the old phone is signed out within about a minute, not instantly. An old phone that stays offline keeps its unlocked tests for up to 7 days.
- All question files are still bundled in the app file. The paywall controls access inside the app; it can't stop someone who extracts the files from the app package. Real protection means downloading paid packs from the server only after the purchase check (a bigger change).
- A modified copy of the app can skip the lock on the phone, but the server (which needs a genuine app via Play Integrity) won't verify purchases or sync accounts for it.