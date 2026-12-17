/**
 * The real Firestore layer (src/store.ts) and security rules, against the local emulator.
 * Run with: npm run test:emulator. Skipped by plain `npm test`, which has no emulator.
 */
import { strict as assert } from "node:assert";
import { beforeEach, describe, it } from "node:test";
import { initializeApp } from "firebase-admin/app";
import { getFirestore } from "firebase-admin/firestore";
import { bangkokDay, chargeReading, DEFAULT_CONFIG, refundReading } from "../src/core/quota";
import { firestoreStore } from "../src/store";

const host = process.env.FIRESTORE_EMULATOR_HOST;
const projectId = "demo-iching";

describe("firestore store", { skip: !host && "needs the Firestore emulator" }, () => {
  const db = host ? getFirestore(initializeApp({ projectId }, "store-test")) : (null as never);
  const store = host ? firestoreStore(db) : (null as never);
  const cfg = { ...DEFAULT_CONFIG, freeDailyReadings: 1, freeReadingsPerDevice: 1, minSecondsBetweenReadings: 0, welcomeReadings: 0, premiumDailyReadings: 10, adRewardsPerDay: 2 };

  const userDoc = async (uid: string) => (await db.doc(`users/${uid}`).get()).data();
  const seed = (uid: string, coins: number) =>
    db.doc(`users/${uid}`).set({ coins, premiumUntil: null, usage: { day: bangkokDay(Date.now()), free: 1, premium: 0, adEarned: 0, adUsed: 0 }, lastReadingAt: null });
  const spendOne = (uid: string) =>
    store.quotaTx(uid, null, (user, device) => {
      const d = chargeReading(user, device, cfg, Date.now());
      return d.ok ? { user: d.user, device: d.device, result: d.charge as string } : { result: d.reason as string };
    });

  beforeEach(async () => {
    await fetch(`http://${host}/emulator/v1/projects/${projectId}/databases/(default)/documents`, { method: "DELETE" });
  });

  it("credits a pack once when the app and the webhook race", async () => {
    const results = await Promise.all(Array.from({ length: 10 }, () => store.grantCoins("u1", "GPA.1", 10)));
    assert.equal(results.filter(Boolean).length, 1);
    assert.equal((await userDoc("u1"))?.coins, 10);
  });

  it("credits a pack once across accounts, when RevenueCat transfers the purchase", async () => {
    assert.equal(await store.grantCoins("u1", "GPA.1", 10), true);
    assert.equal(await store.grantCoins("u2", "GPA.1", 10), false);
    assert.equal((await userDoc("u2"))?.coins ?? 0, 0);
  });

  it("keeps a transaction marked as credited after the account that bought it is deleted", async () => {
    await store.grantCoins("u1", "GPA.1", 10);
    await store.deleteUser("u1");
    assert.equal(await store.grantCoins("u2", "GPA.1", 10), false);
  });

  it("honours a marker written before markers moved out of the user document", async () => {
    await db.doc("users/u1/coinGrants/GPA_1").set({ coins: 10, at: 1 });
    assert.equal(await store.grantCoins("u1", "GPA.1", 10), false);
  });

  it("takes a refunded pack back once and never below zero", async () => {
    await store.grantCoins("u1", "GPA.1", 10);
    await store.grantCoins("u1", "GPA.2", 10);
    assert.equal(await store.revokeCoins("u1", "GPA.1", 10), true);
    assert.equal(await store.revokeCoins("u1", "GPA.1", 10), false);
    assert.equal((await userDoc("u1"))?.coins, 10);
    await db.doc("users/u1").set({ coins: 3 }, { merge: true });
    assert.equal(await store.revokeCoins("u1", "GPA.2", 10), true);
    assert.equal((await userDoc("u1"))?.coins, 0);
  });

  it("never credits a pack whose refund arrived first", async () => {
    assert.equal(await store.revokeCoins("u1", "GPA.1", 10), false);
    assert.equal(await store.grantCoins("u1", "GPA.1", 10), false);
    assert.equal((await userDoc("u1"))?.coins ?? 0, 0);
  });

  it("clearing premium does not create a document for a deleted account", async () => {
    await store.setPremiumUntil("gone", null);
    assert.equal(await userDoc("gone"), undefined);
  });

  it("merges coins and readings into the destination and removes the source", async () => {
    const reading = { question: "q", category: null, yearOf: null, lines: [7, 7, 7, 7, 7, 7], coins: [[3, 2, 2]] as never, primaryId: 1, relatingId: null, aiText: "t", source: "ai" as const, model: "m", tokensIn: 0, tokensOut: 0, charge: null, interrupted: null, followUps: [], followUpCount: 0, outcome: null, outcomeNote: null, createdAt: 1 };
    await store.grantCoins("anon", "GPA.1", 10);
    await store.grantCoins("u1", "GPA.2", 10);
    const id = await store.createReading("anon", reading);
    await store.addReport({ uid: "anon", readingId: id, reason: "x", note: "", createdAt: 1 });

    await store.mergeUser("anon", "u1");
    await store.mergeUser("anon", "u1");

    assert.equal((await userDoc("u1"))?.coins, 20);
    assert.equal(await userDoc("anon"), undefined);
    assert.equal(await store.getReading("anon", id), null);
    assert.deepEqual((await store.getReading("u1", id))?.coins, [[3, 2, 2]]);
    assert.equal((await db.collection("reports").where("uid", "==", "u1").get()).size, 1);
  });

  it("keeps the slip of a Siam Si reading, and none on an I Ching one", async () => {
    const base = { question: "q", category: null, yearOf: null, lines: [], coins: [], primaryId: 0, relatingId: null, aiText: "t", source: "ai" as const, model: "m", tokensIn: 0, tokensOut: 0, charge: null, interrupted: null, followUps: [], followUpCount: 0, outcome: null, outcomeNote: null, createdAt: 1 };
    const slip = await store.createReading("u1", { ...base, siamsi: { set: "guanyin100", stick: 17 } });
    assert.deepEqual((await store.getReading("u1", slip))?.siamsi, { set: "guanyin100", stick: 17 });
    const cast = await store.createReading("u1", { ...base, lines: [7, 7, 7, 7, 7, 7], primaryId: 1 });
    assert.equal((await store.getReading("u1", cast))?.siamsi, null);
  });

  it("keeps a wish and its two charges, and lists every wish whatever its age", async () => {
    const base = { question: "q", category: null, yearOf: null, lines: [7, 7, 7, 7, 7, 7] as (6 | 7 | 8 | 9)[], coins: [], primaryId: 1, relatingId: null, aiText: null, source: "scripture" as const, model: null, tokensIn: 0, tokensOut: 0, charge: null, interrupted: null, followUps: [], followUpCount: 0, outcome: null, outcomeNote: null };
    const wish = { category: "money" as const, vow: "merit" as const, vowText: null, puaTosses: 2, festivalId: null, status: "cast" as const, remindAt: null, readAt: null, fulfilledAt: null, thankedAt: null };
    const old = await store.createReading("u1", { ...base, createdAt: 1, wish });
    await store.createReading("u1", { ...base, createdAt: 5 });
    const recent = await store.createReading("u1", { ...base, createdAt: 9, wish: { ...wish, category: "love" } });
    await store.updateReading("u1", old, { charge: ["premium", "coin"], interrupted: { charge: ["premium", "coin"], resumes: 0 } });
    const got = (await store.getReading("u1", old))!;
    assert.deepEqual(got.wish, wish);
    assert.deepEqual(got.charge, ["premium", "coin"]);
    assert.equal((await store.getReading("u1", recent))!.wish!.category, "love");
    assert.deepEqual((await store.listWishReadings("u1", 10)).map((r) => r.id), [recent, old]);
  });

  it("never spends more coins than there are, under concurrent readings", async () => {
    await seed("u1", 3);
    const charges = await Promise.all(Array.from({ length: 10 }, () => spendOne("u1")));
    assert.equal(charges.filter((c) => c === "coin").length, 3);
    assert.equal(charges.filter((c) => c === "quota").length, 7);
    assert.equal((await userDoc("u1"))?.coins, 0);
  });

  it("loses neither a purchase nor a charge when they happen together", async () => {
    await seed("u1", 5);
    await Promise.all([spendOne("u1"), spendOne("u1"), store.grantCoins("u1", "GPA.1", 10), spendOne("u1")]);
    assert.equal((await userDoc("u1"))?.coins, 12);
  });

  it("gives back exactly one coin on a refund", async () => {
    await seed("u1", 1);
    await spendOne("u1");
    await store.quotaTx("u1", null, (user, device) => {
      const back = refundReading(user, device, "coin");
      return { user: back.user, device: back.device, result: null };
    });
    assert.equal((await userDoc("u1"))?.coins, 1);
  });

  it("charging a reading does not overwrite premium, and premium does not overwrite coins", async () => {
    const until = Date.now() + 86_400_000;
    await seed("u1", 4);
    await store.setPremiumUntil("u1", until);
    assert.equal((await userDoc("u1"))?.coins, 4);
    assert.equal(await spendOne("u1"), "premium");
    assert.equal((await userDoc("u1"))?.premiumUntil, until);
  });

  it("creating a user by charging does not clear a premium written at the same moment", async () => {
    const until = Date.now() + 86_400_000;
    await Promise.all([store.setPremiumUntil("u1", until), spendOne("u1")]);
    assert.equal((await userDoc("u1"))?.premiumUntil, until);
  });

  const fb = (uid: string, createdAt = 1) => ({ uid, message: "m", appVersion: "1.4.0", platform: "android", premium: false, createdAt });
  const feedbackOf = async (uid: string) => (await db.collection("feedback").where("uid", "==", uid).get()).size;

  it("holds the daily feedback limit even when sends race", async () => {
    const results = await Promise.all(Array.from({ length: 8 }, () => store.addFeedbackWithinLimit(fb("u1"), "2026-11-20", 5)));
    assert.equal(results.filter(Boolean).length, 5);
    assert.equal(await feedbackOf("u1"), 5);
    assert.equal(await store.addFeedbackWithinLimit(fb("u1"), "2026-11-21", 5), true, "a new Bangkok day starts a new allowance");
  });

  it("moves feedback on merge and removes it on delete", async () => {
    await store.addFeedbackWithinLimit(fb("anon"), "2026-11-20", 5);
    await store.addFeedbackWithinLimit(fb("anon"), "2026-11-20", 5);
    await store.addFeedbackWithinLimit(fb("u2"), "2026-11-20", 5);

    await store.mergeUser("anon", "u1");
    assert.equal(await feedbackOf("anon"), 0);
    assert.equal(await feedbackOf("u1"), 2);

    await store.deleteUser("u1");
    assert.equal(await feedbackOf("u1"), 0);
    assert.equal(await feedbackOf("u2"), 1);
  });

  it("deletes an account with more than 500 reports and feedback messages", async () => {
    const writer = db.bulkWriter();
    for (let i = 0; i < 300; i++) writer.create(db.collection("feedback").doc(), fb("u1"));
    for (let i = 0; i < 300; i++) writer.create(db.collection("reports").doc(), { uid: "u1", readingId: "r", reason: "x", note: "", createdAt: 1 });
    await writer.close();

    await store.deleteUser("u1");

    assert.equal(await feedbackOf("u1"), 0);
    assert.equal((await db.collection("reports").where("uid", "==", "u1").get()).size, 0);
  });

  it("deletes the user's readings, reports and purchase markers, and nobody else's", async () => {
    await store.grantCoins("u1", "GPA.1", 10);
    await store.grantCoins("u2", "GPA.2", 10);
    const base = { question: "q", category: null, yearOf: null, lines: [7, 7, 7, 7, 7, 7], coins: [[3, 2, 2]], primaryId: 1, relatingId: null, aiText: "t", source: "ai" as const, model: "m", tokensIn: 0, tokensOut: 0, charge: null, interrupted: null, followUps: [], followUpCount: 0, outcome: null, outcomeNote: null, createdAt: 1 };
    const mine = await store.createReading("u1", base);
    const theirs = await store.createReading("u2", base);
    await store.addReport({ uid: "u1", readingId: mine, reason: "x", note: "", createdAt: 1 });
    await store.addReport({ uid: "u2", readingId: theirs, reason: "x", note: "", createdAt: 1 });

    await store.deleteUser("u1");

    assert.equal(await userDoc("u1"), undefined);
    assert.equal(await store.getReading("u1", mine), null);
    assert.equal((await db.collection("reports").where("uid", "==", "u1").get()).size, 0);
    assert.equal((await db.collection("users/u1/coinGrants").get()).size, 0);
    assert.equal((await userDoc("u2"))?.coins, 10);
    assert.notEqual(await store.getReading("u2", theirs), null);
    assert.equal((await db.collection("reports").where("uid", "==", "u2").get()).size, 1);
  });

  describe("security rules", () => {
    const docUrl = (path: string) => `http://${host}/v1/projects/${projectId}/databases/(default)/documents/${path}`;
    const write = (path: string, fields: object) =>
      fetch(docUrl(path), { method: "PATCH", headers: { "content-type": "application/json" }, body: JSON.stringify({ fields }) });

    it("a client cannot read anyone's account", async () => {
      await seed("u1", 3);
      assert.equal((await fetch(docUrl("users/u1"))).status, 403);
    });

    it("a client cannot give itself coins or premium", async () => {
      await seed("u1", 3);
      assert.equal((await write("users/u1", { coins: { integerValue: "9999" } })).status, 403);
      assert.equal((await write("users/u1", { premiumUntil: { integerValue: "4102444800000" } })).status, 403);
      assert.equal((await userDoc("u1"))?.coins, 3);
    });

    it("a client cannot change the runtime config", async () => {
      assert.equal((await write("config/runtime", { freeDailyReadings: { integerValue: "9999" } })).status, 403);
    });
  });

  const year = (primaryId: number, castAt = 1) => ({ year: 2027, primaryId, lines: [7, 8, 9, 6, 7, 8] as (6 | 7 | 8 | 9)[], coins: [[2, 3, 3]] as (2 | 3)[][], castAt });

  it("claimYearHexagram keeps the first of two concurrent claims", async () => {
    const [a, b] = await Promise.all([store.claimYearHexagram("u1", year(1)), store.claimYearHexagram("u1", year(2))]);
    assert.equal(a.primaryId, b.primaryId);
    assert.deepEqual(a, b);
    const stored = await db.collection("users/u1/meta").where("primaryId", ">", 0).get();
    assert.equal(stored.size, 1);
    assert.equal(stored.docs[0].data().primaryId, a.primaryId);
    assert.deepEqual(await store.getYearHexagram("u1", 2027), a);
    assert.ok(((await db.doc("users/u1/meta/streak").get()).data()?.unlocked as string[]).includes("cinnabar_gold"));
  });

  it("mergeUser moves a year hexagram only when the target has none", async () => {
    await store.claimYearHexagram("anon", year(5));
    await store.mergeUser("anon", "u1");
    assert.equal((await store.getYearHexagram("u1", 2027))?.primaryId, 5);
    assert.equal(await store.getYearHexagram("anon", 2027), null);
    assert.ok(((await db.doc("users/u1/meta/streak").get()).data()?.unlocked as string[]).includes("cinnabar_gold"));

    await store.claimYearHexagram("anon2", year(9));
    await store.mergeUser("anon2", "u1");
    assert.equal((await store.getYearHexagram("u1", 2027))?.primaryId, 5);
  });

  it("deleteUser removes year hexagrams", async () => {
    await store.claimYearHexagram("u1", year(3));
    await store.deleteUser("u1");
    assert.equal(await store.getYearHexagram("u1", 2027), null);
  });
});
