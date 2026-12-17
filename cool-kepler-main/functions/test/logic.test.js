"use strict";
const test = require("node:test");
const assert = require("node:assert/strict");
const L = require("../logic");

const DEV_A = "aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa";
const DEV_B = "bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb";

test("a fresh sign-in claims the device", () => {
  assert.deepEqual(L.decideSession({ deviceId: DEV_A }, DEV_B, true), { active: true, write: true });
});

test("the device on record stays active", () => {
  assert.deepEqual(L.decideSession({ deviceId: DEV_A }, DEV_A, false), { active: true, write: false });
});

test("a different device without a fresh sign-in is NOT active (gets signed out)", () => {
  assert.deepEqual(L.decideSession({ deviceId: DEV_A }, DEV_B, false), { active: false, write: false });
});

test("no record yet counts as a first claim", () => {
  assert.deepEqual(L.decideSession(null, DEV_A, false), { active: true, write: true });
  assert.deepEqual(L.decideSession({}, DEV_A, false), { active: true, write: true });
});

test("phone B signing in replaces phone A, then A is inactive", () => {
  let session = { deviceId: DEV_A };
  const b = L.decideSession(session, DEV_B, true);
  assert.equal(b.active, true);
  session = { deviceId: DEV_B };
  assert.equal(L.decideSession(session, DEV_A, false).active, false);
  assert.equal(L.decideSession(session, DEV_B, false).active, true);
});

test("purchase is accepted only when purchased and tied to this account", () => {
  const ok = { purchaseState: 0, acknowledgementState: 0, obfuscatedExternalAccountId: L.obfuscatedAccountId("uid1") };
  assert.deepEqual(L.decidePurchase(ok, "uid1"), { ok: true, acknowledged: false });
  assert.equal(L.decidePurchase({ ...ok, acknowledgementState: 1 }, "uid1").acknowledged, true);
  assert.equal(L.decidePurchase(ok, "uid2").code, "wrong-account");
  assert.equal(L.decidePurchase({ ...ok, obfuscatedExternalAccountId: undefined }, "uid1").code, "wrong-account");
});

test("pending, refunded and missing purchases are refused", () => {
  const id = L.obfuscatedAccountId("u");
  assert.equal(L.decidePurchase({ purchaseState: 2, obfuscatedExternalAccountId: id }, "u").code, "pending");
  assert.equal(L.decidePurchase({ purchaseState: 1, obfuscatedExternalAccountId: id }, "u").code, "not-found");
  assert.equal(L.decidePurchase(null, "u").code, "not-found");
});

test("the account id is a stable 64-char hash that hides the uid", () => {
  const a = L.obfuscatedAccountId("someUid");
  assert.equal(a, L.obfuscatedAccountId("someUid"));
  assert.match(a, /^[0-9a-f]{64}$/);
  assert.ok(!a.includes("someUid"));
  assert.notEqual(a, L.obfuscatedAccountId("otherUid"));
});

test("input checks reject bad device ids, products and tokens", () => {
  assert.equal(L.parseSyncInput({ deviceId: "short" }), null);
  assert.equal(L.parseSyncInput({ deviceId: DEV_A + "!" }), null);
  assert.deepEqual(L.parseSyncInput({ deviceId: DEV_A, claim: true }), { deviceId: DEV_A, claim: true });
  assert.deepEqual(L.parseSyncInput({ deviceId: DEV_A }), { deviceId: DEV_A, claim: false });
  const tok = "x".repeat(50);
  assert.equal(L.parseVerifyInput({ deviceId: DEV_A, productId: "pack_nope", purchaseToken: tok }), null);
  assert.equal(L.parseVerifyInput({ deviceId: DEV_A, productId: "pack_rrb", purchaseToken: "tiny" }), null);
  assert.ok(L.parseVerifyInput({ deviceId: DEV_A, productId: "pack_rrb", purchaseToken: tok }));
});

test("there are exactly the six agreed packs", () => {
  assert.deepEqual(L.PRODUCT_IDS, [
    "pack_prometric", "pack_rrb", "pack_pgi", "pack_norcet", "pack_subjectwise", "pack_target_norcet",
  ]);
});

test("rechecks happen after 24 hours", () => {
  const now = 1_000_000_000_000;
  assert.equal(L.needsRecheck(now - 1000, now), false);
  assert.equal(L.needsRecheck(now - L.RECHECK_AFTER_MS - 1, now), true);
  assert.equal(L.needsRecheck(undefined, now), true);
});
