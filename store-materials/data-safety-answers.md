# Play Console – Data safety answers (Firebase sign-in + paid test packs)

Basis: the app collects data only through Firebase Authentication (sign-in), our own Cloud Functions + Firestore server (purchases and the one-active-phone rule), and Google Play Billing / Play Integrity. No Analytics, ads or crash-reporting SDKs. Re-read Firebase's own page when you fill in the form, it is the authority and can change: https://firebase.google.com/docs/android/play-data-disclosure

## Top-level questions
| Question | Answer |
|---|---|
| Does your app collect or share any of the required user data types? | **Yes – collects** |
| Is all of the user data collected by your app encrypted in transit? | **Yes** (HTTPS everywhere) |
| Do you provide a way for users to request that their data be deleted? | **Yes** – in-app (Options → Account → Delete account) and a web link (host `delete-account.html`, paste its URL) |

## Data types to declare
| Category → type | Collected | Shared | Required/optional | Purposes |
|---|---|---|---|---|
| Personal info → **Email address** | Yes | No | Optional (guests need none) | App functionality; Account management |
| Personal info → **Name** | Yes (Google sign-in only) | No | Optional | Account management |
| Personal info → **User IDs** (Firebase UID) | Yes | No | Optional | App functionality; Account management; Fraud prevention, security |
| Financial info → **Purchase history** (pack bought, Play order ID, purchase token stored on our server) | Yes | No | Optional (only if you buy) | App functionality; Account management |
| Device or other IDs → **random install ID** + IP address / device info seen by Firebase | Yes | No | Optional | App functionality (one active phone per account); Fraud prevention, security, and compliance |

Notes:
- **Shared = No** for all rows: Google (Firebase, Cloud Functions, Firestore, Play) processes the data for us as a service provider, which Play's form does not count as "sharing".
- **Payment details** (card/UPI numbers) are handled by Google Play only. Do NOT declare "Payment info".
- **Play Integrity**: Google returns a pass/fail verdict; we don't store device details from it. If Console's questionnaire for your SDKs lists extra items, follow Console.
- Quiz answers, scores and study history are **not** collected (stay on the device).
- Profile picture from Google sign-in is not stored or shown. If you start using it, add "Photos".

## Other declarations
- **Privacy policy URL:** required – host `privacy-policy.html` publicly and paste the URL.
- **Account deletion:** in-app option + the URL of `delete-account.html` in the "Data deletion" section.
- **Contains in-app purchases:** **Yes** (Store settings → "Contains in-app purchases" is shown automatically once you create products).
- **App access:** free tests work for guests. The paid packs need an account (to bind the purchase). Give Google reviewers a test account: create an email/password account in the app, mark it as such in "App access" with the email and password. Do not use your own real password.
- **Ads:** No. **Target audience:** 18+ / not for children. **Content rating:** educational, answer the IARC questionnaire yourself.
- **Health / financial / news / government:** No (exam practice, not medical advice – keep the disclaimer).

## If you add features later
Analytics, ads, crash reporting, subscriptions, or storing quiz results online change these answers. Update the form, the policy and the in-app Notices first.