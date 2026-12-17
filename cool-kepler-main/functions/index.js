"use strict";
/**
 * Paywall server for Nursing Officer MCQ CBT.
 *
 *  sync            - claims / checks the one active device for the signed-in account, returns the packs owned.
 *  verifyPurchase  - checks a Google Play purchase with Google, acknowledges it, binds it to the account.
 *  onUserDeleted   - removes all of a user's records when their account is deleted.
 *
 * Every call needs a signed-in Firebase user AND a valid App Check (Play Integrity) token.
 * Clients can never read or write the database directly (see firestore.rules).
 */
const { onCall, HttpsError } = require("firebase-functions/v2/https");
const functionsV1 = require("firebase-functions/v1");
const admin = require("firebase-admin");
const { GoogleAuth } = require("google-auth-library");
const { androidpublisher } = require("@googleapis/androidpublisher");
const L = require("./logic");

admin.initializeApp();
const db = admin.firestore();

const REGION = "asia-south1"; // Mumbai. The app uses the same region.
const OPTIONS = { region: REGION, enforceAppCheck: true, timeoutSeconds: 30, maxInstances: 20 };

const play = androidpublisher({
  version: "v3",
  auth: new GoogleAuth({ scopes: ["https://www.googleapis.com/auth/androidpublisher"] }),
});

function requireUid(request) {
  const uid = request.auth && request.auth.uid;
  if (!uid) throw new HttpsError("unauthenticated", "Please sign in.");
  return uid;
}

/** Asks Google about a one-time purchase. Returns null if Google says it doesn't exist. */
async function getPlayPurchase(productId, token) {
  try {
    const res = await play.purchases.products.get({ packageName: L.PACKAGE_NAME, productId, token });
    return res.data;
  } catch (e) {
    const status = e && (e.code || (e.response && e.response.status));
    if (status === 404 || status === 410 || status === 400) return null;
    console.error("Google Play API error", status, e && e.message);
    throw new HttpsError("unavailable", "Couldn't reach Google Play to check the purchase. Try again.");
  }
}

async function acknowledge(productId, token) {
  try {
    await play.purchases.products.acknowledge({ packageName: L.PACKAGE_NAME, productId, token, requestBody: {} });
  } catch (e) {
    // Google refunds unacknowledged purchases after 3 days, so this must not be silent.
    console.error("acknowledge failed", e && e.message);
    throw new HttpsError("unavailable", "Couldn't finish the purchase. Try again in a moment.");
  }
}

/** Reads the packs this user owns; re-checks anything not verified in the last 24h (refunds). */
async function listPacks(uid) {
  const col = db.collection("users").doc(uid).collection("purchases");
  const snap = await col.get();
  const now = Date.now();
  const owned = [];
  await Promise.all(
    snap.docs.map(async (doc) => {
      const p = doc.data();
      if (!L.isProductId(doc.id) || !p.purchaseToken) return;
      if (L.needsRecheck(p.verifiedAt, now)) {
        try {
          const data = await getPlayPurchase(doc.id, p.purchaseToken);
          const verdict = L.decidePurchase(data, uid);
          if (!verdict.ok && verdict.code !== "pending") {
            // Refunded or cancelled: take the unlock away.
            await Promise.all([doc.ref.delete(), db.collection("purchaseTokens").doc(L.tokenKey(p.purchaseToken)).delete()]);
            return;
          }
          await doc.ref.set({ verifiedAt: now }, { merge: true });
        } catch (e) {
          // Google unreachable: keep the unlock and try again at the next check.
        }
      }
      owned.push(doc.id);
    })
  );
  return owned.sort();
}

exports.sync = onCall(OPTIONS, async (request) => {
  const uid = requireUid(request);
  const input = L.parseSyncInput(request.data);
  if (!input) throw new HttpsError("invalid-argument", "Bad request.");

  const userRef = db.collection("users").doc(uid);
  const decision = await db.runTransaction(async (tx) => {
    const snap = await tx.get(userRef);
    const session = snap.exists ? snap.data().session : null;
    const d = L.decideSession(session, input.deviceId, input.claim);
    if (d.write) tx.set(userRef, { session: { deviceId: input.deviceId, claimedAt: Date.now() } }, { merge: true });
    return d;
  });

  if (!decision.active) return { active: false, packs: [] };
  return { active: true, packs: await listPacks(uid) };
});

exports.verifyPurchase = onCall(OPTIONS, async (request) => {
  const uid = requireUid(request);
  const input = L.parseVerifyInput(request.data);
  if (!input) throw new HttpsError("invalid-argument", "Bad request.");

  // Only the active device may unlock things.
  const userRef = db.collection("users").doc(uid);
  const userSnap = await userRef.get();
  const session = userSnap.exists ? userSnap.data().session : null;
  if (!L.decideSession(session, input.deviceId, false).active) {
    throw new HttpsError("failed-precondition", "session-replaced");
  }

  const tokenRef = db.collection("purchaseTokens").doc(L.tokenKey(input.purchaseToken));
  const existing = await tokenRef.get();
  if (existing.exists && existing.data().uid !== uid) {
    throw new HttpsError("already-exists", "This purchase is already linked to a different account.");
  }

  const data = await getPlayPurchase(input.productId, input.purchaseToken);
  const verdict = L.decidePurchase(data, uid);
  if (!verdict.ok) {
    if (verdict.code === "pending") return { status: "pending", packs: await listPacks(uid) };
    throw new HttpsError(verdict.code === "wrong-account" ? "permission-denied" : "not-found", verdict.message);
  }
  if (!verdict.acknowledged) await acknowledge(input.productId, input.purchaseToken);

  const now = Date.now();
  const batch = db.batch();
  batch.set(tokenRef, { uid, productId: input.productId, createdAt: now });
  batch.set(userRef.collection("purchases").doc(input.productId), {
    purchaseToken: input.purchaseToken,
    orderId: data.orderId || null,
    verifiedAt: now,
  });
  await batch.commit();

  return { status: "ok", packs: await listPacks(uid) };
});

/** When an account is deleted, delete everything we hold for it. */
exports.onUserDeleted = functionsV1.region(REGION).auth.user().onDelete(async (user) => {
  const userRef = db.collection("users").doc(user.uid);
  const purchases = await userRef.collection("purchases").get();
  await Promise.all(
    purchases.docs
      .filter((d) => d.data().purchaseToken)
      .map((d) => db.collection("purchaseTokens").doc(L.tokenKey(d.data().purchaseToken)).delete())
  );
  await db.recursiveDelete(userRef);
});
