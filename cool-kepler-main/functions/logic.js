"use strict";
// Pure rules for the paywall server. No network or database access here, so they are unit-tested.
const crypto = require("crypto");

const PACKAGE_NAME = "com.nursingexam.mcq";

// Must match PackCatalog.kt in the app.
const PRODUCT_IDS = [
  "pack_prometric",
  "pack_rrb",
  "pack_pgi",
  "pack_norcet",
  "pack_subjectwise",
  "pack_target_norcet",
];

const RECHECK_AFTER_MS = 24 * 60 * 60 * 1000;

function sha256Hex(text) {
  return crypto.createHash("sha256").update(text, "utf8").digest("hex");
}

/** The id the app attaches to a purchase so Google returns it to us. Never contains the email or uid. */
function obfuscatedAccountId(uid) {
  return sha256Hex("nursingmcq:" + uid);
}

function tokenKey(purchaseToken) {
  return sha256Hex(purchaseToken);
}

function isProductId(id) {
  return typeof id === "string" && PRODUCT_IDS.includes(id);
}

const DEVICE_ID = /^[A-Za-z0-9-]{16,64}$/;

function parseSyncInput(data) {
  const d = data || {};
  if (typeof d.deviceId !== "string" || !DEVICE_ID.test(d.deviceId)) return null;
  return { deviceId: d.deviceId, claim: d.claim === true };
}

function parseVerifyInput(data) {
  const d = data || {};
  if (typeof d.deviceId !== "string" || !DEVICE_ID.test(d.deviceId)) return null;
  if (!isProductId(d.productId)) return null;
  if (typeof d.purchaseToken !== "string" || d.purchaseToken.length < 10 || d.purchaseToken.length > 2000) return null;
  return { deviceId: d.deviceId, productId: d.productId, purchaseToken: d.purchaseToken };
}

/**
 * One account, one active device.
 * - claim (a fresh sign-in): this device becomes the active one.
 * - otherwise: this device is active only if it is the one on record. A missing record is
 *   treated as a first claim.
 * Returns { active, write }.
 */
function decideSession(session, deviceId, claim) {
  if (claim) return { active: true, write: true };
  if (!session || typeof session.deviceId !== "string") return { active: true, write: true };
  if (session.deviceId === deviceId) return { active: true, write: false };
  return { active: false, write: false };
}

/**
 * Google's answer for a one-time product (purchases.products.get).
 * purchaseState: 0 purchased, 1 canceled/refunded, 2 pending.
 */
function decidePurchase(play, uid) {
  if (!play || typeof play !== "object") {
    return { ok: false, code: "not-found", message: "Purchase not found." };
  }
  if (play.purchaseState === 2) {
    return { ok: false, code: "pending", message: "Your payment is still pending. The pack unlocks once it completes." };
  }
  if (play.purchaseState !== 0) {
    return { ok: false, code: "not-found", message: "This purchase is no longer valid." };
  }
  if (play.obfuscatedExternalAccountId !== obfuscatedAccountId(uid)) {
    return { ok: false, code: "wrong-account", message: "This purchase belongs to a different account." };
  }
  return { ok: true, acknowledged: play.acknowledgementState === 1 };
}

function needsRecheck(verifiedAtMs, nowMs) {
  return typeof verifiedAtMs !== "number" || nowMs - verifiedAtMs > RECHECK_AFTER_MS;
}

module.exports = {
  PACKAGE_NAME,
  PRODUCT_IDS,
  RECHECK_AFTER_MS,
  obfuscatedAccountId,
  tokenKey,
  isProductId,
  parseSyncInput,
  parseVerifyInput,
  decideSession,
  decidePurchase,
  needsRecheck,
};
