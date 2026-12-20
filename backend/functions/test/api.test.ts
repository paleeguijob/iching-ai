import { strict as assert } from "node:assert";
import { resolve } from "node:path";
import { beforeEach, describe, it } from "node:test";
import {
  createApi,
  createRevenueCatWebhook,
  Deps,
  Entitlements,
  HttpReq,
  HttpRes,
  parseEntitlements,
  QuotaTxResult,
  revenueCatClient,
  Store,
  StoredReading,
  YearHexagram,
} from "../src/core/api";
import { GeminiError, Usage } from "../src/core/gemini";
import { loadScripture, Scripture } from "../src/core/hexagrams";
import { loadSiamSiSets, SiamSiSet } from "../src/core/siamsi";
import { EMPTY_STREAK, mergeStreaks, StreakDoc } from "../src/core/streak";
import { DEFAULT_CAMPAIGN } from "../src/core/campaign";
import { bangkokDay, DEFAULT_CONFIG, DeviceDoc, normalizeDevice, normalizeUser, RuntimeConfig, UserDoc } from "../src/core/quota";

const scripture = loadScripture(resolve(__dirname, "../data/hexagrams.json"));
const siamsi = loadSiamSiSets(resolve(__dirname, "../data/siamsi"));

/** Controller ruling R2: synthetic complete English (the Thai file with "EN:" prefixes), not the real files. */
const enScripture = new Scripture(
  Array.from({ length: 64 }, (_, i) => scripture.get(i + 1)),
  {
    version: 1,
    hexagrams: Array.from({ length: 64 }, (_, i) => {
      const h = scripture.get(i + 1);
      return {
        id: h.id,
        nameEn: `EN:name${h.id}`,
        meaningEn: "EN:meaning",
        keywordsEn: ["EN:k"],
        judgmentEn: `EN:judgment${h.id}`,
        imageEn: `EN:image${h.id}`,
        descriptionEn: `EN:description${h.id}`,
        linesEn: h.lines.map((_l, n) => `EN:line${n + 1}of${h.id}`),
        allLinesEn: h.allLines ? `EN:all${h.id}` : null,
        dailyMessageEn: `EN:daily${h.id}`,
        yearMessageEn: { overview: `EN:overview${h.id}`, work: "EN:work", love: "EN:love", money: "EN:money", blessing: "EN:blessing" },
      };
    }),
  },
);
const enSiamsi = new Map<string, SiamSiSet>(
  [...siamsi].map(([id, set]) => [
    id,
    {
      ...set,
      en: {
        id,
        version: 1,
        name: "EN:set",
        source: { note: "EN:note" },
        sticks: set.sticks.map((st) => ({ number: st.number, poem_en: [`EN:poem${st.number}`], story: "EN:story", summary: "EN:summary", topics: { work: "EN:work" }, keywords: ["EN"] })),
      },
    },
  ]),
);

class MemoryStore implements Store {
  users = new Map<string, UserDoc>();
  devices = new Map<string, DeviceDoc>();
  readings = new Map<string, StoredReading>();
  reports: unknown[] = [];
  grants = new Set<string>();
  revoked = new Set<string>();
  private seq = 0;
  constructor(private readonly now: () => number) {}

  async quotaTx<T>(uid: string, deviceHash: string | null, fn: (u: UserDoc, d: DeviceDoc | null) => QuotaTxResult<T>) {
    const day = bangkokDay(this.now());
    const out = fn(normalizeUser(this.users.get(uid), day), deviceHash ? normalizeDevice(this.devices.get(deviceHash), day) : null);
    if (out.user) this.users.set(uid, out.user);
    if (out.device && deviceHash) this.devices.set(deviceHash, out.device);
    return out.result;
  }
  async createReading(uid: string, r: Omit<StoredReading, "id">) {
    const id = `r${++this.seq}`;
    this.readings.set(`${uid}/${id}`, { id, ...r });
    return id;
  }
  async getReading(uid: string, id: string) {
    return this.readings.get(`${uid}/${id}`) ?? null;
  }
  async updateReading(uid: string, id: string, patch: Partial<StoredReading>) {
    const r = this.readings.get(`${uid}/${id}`)!;
    this.readings.set(`${uid}/${id}`, { ...r, ...patch });
  }
  async releaseInterrupted(uid: string, id: string, stream: string) {
    const r = this.readings.get(`${uid}/${id}`)!;
    if (r.aiText || r.interrupted?.stream !== stream) return false;
    this.readings.set(`${uid}/${id}`, { ...r, interrupted: null });
    return true;
  }
  async reserveFollowUp(uid: string, id: string, limit: number) {
    const r = this.readings.get(`${uid}/${id}`)!;
    if (r.followUpCount >= limit) return false;
    r.followUpCount++;
    return true;
  }
  async releaseFollowUp(uid: string, id: string) {
    this.readings.get(`${uid}/${id}`)!.followUpCount--;
  }
  async appendFollowUp(uid: string, id: string, turn: { q: string; a: string; at: number }) {
    this.readings.get(`${uid}/${id}`)!.followUps.push(turn);
  }
  async deleteReading(uid: string, id: string) {
    this.readings.delete(`${uid}/${id}`);
  }
  async listReadings(uid: string, _limit: number, since?: number) {
    return [...this.readings.entries()]
      .filter(([k, v]) => k.startsWith(`${uid}/`) && (since == null || v.createdAt >= since))
      .map(([, v]) => v);
  }
  async listWishReadings(uid: string, _limit: number) {
    return [...this.readings.entries()].filter(([k, v]) => k.startsWith(`${uid}/`) && v.wish).map(([, v]) => v);
  }
  streaks = new Map<string, StreakDoc>();
  async updateStreak(uid: string, fn: (stored: StreakDoc) => StreakDoc) {
    const next = fn(this.streaks.get(uid) ?? EMPTY_STREAK);
    this.streaks.set(uid, next);
    return next;
  }
  async addReport(r: unknown) {
    this.reports.push(r);
  }
  feedback: { uid: string; message: string; appVersion: string; platform: string; premium: boolean; createdAt: number }[] = [];
  private feedbackDays = new Map<string, { day: string; count: number }>();
  async addFeedbackWithinLimit(f: MemoryStore["feedback"][number], day: string, limit: number) {
    const stored = this.feedbackDays.get(f.uid);
    const sent = stored?.day === day ? stored.count : 0;
    if (sent >= limit) return false;
    this.feedbackDays.set(f.uid, { day, count: sent + 1 });
    this.feedback.push(f);
    return true;
  }
  async setPremiumUntil(uid: string, premiumUntil: number | null) {
    if (premiumUntil === null && !this.users.has(uid)) return;
    const u = normalizeUser(this.users.get(uid), bangkokDay(this.now()));
    this.users.set(uid, { ...u, premiumUntil });
  }
  async grantCoins(uid: string, tx: string, coins: number) {
    if (this.grants.has(tx)) return false;
    this.grants.add(tx);
    const u = normalizeUser(this.users.get(uid), bangkokDay(this.now()));
    this.users.set(uid, { ...u, coins: u.coins + coins });
    return true;
  }
  async revokeCoins(uid: string, tx: string, coins: number) {
    if (this.revoked.has(tx)) return false;
    this.revoked.add(tx);
    const granted = this.grants.has(tx);
    this.grants.add(tx);
    const u = this.users.get(uid);
    if (!granted || !u) return false;
    this.users.set(uid, { ...u, coins: Math.max(0, u.coins - coins) });
    return true;
  }
  async mergeUser(from: string, to: string) {
    const coins = this.users.get(from)?.coins ?? 0;
    const target = normalizeUser(this.users.get(to), bangkokDay(this.now()));
    this.users.set(to, { ...target, coins: target.coins + coins });
    for (const [k, v] of [...this.readings.entries()]) if (k.startsWith(`${from}/`)) this.readings.set(`${to}/${v.id}`, v);
    const left = this.streaks.get(from) ?? EMPTY_STREAK;
    await this.updateStreak(to, (stored) => mergeStreaks(stored, left));
    await this.deleteUser(from);
  }
  years = new Map<string, YearHexagram>();
  async getYearHexagram(uid: string, year: number) {
    return this.years.get(`${uid}/${year}`) ?? null;
  }
  async claimYearHexagram(uid: string, candidate: YearHexagram) {
    const key = `${uid}/${candidate.year}`;
    const kept = this.years.get(key) ?? candidate;
    this.years.set(key, kept);
    await this.updateStreak(uid, (s) => ({ ...s, unlocked: [...new Set([...s.unlocked, "cinnabar_gold"])] }));
    return kept;
  }
  async deleteUser(uid: string) {
    this.users.delete(uid);
    this.streaks.delete(uid);
    for (const k of [...this.readings.keys()]) if (k.startsWith(`${uid}/`)) this.readings.delete(k);
  }
}

class FakeRes implements HttpRes {
  code = 0;
  payload: unknown = null;
  chunks: string[] = [];
  headers: Record<string, string> = {};
  headersSent = false;
  writableEnded = false;
  status(code: number) {
    this.code = code;
    return this;
  }
  json(body: unknown) {
    this.payload = body;
    this.headersSent = true;
    this.writableEnded = true;
  }
  setHeader(k: string, v: string) {
    this.headers[k] = v;
  }
  flushHeaders() {
    this.headersSent = true;
  }
  write(c: string) {
    this.headersSent = true;
    this.chunks.push(c);
    return true;
  }
  end() {
    this.writableEnded = true;
  }
  private closers: (() => void)[] = [];
  on(_event: "close", cb: () => void) {
    this.closers.push(cb);
  }
  /** The client's connection drops. */
  disconnect() {
    this.closers.forEach((cb) => cb());
  }
  get events(): { event: string; data: Record<string, unknown> }[] {
    return this.chunks.join("").split("\n\n").filter(Boolean).map((block) => {
      const [e, d] = block.split("\n");
      return { event: e.replace("event: ", ""), data: JSON.parse(d.replace("data: ", "")) };
    });
  }
}

const req = (method: string, path: string, body: unknown = {}, headers: Record<string, string> = {}): HttpReq => {
  const h: Record<string, string> = { authorization: "Bearer token-u1", "x-firebase-appcheck": "ok", "x-device-id": "device-abcdef-1", ...headers };
  return { method, path, body, query: {}, get: (name) => h[name.toLowerCase()] };
};

describe("api", () => {
  let now: number;
  let store: MemoryStore;
  let modelCalls: string[];
  let modelPrompts: string[];
  let modelMode: "ok" | "fail" | "drop" | "hold" | "holdFail";
  /** Lets a "hold" model call finish. */
  let releaseHold: () => void;
  let modelChunks: string[] | null;
  /** The response whose connection drops mid-stream when modelMode is "drop". */
  let droppingRes: FakeRes | null;
  let cfg: RuntimeConfig;
  let entitlements: Entitlements;
  let deps: Deps;
  let handle: (r: HttpReq, s: HttpRes) => Promise<void>;

  beforeEach(() => {
    now = Date.UTC(2026, 9, 31, 3, 0, 0);
    store = new MemoryStore(() => now);
    modelCalls = [];
    modelPrompts = [];
    modelMode = "ok";
    modelChunks = null;
    droppingRes = null;
    cfg = { ...DEFAULT_CONFIG, freeDailyReadings: 1, freeReadingsPerDevice: 1, welcomeReadings: 0, premiumDailyReadings: 10, adRewardsPerDay: 2 };
    entitlements = { premiumUntil: null, coinPurchases: [] };
    deps = {
      verifyIdToken: async (t) => {
        if (!t.startsWith("token-")) throw new Error("bad");
        return { uid: t.slice(6) };
      },
      verifyAppCheck: async (t) => {
        if (t !== "ok") throw new Error("bad");
      },
      store,
      scripture,
      siamsi,
      config: async () => cfg,
      streamModel: async function* (_p, model, signal): AsyncGenerator<string, Usage> {
        modelCalls.push(model);
        modelPrompts.push(_p.userMessage);
        if (modelMode === "fail") throw new GeminiError("rate_limited", "busy");
        if (modelMode === "holdFail") {
          await new Promise<void>((done) => (releaseHold = done));
          throw new GeminiError("rate_limited", "busy");
        }
        if (modelChunks) {
          yield* modelChunks;
          return { tokensIn: 1500, tokensOut: 650 };
        }
        yield "ภูเขา";
        if (modelMode === "hold") await new Promise<void>((done) => (releaseHold = done));
        if (modelMode === "drop") {
          droppingRes!.disconnect();
          await new Promise((_, reject) => signal.addEventListener("abort", () => reject(new GeminiError("network", "aborted"))));
        }
        yield "ตั้งมั่น";
        return { tokensIn: 1500, tokensOut: 600 };
      },
      fetchEntitlements: async () => entitlements,
      deletePurchaser: async () => {},
      deleteAuthUser: async () => {},
      isAnonymousUser: async () => true,
      now: () => now,
      log: { info() {}, warn() {}, error() {} },
    };
    handle = createApi(deps);
  });

  describe("year hexagram", () => {
    beforeEach(() => {
      cfg = { ...cfg, campaign: { ...DEFAULT_CAMPAIGN, enabled: true }, minSecondsBetweenReadings: 8 };
      now = DEFAULT_CAMPAIGN.startsAt + 3_600_000;
    });

    it("casts the year hexagram once and returns the same one after", async () => {
      const first = new FakeRes();
      await handle(req("POST", "/year-hexagram"), first);
      assert.equal(first.code, 200);
      now += 60_000;
      const second = new FakeRes();
      await handle(req("POST", "/year-hexagram"), second);
      const a = first.payload as YearHexagram;
      const b = second.payload as YearHexagram;
      assert.equal(a.year, 2027);
      assert.equal(a.lines.length, 6);
      assert.equal(b.primaryId, a.primaryId);
      assert.deepEqual(b.lines, a.lines);
      assert.deepEqual(modelCalls, []);
      const st = new FakeRes();
      await handle(req("GET", "/status"), st);
      assert.equal((st.payload as { readingsLeft: number }).readingsLeft, 1);
      assert.ok(store.streaks.get("u1")!.unlocked.includes("cinnabar_gold"));
    });

    it("does not rate limit a reading made right after a year cast", async () => {
      await handle(req("POST", "/year-hexagram"), new FakeRes());
      const res = new FakeRes();
      await handle(req("POST", "/divine", { question: "ปีนี้เป็นอย่างไร" }), res);
      assert.deepEqual(res.events.map((e) => e.event), ["cast", "delta", "delta", "done"]);
    });

    describe("year mode", () => {
      const castYear = async () => {
        const res = new FakeRes();
        await handle(req("POST", "/year-hexagram"), res);
        return res.payload as YearHexagram;
      };

      it("interprets the year hexagram and charges like any reading", async () => {
        const year = await castYear();
        now += 60_000;
        const res = new FakeRes();
        await handle(req("POST", "/divine", { mode: "year", question: "ปีนี้งานเป็นอย่างไร" }), res);
        const ev = res.events;
        assert.equal(ev[0].event, "cast");
        assert.deepEqual(ev[0].data.lines, year.lines);
        assert.equal(ev.at(-1)!.event, "done");
        assert.equal((ev.at(-1)!.data.status as { readingsLeft: number }).readingsLeft, 0);
        const saved = await store.getReading("u1", ev[0].data.readingId as string);
        assert.equal(saved?.category, "newyear");
        assert.equal(saved?.yearOf, 2027);
        assert.equal(saved?.primaryId, year.primaryId);
      });

      it("is refused without a year hexagram and charges nothing", async () => {
        const res = new FakeRes();
        await handle(req("POST", "/divine", { mode: "year", question: "ปีนี้งานเป็นอย่างไร" }), res);
        assert.deepEqual([res.code, res.payload], [409, { error: "no_year_hexagram" }]);
        assert.deepEqual(modelCalls, []);
        const st = new FakeRes();
        await handle(req("GET", "/status"), st);
        assert.equal((st.payload as { readingsLeft: number }).readingsLeft, 1);
      });

      it("still works after the campaign ends", async () => {
        const year = await castYear();
        now = DEFAULT_CAMPAIGN.endsAt + 1000;
        const res = new FakeRes();
        await handle(req("POST", "/divine", { mode: "year", question: "ปีนี้งานเป็นอย่างไร" }), res);
        assert.deepEqual(res.events[0].data.lines, year.lines);
        assert.equal(res.events.at(-1)!.event, "done");
      });

      it("gets the safety reply for a crisis question", async () => {
        await castYear();
        now += 60_000;
        const res = new FakeRes();
        await handle(req("POST", "/divine", { mode: "year", question: "ไม่อยากมีชีวิตอยู่แล้ว" }), res);
        assert.deepEqual(res.events.map((e) => e.event), ["safety"]);
        assert.equal(modelCalls.length, 0);
      });

      it("keeps the year context when a failed reading is retried by id", async () => {
        await castYear();
        now += 60_000;
        modelMode = "fail";
        const failed = new FakeRes();
        await handle(req("POST", "/divine", { mode: "year", question: "ปีนี้งานเป็นอย่างไร" }), failed);
        modelMode = "ok";
        const retry = new FakeRes();
        await handle(req("POST", "/divine", { readingId: failed.events[0].data.readingId }), retry);
        assert.equal(retry.events.at(-1)!.event, "done");
        assert.equal(modelPrompts.length, 2);
        for (const p of modelPrompts) assert.ok(p.includes("[บริบทปี] " + DEFAULT_CAMPAIGN.yearContext));
      });
    });

    it("refuses a new cast outside the campaign but still returns an existing one", async () => {
      const mine = new FakeRes();
      await handle(req("POST", "/year-hexagram"), mine);
      now = DEFAULT_CAMPAIGN.endsAt + 1000;
      const again = new FakeRes();
      await handle(req("POST", "/year-hexagram"), again);
      assert.equal(again.code, 200);
      assert.deepEqual(again.payload, mine.payload);
      const get = new FakeRes();
      await handle(req("GET", "/year-hexagram"), get);
      assert.deepEqual(get.payload, mine.payload);
      const fresh = new FakeRes();
      await handle(req("POST", "/year-hexagram", {}, { authorization: "Bearer token-u2" }), fresh);
      assert.deepEqual([fresh.code, fresh.payload], [409, { error: "campaign_inactive" }]);
    });

    it("refuses a new cast when there is no valid campaign", async () => {
      cfg = { ...cfg, campaign: null };
      const res = new FakeRes();
      await handle(req("POST", "/year-hexagram"), res);
      assert.deepEqual([res.code, res.payload], [409, { error: "campaign_inactive" }]);
    });

    it("GET returns 404 before a cast", async () => {
      const res = new FakeRes();
      await handle(req("GET", "/year-hexagram"), res);
      assert.deepEqual([res.code, res.payload], [404, { error: "year_hexagram_not_found" }]);
    });

    it("rate limits a new cast right after another reading", async () => {
      store.users.set("u1", { ...normalizeUser(undefined, bangkokDay(now)), lastReadingAt: now - 3000 });
      const res = new FakeRes();
      await handle(req("POST", "/year-hexagram"), res);
      assert.deepEqual([res.code, res.payload], [429, { error: "rate_limited", retryAfterSeconds: 5 }]);
      assert.equal(await store.getYearHexagram("u1", 2027), null);
    });
  });

  describe("feedback", () => {
    it("stores feedback with the app version and premium flag", async () => {
      const res = new FakeRes();
      await handle(req("POST", "/feedback", { message: "  ชอบมาก  ", appVersion: "1.4.0", platform: "android" }), res);
      assert.equal(res.code, 200);
      assert.equal(store.feedback.length, 1);
      const { createdAt, ...rest } = store.feedback[0];
      assert.deepEqual(rest, { uid: "u1", message: "ชอบมาก", appVersion: "1.4.0", platform: "android", premium: false });
      assert.equal(createdAt, now);
    });

    it("rejects empty or whitespace-only feedback", async () => {
      const res = new FakeRes();
      await handle(req("POST", "/feedback", { message: "   " }), res);
      assert.equal(res.code, 400);
      assert.equal(store.feedback.length, 0);
    });

    it("cuts feedback at 1000 characters", async () => {
      await handle(req("POST", "/feedback", { message: "ก".repeat(1500) }), new FakeRes());
      assert.equal(store.feedback[0].message.length, 1000);
    });

    it("refuses the sixth feedback of the day", async () => {
      for (let i = 0; i < 5; i++) {
        const ok = new FakeRes();
        await handle(req("POST", "/feedback", { message: `m${i}` }), ok);
        assert.equal(ok.code, 200);
      }
      const sixth = new FakeRes();
      await handle(req("POST", "/feedback", { message: "m5" }), sixth);
      assert.deepEqual([sixth.code, sixth.payload], [429, { error: "feedback_limit" }]);
      assert.equal(store.feedback.length, 5);
      now += 24 * 3_600_000;
      const nextDay = new FakeRes();
      await handle(req("POST", "/feedback", { message: "m6" }), nextDay);
      assert.equal(nextDay.code, 200);
    });
  });

  it("rejects missing auth and App Check", async () => {
    const r1 = new FakeRes();
    await handle(req("GET", "/status", {}, { authorization: "" }), r1);
    assert.equal(r1.code, 401);
    const r2 = new FakeRes();
    await handle(req("GET", "/status", {}, { "x-firebase-appcheck": "nope" }), r2);
    assert.deepEqual([r2.code, r2.payload], [401, { error: "app_check_invalid" }]);
  });

  it("casts on the server, streams the reading and charges the free quota", async () => {
    const res = new FakeRes();
    await handle(req("POST", "/divine", { question: "งานใหม่ดีไหม", category: "work" }), res);
    const ev = res.events;
    assert.equal(ev[0].event, "cast");
    assert.equal((ev[0].data.lines as number[]).length, 6);
    assert.equal((ev[0].data.coins as number[][]).length, 6);
    assert.deepEqual(ev.filter((e) => e.event === "delta").map((e) => e.data.text), ["ภูเขา", "ตั้งมั่น"]);
    const done = ev.at(-1)!;
    assert.equal(done.event, "done");
    assert.equal((done.data.status as { readingsLeft: number }).readingsLeft, 0);
    assert.deepEqual(modelCalls, [DEFAULT_CONFIG.freeModel]);
    const saved = await store.getReading("u1", ev[0].data.readingId as string);
    assert.equal(saved?.aiText, "ภูเขาตั้งมั่น");
    assert.equal(saved?.category, "work");
  });

  it("keeps the share summary out of the stream and hands it over at the end", async () => {
    modelChunks = ["ภูเขา", "ตั้งมั่น\n[สร", "ุป] ใจนิ่งย่อมเห็นทาง"];
    const res = new FakeRes();
    await handle(req("POST", "/divine", { question: "งานใหม่ดีไหม" }), res);
    const ev = res.events;
    const streamed = ev.filter((e) => e.event === "delta").map((e) => e.data.text).join("");
    assert.equal(streamed.trim(), "ภูเขาตั้งมั่น");
    assert.equal(ev.at(-1)!.data.shareSummary, "ใจนิ่งย่อมเห็นทาง");
    const saved = await store.getReading("u1", ev[0].data.readingId as string);
    assert.equal(saved?.aiText, "ภูเขาตั้งมั่น");
    assert.equal(saved?.shareSummary, "ใจนิ่งย่อมเห็นทาง");

    const replay = new FakeRes();
    await handle(req("POST", "/divine", { readingId: ev[0].data.readingId }), replay);
    assert.equal(replay.events.at(-1)!.data.shareSummary, "ใจนิ่งย่อมเห็นทาง");
  });

  it("finishes a reading normally when the model writes no summary", async () => {
    const res = new FakeRes();
    await handle(req("POST", "/divine", { question: "งานใหม่ดีไหม" }), res);
    const ev = res.events;
    assert.equal(ev.at(-1)!.data.shareSummary, null);
    assert.equal((await store.getReading("u1", ev[0].data.readingId as string))?.aiText, "ภูเขาตั้งมั่น");
  });

  it("when quota is used up it still casts but returns limited instead of calling the model", async () => {
    await handle(req("POST", "/divine", { question: "a" }), new FakeRes());
    now += 60_000;
    const res = new FakeRes();
    await handle(req("POST", "/divine", { question: "b" }), res);
    assert.deepEqual(res.events.map((e) => e.event), ["cast", "limited"]);
    assert.equal(res.events[1].data.reason, "quota");
    assert.equal(modelCalls.length, 1);

    // Watching an ad unlocks the same reading via readingId, without a new cast.
    const ad = new FakeRes();
    await handle(req("POST", "/ad-reward"), ad);
    assert.equal((ad.payload as { granted: boolean }).granted, true);
    now += 60_000;
    const again = new FakeRes();
    await handle(req("POST", "/divine", { readingId: res.events[0].data.readingId }), again);
    assert.deepEqual(again.events.map((e) => e.event), ["cast", "delta", "delta", "done"]);
    assert.deepEqual(again.events[0].data.lines, res.events[0].data.lines);
  });

  it("refunds quota when the model fails", async () => {
    modelMode = "fail";
    const res = new FakeRes();
    await handle(req("POST", "/divine", { question: "a" }), res);
    assert.deepEqual(res.events.map((e) => e.event), ["cast", "error"]);
    const st = new FakeRes();
    await handle(req("GET", "/status"), st);
    assert.equal((st.payload as { readingsLeft: number }).readingsLeft, 1);
  });

  it("logs why a request was rejected, without its credentials", async () => {
    const warnings: { message: string; data: Record<string, unknown> }[] = [];
    deps.log.warn = (message, data) => void warnings.push({ message, data: (data ?? {}) as Record<string, unknown> });
    await handle(req("GET", "/status", {}, { "x-firebase-appcheck": "nope" }), new FakeRes());
    assert.deepEqual(warnings, [{ message: "request_rejected", data: { code: "app_check_invalid", path: "/status" } }]);
  });

  it("logs the model error where the logger cannot overwrite it", async () => {
    const warnings: Record<string, unknown>[] = [];
    deps.log.warn = (_message, data) => void warnings.push((data ?? {}) as Record<string, unknown>);
    modelMode = "fail";
    await handle(req("POST", "/divine", { question: "a" }), new FakeRes());
    assert.equal(warnings[0].detail, "busy");
    assert.equal("message" in warnings[0], false);
  });

  it("answers crisis questions with hotlines, no cast and no charge", async () => {
    const res = new FakeRes();
    await handle(req("POST", "/divine", { question: "ไม่อยากมีชีวิตอยู่แล้ว" }), res);
    assert.deepEqual(res.events.map((e) => e.event), ["safety"]);
    assert.ok((res.events[0].data.message as string).includes("1323"));
    assert.equal(modelCalls.length, 0);
  });

  it("replays an interpreted reading without charging again", async () => {
    const first = new FakeRes();
    await handle(req("POST", "/divine", { question: "a" }), first);
    const replay = new FakeRes();
    await handle(req("POST", "/divine", { readingId: first.events[0].data.readingId }), replay);
    assert.equal(replay.events[1].data.text, "ภูเขาตั้งมั่น");
    assert.equal(modelCalls.length, 1);
  });

  describe("connection dropped after some words", () => {
    const dropOnce = async (body: Record<string, unknown>) => {
      modelMode = "drop";
      droppingRes = new FakeRes();
      await handle(req("POST", "/divine", body), droppingRes);
      modelMode = "ok";
      now += 60_000;
      return droppingRes;
    };
    const freeUsed = () => store.users.get("u1")!.usage.free;
    /** Every other way of paying is ruled out, so a second charge would come back "limited". */
    const retry = async (id: unknown) => {
      const res = new FakeRes();
      await handle(req("POST", "/divine", { readingId: id }), res);
      return res;
    };

    it("does not keep half a reading as the finished one", async () => {
      const first = await dropOnce({ question: "a" });
      const saved = await store.getReading("u1", first.events[0].data.readingId as string);
      assert.equal(saved?.aiText, null);
    });

    it("regenerates the full reading on retry without charging again", async () => {
      const first = await dropOnce({ question: "a" });
      const again = await retry(first.events[0].data.readingId);
      assert.deepEqual(again.events.map((e) => e.event), ["cast", "delta", "delta", "done"]);
      assert.equal(freeUsed(), 1);
      const saved = await store.getReading("u1", first.events[0].data.readingId as string);
      assert.equal(saved?.aiText, "ภูเขาตั้งมั่น");
    });

    it("respects the rate limit on the free retry", async () => {
      const first = await dropOnce({ question: "a" });
      const id = first.events[0].data.readingId;
      now -= 58_000; // two seconds after the charge, inside minSecondsBetweenReadings
      const tooSoon = await retry(id);
      assert.equal(tooSoon.events.at(-1)!.data.reason, "rate_limited");
      assert.equal(modelCalls.length, 1);
      now += 60_000;
      assert.equal((await retry(id)).events.at(-1)!.event, "done");
      assert.equal(freeUsed(), 1);
    });

    it("charges again once the free retries for a reading run out", async () => {
      const first = await dropOnce({ question: "a" });
      const id = first.events[0].data.readingId;
      await dropOnce({ readingId: id });
      await dropOnce({ readingId: id });
      assert.equal(freeUsed(), 1);
      const limited = await retry(id);
      assert.deepEqual(limited.events.map((e) => e.event), ["cast", "limited"]);
      assert.equal(limited.events[1].data.reason, "quota");
    });

    it("does not charge again when the retry arrives while the first stream still runs", async () => {
      modelMode = "hold";
      const first = new FakeRes();
      const running = handle(req("POST", "/divine", { question: "a" }), first);
      while (!first.events.some((e) => e.event === "delta")) await new Promise((r) => setImmediate(r));
      modelMode = "ok";
      now += 60_000;
      const again = await retry(first.events[0].data.readingId);
      releaseHold();
      await running;
      assert.equal(again.events.at(-1)!.event, "done");
      assert.equal(freeUsed(), 1);
    });

    it("refunds a free retry that fails, so the next attempt pays once", async () => {
      const first = await dropOnce({ question: "a" });
      const id = first.events[0].data.readingId;
      modelMode = "fail";
      await retry(id);
      assert.equal(freeUsed(), 0);
      modelMode = "ok";
      now += 60_000;
      const again = await retry(id);
      assert.equal(again.events.at(-1)!.event, "done");
      assert.equal(freeUsed(), 1);
    });
  });

  it("deletes one reading, and only the caller's", async () => {
    const mine = new FakeRes();
    await handle(req("POST", "/divine", { question: "a" }), mine);
    const id = mine.events[0].data.readingId as string;
    const other = new FakeRes();
    await handle(req("DELETE", `/readings/${id}`, {}, { authorization: "Bearer token-u2" }), other);
    assert.equal(other.code, 200);
    assert.notEqual(await store.getReading("u1", id), null);
    const res = new FakeRes();
    await handle(req("DELETE", `/readings/${id}`), res);
    assert.equal(res.code, 200);
    assert.equal(await store.getReading("u1", id), null);
  });

  it("revenuecat webhook finds the Firebase uid among the aliases", async () => {
    entitlements = { premiumUntil: now + 86_400_000, coinPurchases: [] };
    const hook = createRevenueCatWebhook(deps, () => "s3cret");
    const anonymous = "$RCAnonymousID:abc";
    await hook(
      req("POST", "/", { event: { type: "RENEWAL", app_user_id: anonymous, original_app_user_id: anonymous, aliases: [anonymous, "u1"] } }, { authorization: "Bearer s3cret" }),
      new FakeRes(),
    );
    assert.equal(store.users.get("u1")?.premiumUntil, now + 86_400_000);
    assert.equal(store.users.has(anonymous), false);
  });

  it("follow-ups are premium-only and capped per reading", async () => {
    const first = new FakeRes();
    await handle(req("POST", "/divine", { question: "a" }), first);
    const id = first.events[0].data.readingId;
    const denied = new FakeRes();
    await handle(req("POST", "/follow-up", { readingId: id, message: "แล้วควรทำอย่างไร" }), denied);
    assert.deepEqual([denied.code, denied.payload], [403, { error: "premium_required" }]);

    entitlements = { premiumUntil: now + 30 * 86_400_000, coinPurchases: [] };
    await handle(req("POST", "/purchases/sync"), new FakeRes());
    for (let i = 0; i < 3; i++) {
      const r = new FakeRes();
      await handle(req("POST", "/follow-up", { readingId: id, message: `ข้อ ${i}` }), r);
      assert.equal(r.events.at(-1)!.event, "done");
    }
    const over = new FakeRes();
    await handle(req("POST", "/follow-up", { readingId: id, message: "อีก" }), over);
    assert.equal(over.events[0].data.reason, "follow_up_limit");
    assert.equal((await store.getReading("u1", id as string))!.followUps.length, 3);
  });

  it("journal sync gives free accounts their recent days and Premium everything; outcome notes are saved", async () => {
    const first = new FakeRes();
    await handle(req("POST", "/divine", { question: "a" }), first);
    const id = first.events[0].data.readingId;
    const out = new FakeRes();
    await handle(req("POST", `/readings/${id}/outcome`, { outcome: "yes", note: "ได้งานจริง" }), out);
    assert.equal(out.code, 200);
    store.readings.get(`u1/${id}`)!.createdAt = now - 30 * 86_400_000;
    const second = new FakeRes();
    await handle(req("POST", "/divine", { question: "b" }), second);
    const recentId = second.events[0].data.readingId;
    const free = new FakeRes();
    await handle(req("GET", "/readings"), free);
    assert.equal(free.code, 200);
    assert.deepEqual((free.payload as { readings: { id: string }[] }).readings.map((r) => r.id), [recentId]);
    entitlements = { premiumUntil: now + 86_400_000, coinPurchases: [] };
    await handle(req("POST", "/purchases/sync"), new FakeRes());
    const list = new FakeRes();
    await handle(req("GET", "/readings"), list);
    const readings = (list.payload as { readings: { outcome: string; outcomeNote: string }[] }).readings;
    assert.equal(readings[0].outcome, "yes");
    assert.equal(readings[0].outcomeNote, "ได้งานจริง");
  });

  it("journal sync turns card markers into plain lines unless the app reads cards", async () => {
    const first = new FakeRes();
    await handle(req("POST", "/divine", { question: "a", format: "cards" }), first);
    const id = first.events[0].data.readingId;
    store.readings.get(`u1/${id}`)!.aiText = "ข้อความ\n[ดวงเด่น] ก";
    const old = new FakeRes();
    await handle(req("GET", "/readings"), old);
    assert.equal((old.payload as { readings: { aiText: string }[] }).readings[0].aiText, "ข้อความ\nดวงเด่น: ก");
    const cards = new FakeRes();
    await handle({ ...req("GET", "/readings"), query: { format: "cards" } }, cards);
    assert.equal((cards.payload as { readings: { aiText: string }[] }).readings[0].aiText, "ข้อความ\n[ดวงเด่น] ก");
  });

  it("keeps the streak per account so a reinstall gets it back", async () => {
    const today = Math.floor((now + 7 * 3_600_000) / 86_400_000);
    const sent = new FakeRes();
    await handle(req("POST", "/streak", { current: 8, best: 8, lastEpochDay: today, unlocked: ["ink_paper", "bamboo", "bogus"] }), sent);
    assert.equal(sent.code, 200);
    const fresh = new FakeRes();
    await handle(req("POST", "/streak", { current: 0, best: 0, lastEpochDay: null, unlocked: [] }), fresh);
    assert.deepEqual((fresh.payload as { streak: unknown }).streak, { current: 8, best: 8, lastEpochDay: today, unlocked: ["ink_paper", "bamboo"] });
  });

  it("refuses a streak from a clock set in the future", async () => {
    const today = Math.floor((now + 7 * 3_600_000) / 86_400_000);
    const res = new FakeRes();
    await handle(req("POST", "/streak", { current: 300, best: 300, lastEpochDay: today + 30, unlocked: [] }), res);
    assert.equal(res.code, 400);
  });

  describe("lapsed premium", () => {
    const premium = async () => {
      const res = new FakeRes();
      await handle(req("GET", "/status"), res);
      assert.equal(res.code, 200);
      return (res.payload as { premium: boolean }).premium;
    };
    let fetches: number;

    beforeEach(async () => {
      entitlements = { premiumUntil: now + 1000, coinPurchases: [] };
      await handle(req("POST", "/purchases/sync"), new FakeRes());
      fetches = 0;
      deps.fetchEntitlements = async () => {
        fetches++;
        return entitlements;
      };
      now += 2000;
    });

    it("keeps premium when the store renewed without telling us", async () => {
      entitlements = { premiumUntil: now + 86_400_000, coinPurchases: [] };
      assert.equal(await premium(), true);
      assert.equal(await premium(), true);
      assert.equal(fetches, 1);
    });

    it("ends premium once, then stops asking the store", async () => {
      entitlements = { premiumUntil: null, coinPurchases: [] };
      assert.equal(await premium(), false);
      assert.equal(await premium(), false);
      assert.equal(fetches, 1);
    });

    it("still answers when the store cannot be reached", async () => {
      deps.fetchEntitlements = async () => {
        throw new Error("RevenueCat HTTP 429");
      };
      assert.equal(await premium(), false);
    });

    it("does not ask the store for someone who never subscribed", async () => {
      store.users.delete("u1");
      await premium();
      assert.equal(fetches, 0);
    });
  });

  it("coin purchases are granted once even if synced twice", async () => {
    entitlements = { premiumUntil: null, coinPurchases: [{ transactionId: "GPA.1", productId: "iching_coins_10" }] };
    await handle(req("POST", "/purchases/sync"), new FakeRes());
    const res = new FakeRes();
    await handle(req("POST", "/purchases/sync"), res);
    assert.equal((res.payload as { coins: number }).coins, 10);
  });

  it("deletes the account", async () => {
    await handle(req("POST", "/divine", { question: "a" }), new FakeRes());
    const res = new FakeRes();
    await handle(req("DELETE", "/account"), res);
    assert.equal(res.code, 200);
    assert.equal(store.readings.size, 0);
  });

  it("revenuecat webhook checks its secret and re-syncs the user", async () => {
    entitlements = { premiumUntil: now + 86_400_000, coinPurchases: [] };
    const hook = createRevenueCatWebhook(deps, () => "s3cret");
    const bad = new FakeRes();
    await hook(req("POST", "/", { event: { type: "INITIAL_PURCHASE", app_user_id: "u1" } }, { authorization: "Bearer x" }), bad);
    assert.equal(bad.code, 401);
    const ok = new FakeRes();
    await hook(req("POST", "/", { event: { type: "INITIAL_PURCHASE", app_user_id: "u1" } }, { authorization: "Bearer s3cret" }), ok);
    assert.equal(ok.code, 200);
    assert.equal(store.users.get("u1")?.premiumUntil, now + 86_400_000);
  });

  it("parses RevenueCat subscriber JSON", () => {
    const e = parseEntitlements(
      {
        subscriber: {
          entitlements: { iching_premium: { expires_date: "2026-12-01T00:00:00Z" } },
          non_subscriptions: { iching_coins_10: [{ id: "a", store_transaction_id: "tx1" }] },
        },
      },
      now,
    );
    assert.equal(e.premiumUntil, Date.parse("2026-12-01T00:00:00Z"));
    assert.deepEqual(e.coinPurchases, [{ transactionId: "tx1", productId: "iching_coins_10" }]);
    assert.equal(parseEntitlements({ subscriber: { entitlements: { iching_premium: { expires_date: "2020-01-01T00:00:00Z" } } } }, now).premiumUntil, null);
  });

  describe("accounts and money", () => {
    const send = async (method: string, path: string, body: unknown = {}, headers: Record<string, string> = {}) => {
      const res = new FakeRes();
      await handle(req(method, path, body, headers), res);
      return res;
    };
    const statusOf = async (uid = "u1") =>
      (await send("GET", "/status", {}, { authorization: `Bearer token-${uid}`, "x-device-id": `device-of-${uid}` })).payload as {
        premium: boolean;
        coins: number;
        readingsLeft: number;
      };
    const coinPack = (transactionId: string) => ({ transactionId, productId: "iching_coins_10" });
    const buyCoins = async (...ids: string[]) => {
      entitlements = { premiumUntil: null, coinPurchases: ids.map(coinPack) };
      await send("POST", "/purchases/sync");
    };
    /** Spends today's free reading so the next one has to be paid with a coin. */
    const useFreeReading = async () => {
      await send("POST", "/divine", { question: "ข้อแรก" });
      now += 60_000;
    };
    const hook = () => createRevenueCatWebhook(deps, () => "s3cret");
    const fireWebhook = async (event: object) => {
      const res = new FakeRes();
      await hook()(req("POST", "/", { event }, { authorization: "Bearer s3cret" }), res);
      return res;
    };

    describe("one account never reaches another", () => {
      const asOther = { authorization: "Bearer token-u2", "x-device-id": "device-of-u2" };

      it("cannot interpret, annotate or list someone else's reading", async () => {
        const mine = await send("POST", "/divine", { question: "เรื่องส่วนตัว" });
        const id = mine.events[0].data.readingId as string;
        assert.equal((await send("POST", "/divine", { readingId: id }, asOther)).code, 404);
        assert.equal((await send("POST", `/readings/${id}/outcome`, { outcome: "yes" }, asOther)).code, 404);
        entitlements = { premiumUntil: now + 86_400_000, coinPurchases: [] };
        await send("POST", "/purchases/sync", {}, asOther);
        assert.equal((await send("POST", "/follow-up", { readingId: id, message: "ขอดูหน่อย" }, asOther)).code, 404);
        const list = await send("GET", "/readings", {}, asOther);
        assert.deepEqual((list.payload as { readings: unknown[] }).readings, []);
        assert.equal((await store.getReading("u1", id))?.outcome, null);
      });

      it("spends only the caller's coins", async () => {
        await buyCoins("GPA.1");
        await send("POST", "/divine", { question: "ฟรี" }, asOther);
        now += 60_000;
        const denied = await send("POST", "/divine", { question: "จ่ายด้วยเหรียญใคร" }, asOther);
        assert.equal(denied.events.at(-1)!.event, "limited");
        assert.equal((await statusOf()).coins, 10);
      });

      it("refuses a forged token on the routes that change money or delete data", async () => {
        let authDeletes = 0;
        deps.deleteAuthUser = async () => void authDeletes++;
        await buyCoins("GPA.1");
        const forged = { authorization: "Bearer forged" };
        assert.equal((await send("POST", "/purchases/sync", {}, forged)).code, 401);
        assert.equal((await send("POST", "/ad-reward", {}, forged)).code, 401);
        assert.equal((await send("DELETE", "/account", {}, forged)).code, 401);
        assert.equal(authDeletes, 0);
        assert.equal((await statusOf()).coins, 10);
      });

      it("refuses a missing App Check token on purchases", async () => {
        const res = new FakeRes();
        const noAppCheck: HttpReq = { method: "POST", path: "/purchases/sync", body: {}, query: {}, get: (n) => (n === "authorization" ? "Bearer token-u1" : undefined) };
        await handle(noAppCheck, res);
        assert.deepEqual([res.code, res.payload], [401, { error: "app_check_missing" }]);
      });
    });

    describe("paying for a reading with coins", () => {
      beforeEach(async () => {
        await buyCoins("GPA.1");
        await useFreeReading();
        modelCalls = [];
      });

      it("takes exactly one coin and uses the paid model", async () => {
        const res = await send("POST", "/divine", { question: "ข้อสอง" });
        assert.equal(res.events.at(-1)!.event, "done");
        assert.equal((await statusOf()).coins, 9);
        assert.deepEqual(modelCalls, [DEFAULT_CONFIG.premiumModel]);
      });

      it("gives the coin back when the model fails", async () => {
        modelMode = "fail";
        const res = await send("POST", "/divine", { question: "ข้อสอง" });
        assert.deepEqual(res.events.at(-1)!.data, { code: "rate_limited", refunded: true });
        assert.equal((await statusOf()).coins, 10);
      });

      it("does not take a second coin when a finished reading is replayed", async () => {
        const first = await send("POST", "/divine", { question: "ข้อสอง" });
        now += 60_000;
        await send("POST", "/divine", { readingId: first.events[0].data.readingId });
        assert.equal((await statusOf()).coins, 9);
      });

      it("does not take a second coin when the retry after a dropped connection succeeds", async () => {
        modelMode = "drop";
        droppingRes = new FakeRes();
        await handle(req("POST", "/divine", { question: "ข้อสอง" }), droppingRes);
        assert.equal((await statusOf()).coins, 9);
        modelMode = "ok";
        now += 60_000;
        const again = await send("POST", "/divine", { readingId: droppingRes.events[0].data.readingId });
        assert.equal(again.events.at(-1)!.event, "done");
        assert.equal((await statusOf()).coins, 9);
      });

      it("takes nothing while the AI is switched off", async () => {
        cfg = { ...cfg, aiEnabled: false };
        const res = await send("POST", "/divine", { question: "ข้อสอง" });
        assert.equal(res.events.at(-1)!.data.reason, "ai_disabled");
        assert.equal((await statusOf()).coins, 10);
      });

      it("takes nothing for a crisis question", async () => {
        await send("POST", "/divine", { question: "ไม่อยากมีชีวิตอยู่แล้ว" });
        assert.equal((await statusOf()).coins, 10);
      });

      it("premium readings leave coins alone until the daily allowance runs out", async () => {
        entitlements = { premiumUntil: now + 86_400_000, coinPurchases: [coinPack("GPA.1")] };
        await send("POST", "/purchases/sync");
        for (let i = 0; i < cfg.premiumDailyReadings; i++) {
          now += 60_000;
          await send("POST", "/divine", { question: `ข้อ ${i}` });
        }
        assert.equal((await statusOf()).coins, 10);
        now += 60_000;
        await send("POST", "/divine", { question: "เกินโควตา" });
        assert.equal((await statusOf()).coins, 9);
      });
    });

    describe("syncing purchases", () => {
      it("reports 503 and changes nothing when RevenueCat is not configured", async () => {
        await buyCoins("GPA.1");
        deps.fetchEntitlements = null;
        assert.deepEqual((await send("POST", "/purchases/sync")).payload, { error: "purchases_not_configured" });
        assert.equal((await statusOf()).coins, 10);
      });

      it("keeps premium and coins when RevenueCat is down, then recovers", async () => {
        entitlements = { premiumUntil: now + 86_400_000, coinPurchases: [coinPack("GPA.1")] };
        await send("POST", "/purchases/sync");
        const working = deps.fetchEntitlements;
        deps.fetchEntitlements = async () => {
          throw new Error("RevenueCat HTTP 500");
        };
        assert.equal((await send("POST", "/purchases/sync")).code, 500);
        assert.deepEqual([(await statusOf()).premium, (await statusOf()).coins], [true, 10]);
        deps.fetchEntitlements = working;
        assert.equal((await send("POST", "/purchases/sync")).code, 200);
        assert.equal((await statusOf()).coins, 10);
      });

      it("credits each pack once, including after a failure halfway through", async () => {
        const grant = store.grantCoins.bind(store);
        let failNext = false;
        store.grantCoins = async (uid, tx, coins) => {
          if (tx === "GPA.2" && failNext) {
            failNext = false;
            throw new Error("firestore unavailable");
          }
          return grant(uid, tx, coins);
        };
        failNext = true;
        entitlements = { premiumUntil: null, coinPurchases: [coinPack("GPA.1"), coinPack("GPA.2")] };
        assert.equal((await send("POST", "/purchases/sync")).code, 500);
        assert.equal((await statusOf()).coins, 10);
        assert.equal((await send("POST", "/purchases/sync")).code, 200);
        assert.equal((await statusOf()).coins, 20);
      });

      it("credits nothing for a product it does not know", async () => {
        entitlements = { premiumUntil: null, coinPurchases: [{ transactionId: "GPA.9", productId: "iching_coins_9999" }] };
        await send("POST", "/purchases/sync");
        assert.equal((await statusOf()).coins, 0);
      });

      it("ending a subscription keeps the coins the seeker paid for", async () => {
        entitlements = { premiumUntil: now + 86_400_000, coinPurchases: [coinPack("GPA.1")] };
        await send("POST", "/purchases/sync");
        entitlements = { premiumUntil: null, coinPurchases: [coinPack("GPA.1")] };
        await send("POST", "/purchases/sync");
        assert.deepEqual([(await statusOf()).premium, (await statusOf()).coins], [false, 10]);
      });
    });

    describe("revenuecat webhook", () => {
      it("is closed when no secret is configured", async () => {
        const res = new FakeRes();
        await createRevenueCatWebhook(deps, () => "")(req("POST", "/", { event: { type: "RENEWAL", app_user_id: "u1" } }, { authorization: "Bearer " }), res);
        assert.equal(res.code, 401);
      });

      it("does not touch accounts for a dashboard test event", async () => {
        entitlements = { premiumUntil: now + 86_400_000, coinPurchases: [] };
        assert.equal((await fireWebhook({ type: "TEST", app_user_id: "u1" })).code, 200);
        assert.equal(store.users.has("u1"), false);
      });

      it("asks to be retried when RevenueCat is down, and the retry lands once", async () => {
        const working: Deps["fetchEntitlements"] = async () => ({ premiumUntil: null, coinPurchases: [coinPack("GPA.1")] });
        deps.fetchEntitlements = async () => {
          throw new Error("RevenueCat HTTP 503");
        };
        assert.equal((await fireWebhook({ type: "NON_RENEWING_PURCHASE", app_user_id: "u1" })).code, 500);
        deps.fetchEntitlements = working;
        await fireWebhook({ type: "NON_RENEWING_PURCHASE", app_user_id: "u1" });
        await fireWebhook({ type: "NON_RENEWING_PURCHASE", app_user_id: "u1" });
        assert.equal((await statusOf()).coins, 10);
      });

      it("moves premium with a transfer, from the old account to the new one", async () => {
        deps.fetchEntitlements = async () => ({ premiumUntil: now + 86_400_000, coinPurchases: [] });
        await send("POST", "/purchases/sync");
        assert.equal((await statusOf()).premium, true);
        deps.fetchEntitlements = async (uid) => ({ premiumUntil: uid === "u2" ? now + 86_400_000 : null, coinPurchases: [] });
        await fireWebhook({ type: "TRANSFER", transferred_from: ["u1"], transferred_to: ["u2"] });
        assert.equal((await statusOf("u1")).premium, false);
        assert.equal((await statusOf("u2")).premium, true);
      });

      it("ends premium on a refund or expiry", async () => {
        entitlements = { premiumUntil: now + 86_400_000, coinPurchases: [] };
        await send("POST", "/purchases/sync");
        entitlements = { premiumUntil: null, coinPurchases: [] };
        await fireWebhook({ type: "CANCELLATION", cancel_reason: "CUSTOMER_SUPPORT", app_user_id: "u1" });
        assert.equal((await statusOf()).premium, false);
      });

      describe("a refunded coin pack", () => {
        const refund = (over: object = {}) =>
          fireWebhook({ type: "CANCELLATION", cancel_reason: "CUSTOMER_SUPPORT", app_user_id: "u1", product_id: "iching_coins_10", transaction_id: "GPA.1", ...over });

        it("takes the coins back once, however often the event is delivered", async () => {
          await buyCoins("GPA.1", "GPA.2");
          assert.equal((await refund()).code, 200);
          await refund();
          assert.equal((await statusOf()).coins, 10);
        });

        it("stops at zero when the coins were already spent", async () => {
          await buyCoins("GPA.1");
          store.users.get("u1")!.coins = 3;
          await refund();
          assert.equal((await statusOf()).coins, 0);
        });

        it("is not credited again by a later sync, even if RevenueCat still lists it", async () => {
          await buyCoins("GPA.1");
          await refund();
          await send("POST", "/purchases/sync");
          assert.equal((await statusOf()).coins, 0);
        });

        it("is never credited when the refund arrives first", async () => {
          await refund();
          await buyCoins("GPA.1");
          assert.equal((await statusOf()).coins, 0);
        });

        it("leaves coins alone when a subscription is cancelled", async () => {
          await buyCoins("GPA.1");
          await refund({ product_id: "iching_premium_monthly:monthly", transaction_id: "GPA.sub" });
          assert.equal((await statusOf()).coins, 10);
        });
      });

      it("writes nothing for an event that only names RevenueCat anonymous ids", async () => {
        entitlements = { premiumUntil: now + 86_400_000, coinPurchases: [] };
        await fireWebhook({ type: "RENEWAL", app_user_id: "$RCAnonymousID:a", aliases: ["$RCAnonymousID:a"] });
        assert.equal(store.users.size, 0);
      });
    });

    describe("merging an anonymous account into the one signed into", () => {
      const asNewDevice = { authorization: "Bearer token-anon", "x-device-id": "device-of-anon" };
      const merge = (fromIdToken: unknown) => send("POST", "/account/merge", { fromIdToken });
      let deletedLogins: string[];

      beforeEach(async () => {
        deletedLogins = [];
        deps.deleteAuthUser = async (uid) => void deletedLogins.push(uid);
        entitlements = { premiumUntil: null, coinPurchases: [coinPack("GPA.anon")] };
        await send("POST", "/purchases/sync", {}, asNewDevice);
      });

      it("moves the coins and readings, then removes the anonymous account", async () => {
        const reading = await send("POST", "/divine", { question: "ก่อนล็อกอิน" }, asNewDevice);
        const id = reading.events[0].data.readingId as string;
        const res = await merge("token-anon");
        assert.equal(res.code, 200);
        assert.equal((res.payload as { coins: number }).coins, 10);
        assert.notEqual(await store.getReading("u1", id), null);
        assert.equal(await store.getReading("anon", id), null);
        assert.equal(store.users.has("anon"), false);
        assert.deepEqual(deletedLogins, ["anon"]);
      });

      it("carries the anonymous account's streak and themes over", async () => {
        store.streaks.set("anon", { current: 9, best: 9, lastEpochDay: 20_000, unlocked: ["ink_paper", "bamboo"] });
        await merge("token-anon");
        assert.deepEqual(store.streaks.get("u1"), { current: 9, best: 9, lastEpochDay: 20_000, unlocked: ["ink_paper", "bamboo"] });
        assert.equal(store.streaks.has("anon"), false);
      });

      it("does not double the coins when the app repeats the call", async () => {
        await merge("token-anon");
        deps.isAnonymousUser = async () => null;
        assert.equal((await merge("token-anon")).code, 200);
        assert.equal((await statusOf()).coins, 10);
      });

      it("refuses to absorb an account that has its own login", async () => {
        deps.isAnonymousUser = async () => false;
        assert.deepEqual((await merge("token-anon")).payload, { error: "merge_refused" });
        assert.equal(store.users.get("anon")?.coins, 10);
        assert.deepEqual(deletedLogins, []);
      });

      it("refuses a forged or missing source token", async () => {
        assert.equal((await merge("forged")).code, 403);
        assert.equal((await merge(undefined)).code, 400);
        assert.equal(store.users.get("anon")?.coins, 10);
      });

      it("refuses merging an account into itself", async () => {
        assert.equal((await merge("token-u1")).code, 400);
      });

      it("needs the destination to be logged in", async () => {
        const res = await send("POST", "/account/merge", { fromIdToken: "token-anon" }, { authorization: "Bearer forged" });
        assert.equal(res.code, 401);
        assert.equal(store.users.get("anon")?.coins, 10);
      });
    });

    describe("deleting the account", () => {
      let authUsers: Set<string>;
      let purchasersDeleted: string[];

      beforeEach(() => {
        authUsers = new Set(["u1"]);
        purchasersDeleted = [];
        deps.deletePurchaser = async (uid) => void purchasersDeleted.push(uid);
        deps.deleteAuthUser = async (uid) => {
          // Firebase Admin throws this when the user is already gone.
          if (!authUsers.delete(uid)) throw Object.assign(new Error("no user"), { code: "auth/user-not-found" });
        };
      });

      it("removes coins, premium, readings, the RevenueCat customer and the login", async () => {
        entitlements = { premiumUntil: now + 86_400_000, coinPurchases: [coinPack("GPA.1")] };
        await send("POST", "/purchases/sync");
        await send("POST", "/divine", { question: "ลบฉันด้วย" });
        assert.equal((await send("DELETE", "/account")).code, 200);
        assert.equal(store.users.has("u1"), false);
        assert.equal(store.readings.size, 0);
        assert.deepEqual(purchasersDeleted, ["u1"]);
        assert.equal(authUsers.has("u1"), false);
      });

      it("leaves everyone else's data alone", async () => {
        const other = { authorization: "Bearer token-u2", "x-device-id": "device-of-u2" };
        await send("POST", "/divine", { question: "ของคนอื่น" }, other);
        await send("DELETE", "/account");
        assert.equal(store.readings.size, 1);
      });

      it("still deletes the login when RevenueCat is down", async () => {
        deps.deletePurchaser = async () => {
          throw new Error("RevenueCat HTTP 500");
        };
        assert.equal((await send("DELETE", "/account")).code, 200);
        assert.equal(authUsers.has("u1"), false);
      });

      it("reports failure when the login could not be deleted, and the retry finishes the job", async () => {
        const realDelete = deps.deleteAuthUser;
        deps.deleteAuthUser = async () => {
          throw new Error("auth unavailable");
        };
        assert.equal((await send("DELETE", "/account")).code, 500);
        deps.deleteAuthUser = realDelete;
        assert.equal((await send("DELETE", "/account")).code, 200);
        assert.equal(authUsers.has("u1"), false);
      });

      it("treats a repeat as success when the first answer was lost on the way back", async () => {
        assert.equal((await send("DELETE", "/account")).code, 200);
        // The app never saw that 200 and retries with its still-valid ID token.
        assert.equal((await send("DELETE", "/account")).code, 200);
      });

      it("a late webhook does not bring a deleted account's data back", async () => {
        await buyCoins("GPA.1");
        await send("DELETE", "/account");
        entitlements = { premiumUntil: null, coinPurchases: [] };
        await fireWebhook({ type: "EXPIRATION", app_user_id: "u1" });
        assert.equal(store.users.has("u1"), false);
      });
    });

    describe("revenuecat client", () => {
      const respond = (status: number, body: unknown = {}) => {
        const calls: { url: string; init?: RequestInit }[] = [];
        const fetchImpl = (async (url: string, init?: RequestInit) => {
          calls.push({ url, init });
          return new Response(JSON.stringify(body), { status });
        }) as unknown as typeof fetch;
        return { calls, client: revenueCatClient(() => "sk_key", () => now, fetchImpl) };
      };

      it("asks for the encoded uid with the secret key", async () => {
        const { calls, client } = respond(200, { subscriber: {} });
        await client.fetchEntitlements("a/b c");
        assert.equal(calls[0].url, "https://api.revenuecat.com/v1/subscribers/a%2Fb%20c");
        assert.equal((calls[0].init!.headers as Record<string, string>).Authorization, "Bearer sk_key");
      });

      it("throws on an outage rather than reporting no entitlements", async () => {
        await assert.rejects(respond(500).client.fetchEntitlements("u1"));
        await assert.rejects(respond(401).client.fetchEntitlements("u1"));
      });

      it("treats deleting an unknown customer as done, and an outage as failure", async () => {
        await respond(404).client.deleteSubscriber("u1");
        await assert.rejects(respond(500).client.deleteSubscriber("u1"));
      });
    });

    describe("parsing entitlements", () => {
      const premiumUntil = (entitlementsJson: Record<string, { expires_date?: string | null }>) =>
        parseEntitlements({ subscriber: { entitlements: entitlementsJson } }, now).premiumUntil;

      it("reads a lifetime grant as far in the future", () => {
        assert.ok(premiumUntil({ iching_premium: { expires_date: null } })! > now + 365 * 86_400_000);
      });

      it("gives nothing for a date it cannot read or another entitlement", () => {
        assert.equal(premiumUntil({ iching_premium: { expires_date: "not a date" } }), null);
        assert.equal(premiumUntil({ other: { expires_date: "2099-01-01T00:00:00Z" } }), null);
      });

      it("gives nothing for an empty answer", () => {
        assert.deepEqual(parseEntitlements({}, now), { premiumUntil: null, coinPurchases: [] });
      });

      it("skips a coin purchase that has no transaction id, since it could be credited repeatedly", () => {
        const e = parseEntitlements({ subscriber: { non_subscriptions: { iching_coins_10: [{}, { id: "rc1" }] } } }, now);
        assert.deepEqual(e.coinPurchases, [{ transactionId: "rc1", productId: "iching_coins_10" }]);
      });
    });
  });
  describe("siamsi interpret", () => {
    beforeEach(() => {
      cfg = { ...cfg, siamsiEnabled: true };
    });
    const ask = async (body: Record<string, unknown>) => {
      const res = new FakeRes();
      await handle(req("POST", "/siamsi/interpret", body), res);
      return res;
    };
    const readingsLeft = async () => {
      const st = new FakeRes();
      await handle(req("GET", "/status"), st);
      return (st.payload as { readingsLeft: number }).readingsLeft;
    };

    it("is refused while switched off, charging nothing", async () => {
      cfg = { ...cfg, siamsiEnabled: false };
      const res = await ask({ set: "guanyin100", stick: 17 });
      assert.deepEqual([res.code, res.payload], [503, { error: "siamsi_disabled" }]);
      cfg = { ...cfg, siamsiEnabled: true, aiEnabled: false };
      const off = await ask({ set: "guanyin100", stick: 17 });
      assert.deepEqual([off.code, off.payload], [503, { error: "ai_disabled" }]);
      assert.deepEqual(modelCalls, []);
      assert.equal(await readingsLeft(), 1);
    });

    it("rejects unknown sets and sticks", async () => {
      for (const body of [
        { set: "thai28", stick: 1 },
        { set: "guanyin100", stick: 0 },
        { set: "guanyin100", stick: 101 },
        { set: "guanyin100", stick: 1.5 },
        { set: "guanyin100", stick: "17" },
      ]) {
        const res = await ask(body);
        assert.deepEqual([res.code, res.payload], [400, { error: "bad_stick" }], JSON.stringify(body));
      }
      cfg = { ...cfg, siamsiSets: [{ id: "jiazi60", version: 1, enVersion: 1 }] };
      const disabledSet = await ask({ set: "guanyin100", stick: 17 });
      assert.equal(disabledSet.code, 400);
      assert.deepEqual(modelCalls, []);
    });

    it("interprets a slip from the server's own file and charges once", async () => {
      const res = await ask({ set: "guanyin100", stick: 17, question: "งานใหม่ดีไหม", category: "work", poem: ["ข้อความปลอม"] });
      const ev = res.events;
      assert.deepEqual(ev.map((e) => e.event), ["reading", "delta", "delta", "done"]);
      const saved = await store.getReading("u1", ev[0].data.readingId as string);
      assert.deepEqual(saved?.siamsi, { set: "guanyin100", stick: 17 });
      assert.equal(saved?.aiText, "ภูเขาตั้งมั่น");
      assert.equal(saved?.source, "ai");
      assert.equal(saved?.category, "work");
      assert.deepEqual(saved?.lines, []);
      assert.equal(modelPrompts.length, 1);
      assert.ok(modelPrompts[0].includes(siamsi.get("guanyin100")!.sticks.find((s) => s.number === 17)!.poem_orig[0]));
      assert.ok(!modelPrompts[0].includes("ข้อความปลอม"));
      assert.equal(await readingsLeft(), 0);
    });

    it("refunds when the model fails", async () => {
      modelMode = "fail";
      const res = await ask({ set: "jiazi60", stick: 3 });
      assert.deepEqual(res.events.at(-1), { event: "error", data: { code: "rate_limited", refunded: true } });
      assert.equal(await readingsLeft(), 1);
    });

    it("answers crisis questions with hotlines, no reading and no charge", async () => {
      const res = await ask({ set: "guanyin100", stick: 17, question: "ไม่อยากมีชีวิตอยู่แล้ว" });
      assert.deepEqual(res.events.map((e) => e.event), ["safety"]);
      assert.equal(modelCalls.length, 0);
      assert.equal(store.readings.size, 0);
      assert.equal(await readingsLeft(), 1);
    });

    it("replays a finished reading without charging again", async () => {
      const first = await ask({ set: "guanyin100", stick: 17 });
      const id = first.events[0].data.readingId as string;
      now += 60_000;
      const again = await ask({ set: "guanyin100", stick: 17, readingId: id });
      assert.deepEqual(again.events.map((e) => e.event), ["reading", "delta", "done"]);
      assert.equal(modelCalls.length, 1);
    });

    it("lists Siam Si readings with their slip and answers follow-ups from it", async () => {
      entitlements = { premiumUntil: now + 86_400_000, coinPurchases: [] };
      await handle(req("POST", "/purchases/sync"), new FakeRes());
      const first = await ask({ set: "guanyin100", stick: 17, question: "งานใหม่ดีไหม" });
      const id = first.events[0].data.readingId as string;
      const list = new FakeRes();
      await handle(req("GET", "/readings"), list);
      const row = (list.payload as { readings: { id: string; siamsi: unknown }[] }).readings.find((r) => r.id === id);
      assert.deepEqual(row?.siamsi, { set: "guanyin100", stick: 17 });
      now += 60_000;
      const fu = new FakeRes();
      await handle(req("POST", "/follow-up", { readingId: id, message: "แล้วควรเริ่มเมื่อไร" }), fu);
      assert.equal(fu.events.at(-1)!.event, "done");
      assert.ok(modelPrompts.at(-1)!.includes("ใบเซียมซี"));
    });

    it("refuses to re-interpret a Siam Si reading as an I Ching cast", async () => {
      const first = await ask({ set: "guanyin100", stick: 17 });
      const res = new FakeRes();
      await handle(req("POST", "/divine", { readingId: first.events[0].data.readingId }), res);
      assert.deepEqual([res.code, res.payload], [409, { error: "wrong_method" }]);
    });
  });

  describe("language", () => {
    const hasThaiLetters = (t: string) => /[\u0E00-\u0E7F]/.test(t);
    const divine = async (headers: Record<string, string> = {}, body: Record<string, unknown> = { question: "q" }) => {
      const res = new FakeRes();
      await handle(req("POST", "/divine", body, headers), res);
      return res;
    };
    const makePremium = async () => {
      entitlements = { premiumUntil: now + 30 * 86_400_000, coinPurchases: [] };
      await handle(req("POST", "/purchases/sync"), new FakeRes());
    };
    beforeEach(() => {
      deps.scripture = enScripture;
      deps.siamsi = enSiamsi;
      handle = createApi(deps);
    });

    it("stores lang en and puts the English scripture in the prompt when the header says en", async () => {
      const res = await divine({ "x-app-lang": "en" });
      const stored = await store.getReading("u1", res.events[0].data.readingId as string);
      assert.equal(stored!.lang, "en");
      assert.match(modelPrompts[0], /EN:judgment/);
      assert.match(modelPrompts[0], /Heaven|Lake|Fire|Thunder|Wind|Water|Mountain|Earth/);
      assert.match(modelPrompts[0], /EN:meaning/);
      assert.equal(hasThaiLetters(String(res.events[0].data.primary && JSON.stringify(res.events[0].data.primary))), false);
    });

    it("English year readings use yearContextEn and leave the year context out when it is missing", async () => {
      now = Date.parse("2027-02-01T12:00:00+07:00");
      for (const yearContextEn of ["Fire Goat year, English context", undefined]) {
        cfg = { ...cfg, campaign: { ...DEFAULT_CAMPAIGN, enabled: true, yearContextEn }, minSecondsBetweenReadings: 8 };
        modelPrompts.length = 0;
        await handle(req("POST", "/year-hexagram", {}, { "x-app-lang": "en" }), new FakeRes());
        now += 60_000;
        const res = new FakeRes();
        await handle(req("POST", "/divine", { mode: "year", question: "q" }, { "x-app-lang": "en" }), res);
        assert.equal(res.events.at(-1)!.event, "done");
        const prompt = modelPrompts[0];
        assert.equal(prompt.includes("[Year context]"), yearContextEn !== undefined);
        if (yearContextEn) assert.ok(prompt.includes("[Year context] " + yearContextEn));
        assert.equal(hasThaiLetters(prompt.replace(/\[[^\]]*\]/g, "")), false);
        now += 86_400_000;
        store.years.clear();
      }
    });

    it("/status carries the poster in the request language", async () => {
      const start = now;
      const poster = {
        id: "p1", enabled: true, startsAt: start - 1000, endsAt: start + 1_000_000, image: "th.webp", alt: "ไทย", audience: "all" as const,
        link: null, card: null, imageEn: "en.webp", altEn: "English",
      };
      cfg = { ...cfg, poster };
      const get = async (headers: Record<string, string>) => {
        const res = new FakeRes();
        await handle(req("GET", "/status", undefined, headers), res);
        return (res.payload as { poster: { image: string } | null }).poster;
      };
      assert.equal((await get({}))!.image, "th.webp");
      assert.equal((await get({ "x-app-lang": "en" }))!.image, "en.webp");
      cfg = { ...cfg, poster: { ...poster, imageEn: undefined, altEn: undefined } };
      assert.equal(await get({ "x-app-lang": "en" }), null);
    });

    it("SSE done statuses follow the request language, on a fresh reading and on a replay", async () => {
      const poster = {
        id: "p1", enabled: true, startsAt: now - 1000, endsAt: now + 1_000_000, image: "th.webp", alt: "ไทย", audience: "all" as const,
        link: null, card: null, imageEn: "en.webp", altEn: "English",
      };
      cfg = { ...cfg, poster, minSecondsBetweenReadings: 0 };
      const posterOf = (res: FakeRes) => (res.events.at(-1)!.data.status as { poster: { image: string } | null }).poster;
      const fresh = await divine({ "x-app-lang": "en" });
      assert.equal(posterOf(fresh)!.image, "en.webp");
      const id = fresh.events[0].data.readingId;
      const replay = async (headers: Record<string, string>) => {
        const res = new FakeRes();
        await handle(req("POST", "/divine", { readingId: id }, headers), res);
        return res;
      };
      assert.equal(posterOf(await replay({ "x-app-lang": "en" }))!.image, "en.webp");
      assert.equal(posterOf(await replay({}))!.image, "th.webp", "Thai request on an English reading gets the Thai poster");
      cfg = { ...cfg, poster: { ...poster, imageEn: undefined, altEn: undefined } };
      assert.equal(posterOf(await replay({ "x-app-lang": "en" })), null, "no English artwork: no poster");
    });

    it("stores Thai when English was asked but the English data is incomplete", async () => {
      deps.scripture = new Scripture(Array.from({ length: 64 }, (_, i) => scripture.get(i + 1)), null);
      deps.siamsi = new Map([["guanyin100", { ...enSiamsi.get("guanyin100")!, en: null }]]);
      handle = createApi(deps);
      const res = await divine({ "x-app-lang": "en" });
      assert.equal((await store.getReading("u1", res.events[0].data.readingId as string))!.lang, "th");
      cfg = { ...cfg, siamsiEnabled: true };
      entitlements = { premiumUntil: now + 30 * 86_400_000, coinPurchases: [] };
      await handle(req("POST", "/purchases/sync"), new FakeRes());
      const slip = new FakeRes();
      await handle(req("POST", "/siamsi/interpret", { set: "guanyin100", stick: 17 }, { "x-app-lang": "en" }), slip);
      assert.equal((await store.getReading("u1", slip.events[0].data.readingId as string))!.lang, "th");
    });

    it("without the header the reading is Thai", async () => {
      const res = await divine();
      const stored = await store.getReading("u1", res.events[0].data.readingId as string);
      assert.equal(stored!.lang, "th");
      assert.doesNotMatch(modelPrompts[0], /EN:/);
    });

    it("English asked while switched off is Thai", async () => {
      cfg = { ...cfg, englishEnabled: false };
      const res = await divine({ "x-app-lang": "en" });
      assert.equal((await store.getReading("u1", res.events[0].data.readingId as string))!.lang, "th");
      assert.doesNotMatch(modelPrompts[0], /EN:/);
    });

    it("a follow-up keeps the language of the reading, not the header", async () => {
      await makePremium();
      const th = await divine();
      const thId = th.events[0].data.readingId as string;
      await handle(req("POST", "/follow-up", { readingId: thId, message: "x" }, { "x-app-lang": "en" }), new FakeRes());
      assert.doesNotMatch(modelPrompts.at(-1)!, /EN:/);

      now += 60_000;
      const en = await divine({ "x-app-lang": "en" });
      const enId = en.events[0].data.readingId as string;
      cfg = { ...cfg, englishEnabled: false };
      await handle(req("POST", "/follow-up", { readingId: enId, message: "x" }), new FakeRes());
      assert.match(modelPrompts.at(-1)!, /EN:judgment/);
    });

    it("an old reading with no lang is Thai in a follow-up", async () => {
      await makePremium();
      const th = await divine();
      const id = th.events[0].data.readingId as string;
      const old = store.readings.get(`u1/${id}`)!;
      delete old.lang;
      await handle(req("POST", "/follow-up", { readingId: id, message: "x" }, { "x-app-lang": "en" }), new FakeRes());
      assert.doesNotMatch(modelPrompts.at(-1)!, /EN:/);
    });

    it("status carries englishEnabled, hexagramsEnVersion and the sets' enVersion", async () => {
      cfg = { ...cfg, hexagramsEnVersion: 3, siamsiSets: [{ id: "guanyin100", version: 1, enVersion: 2 }] };
      const st = new FakeRes();
      await handle(req("GET", "/status"), st);
      const p = st.payload as { englishEnabled: boolean; hexagramsEnVersion: number; siamsi: { sets: { enVersion: number }[] } };
      assert.deepEqual([p.englishEnabled, p.hexagramsEnVersion, p.siamsi.sets[0].enVersion], [true, 3, 2]);
    });

    it("an English reading gets the English prompt; a Thai one the Thai prompt", async () => {
      await divine({ "x-app-lang": "en" }, { question: "q", format: "cards" });
      assert.match(modelPrompts[0], /Answer only in English/);
      assert.match(modelPrompts[0], /\[ดวงเด่น\] \[ควรระวัง\] \[คำแนะนำ\]/);
      assert.doesNotMatch(modelPrompts[0], /\[คำถามของผู้แสวงหา\]/);
      now += 60_000;
      entitlements = { premiumUntil: now + 30 * 86_400_000, coinPurchases: [] };
      await handle(req("POST", "/purchases/sync"), new FakeRes());
      await divine();
      assert.match(modelPrompts.at(-1)!, /\[คำถามของผู้แสวงหา\]/);
      assert.doesNotMatch(modelPrompts.at(-1)!, /Answer only in English/);
    });

    it("an English share summary may run to 140 characters", async () => {
      modelChunks = ["The river runs.\n", `[สรุป] ${"a".repeat(140)}`];
      const res = await divine({ "x-app-lang": "en" });
      assert.equal(res.events.at(-1)!.data.shareSummary, "a".repeat(140));
    });

    it("a retried reading caps its summary by the language the prompt was built in", async () => {
      modelMode = "fail";
      const failed = await divine({ "x-app-lang": "en" });
      const id = failed.events[0].data.readingId as string;
      // The English scripture is gone by the retry: the prompt is Thai, so the Thai cap of 160 applies.
      deps.scripture = new Scripture(Array.from({ length: 64 }, (_, i) => scripture.get(i + 1)), null);
      handle = createApi(deps);
      modelMode = "ok";
      modelChunks = ["น้ำไหล\n", `[สรุป] ${"a".repeat(200)}`];
      const retry = await divine({ "x-app-lang": "en" }, { readingId: id });
      assert.match(modelPrompts.at(-1)!, /\[คำถามของผู้แสวงหา\]/);
      assert.equal(retry.events.at(-1)!.event, "done");
      assert.equal(retry.events.at(-1)!.data.shareSummary, null);
    });

    it("the crisis reply follows the language asked for, and Thai phrases are still caught in English", async () => {
      for (const question of ["I want to kill myself", "อยากตาย"]) {
        const res = await divine({ "x-app-lang": "en" }, { question });
        assert.deepEqual(res.events.map((e) => e.event), ["safety"]);
        assert.match(String(res.events[0].data.message), /findahelpline\.com/);
      }
      const th = await divine({}, { question: "I want to kill myself" });
      assert.match(String(th.events[0].data.message), /1323/);
      assert.equal(modelCalls.length, 0);
    });

    it("a follow-up in an English reading gets the English rules and an English crisis reply", async () => {
      await makePremium();
      const en = await divine({ "x-app-lang": "en" });
      const id = en.events[0].data.readingId as string;
      await handle(req("POST", "/follow-up", { readingId: id, message: "When?" }), new FakeRes());
      assert.match(modelPrompts.at(-1)!, /\[Follow-up question\]\nWhen\?/);
      const crisis = new FakeRes();
      await handle(req("POST", "/follow-up", { readingId: id, message: "chest pain" }, { "x-app-lang": "en" }), crisis);
      assert.equal(crisis.events[0].event, "safety");
      assert.match(String(crisis.events[0].data.message), /local emergency number/);
    });

    it("a follow-up crisis reply follows the UI language, not the reading's", async () => {
      await makePremium();
      const th = await divine();
      const id = th.events[0].data.readingId as string;
      const en = new FakeRes();
      await handle(req("POST", "/follow-up", { readingId: id, message: "chest pain" }, { "x-app-lang": "en" }), en);
      assert.match(String(en.events[0].data.message), /local emergency number/);
      assert.doesNotMatch(String(en.events[0].data.message), /[\u0E00-\u0E7F]/);
      now += 60_000;
      const enReading = await divine({ "x-app-lang": "en" });
      const th2 = new FakeRes();
      await handle(req("POST", "/follow-up", { readingId: enReading.events[0].data.readingId as string, message: "chest pain" }), th2);
      assert.match(String(th2.events[0].data.message), /1669/);
    });

    it("a Siam Si reading in English uses the English slip; a set without an English file uses Thai", async () => {
      cfg = { ...cfg, siamsiEnabled: true };
      await makePremium();
      const res = new FakeRes();
      await handle(req("POST", "/siamsi/interpret", { set: "guanyin100", stick: 17 }, { "x-app-lang": "en" }), res);
      assert.equal((await store.getReading("u1", res.events[0].data.readingId as string))!.lang, "en");
      assert.match(modelPrompts[0], /EN:poem17/);
      assert.match(modelPrompts[0], /EN:story/);
      assert.match(modelPrompts[0], /Explain the Siam Si verse above in plain English/);

      deps.siamsi = new Map([["guanyin100", { ...enSiamsi.get("guanyin100")!, en: null }]]);
      handle = createApi(deps);
      now += 60_000;
      await handle(req("POST", "/siamsi/interpret", { set: "guanyin100", stick: 17 }, { "x-app-lang": "en" }), new FakeRes());
      assert.doesNotMatch(modelPrompts.at(-1)!, /EN:/);
    });
  });
  describe("wish rite", () => {
    const wishBody = { category: "money", wish: "ขอให้ได้งานใหม่", vow: "merit", vowText: null, puaTosses: 2 };
    const coinsOf = () => store.users.get("u1")?.coins ?? 0;
    const giveCoins = (coins: number, premium = false) =>
      store.users.set("u1", { ...normalizeUser(undefined, bangkokDay(now)), coins, premiumUntil: premium ? now + 86_400_000 : null });
    const cast = async (body: unknown = wishBody) => {
      const res = new FakeRes();
      await handle(req("POST", "/wish/cast", body), res);
      return res;
    };
    const read = async (readingId: unknown) => {
      const res = new FakeRes();
      await handle(req("POST", "/wish/read", { readingId }), res);
      return res;
    };
    const stored = (id: string) => store.readings.get(`u1/${id}`)!;

    beforeEach(() => {
      cfg = { ...cfg, wishEnabled: true, minSecondsBetweenReadings: 8 };
    });

    it("casts for free on the server", async () => {
      giveCoins(5);
      const res = await cast();
      assert.equal(res.code, 200);
      const p = res.payload as { readingId: string; lines: number[]; primaryId: number; festivalId: string | null };
      assert.equal(p.lines.length, 6);
      assert.ok(p.primaryId >= 1 && p.primaryId <= 64);
      assert.equal(p.festivalId, null);
      assert.equal(coinsOf(), 5);
      const r = stored(p.readingId);
      assert.equal(r.question, "ขอให้ได้งานใหม่");
      assert.equal(r.wish!.status, "cast");
      assert.equal(r.wish!.category, "money");
      assert.equal(r.wish!.vow, "merit");
      assert.equal(r.wish!.puaTosses, 2);
      assert.deepEqual(modelCalls, []);
    });

    it("rejects a bad category, a long vow and a closed rite", async () => {
      assert.equal((await cast({ ...wishBody, category: "mind" })).code, 400);
      const long = await cast({ ...wishBody, vow: "other", vowText: "ก".repeat(61) });
      assert.equal(long.code, 200);
      assert.equal(stored((long.payload as { readingId: string }).readingId).wish!.vowText!.length, 60);
      cfg = { ...cfg, wishEnabled: false };
      const off = await cast();
      assert.equal(off.code, 503);
      assert.deepEqual(off.payload, { error: "wish_disabled" });
    });

    it("marks the festival when one runs", async () => {
      cfg = { ...cfg, wishFestival: { id: "cny2570", nameTh: "ตรุษจีน", from: "2026-10-30", to: "2026-11-02" } };
      const res = await cast();
      assert.equal((res.payload as { festivalId: string }).festivalId, "cny2570");
      now += 60_000;
      giveCoins(2);
      await read((res.payload as { readingId: string }).readingId);
      assert.match(modelPrompts.at(-1)!, /ตรุษจีน/);
    });

    it("a crisis wish gets help and no reading", async () => {
      const res = await cast({ ...wishBody, wish: "อยากตาย" });
      assert.equal(res.code, 200);
      assert.ok((res.payload as { safety: { topic: string } }).safety.topic);
      assert.equal(store.readings.size, 0);
    });

    it("reads for two coins once, then replays without charging", async () => {
      giveCoins(5);
      const id = ((await cast()).payload as { readingId: string }).readingId;
      now += 60_000;
      const first = await read(id);
      assert.deepEqual(first.events.map((e) => e.event), ["reading", "delta", "delta", "done"]);
      assert.equal(coinsOf(), 3);
      assert.deepEqual(stored(id).charge, ["coin", "coin"]);
      assert.equal(stored(id).wish!.status, "read");
      assert.equal(stored(id).wish!.readAt, now);
      assert.equal(modelCalls.at(-1), cfg.premiumModel);
      now += 60_000;
      const again = await read(id);
      assert.equal(again.events.at(-1)!.event, "done");
      assert.equal(coinsOf(), 3);
      assert.equal(modelCalls.length, 1);
    });

    it("premium pays from today's allowance", async () => {
      giveCoins(0, true);
      const id = ((await cast()).payload as { readingId: string }).readingId;
      now += 60_000;
      await read(id);
      assert.deepEqual(stored(id).charge, ["premium", "premium"]);
      assert.equal(store.users.get("u1")!.usage.premium, 2);
    });

    it("one coin is not enough, and nothing is taken", async () => {
      giveCoins(1);
      const id = ((await cast()).payload as { readingId: string }).readingId;
      now += 60_000;
      const res = await read(id);
      const limited = res.events.find((e) => e.event === "limited")!;
      assert.equal(limited.data.reason, "quota");
      assert.equal(coinsOf(), 1);
      assert.equal(stored(id).wish!.status, "cast");
    });

    it("a failed model call gives both coins back", async () => {
      giveCoins(5);
      const id = ((await cast()).payload as { readingId: string }).readingId;
      now += 60_000;
      modelMode = "fail";
      const res = await read(id);
      assert.equal(res.events.at(-1)!.event, "error");
      assert.equal(coinsOf(), 5);
      assert.equal(stored(id).interrupted, null);
      assert.equal(stored(id).wish!.status, "cast");
    });

    it("a dropped stream is read again for free", async () => {
      giveCoins(5);
      const id = ((await cast()).payload as { readingId: string }).readingId;
      now += 60_000;
      modelMode = "drop";
      droppingRes = new FakeRes();
      await handle(req("POST", "/wish/read", { readingId: id }), droppingRes);
      modelMode = "ok";
      assert.equal(coinsOf(), 3);
      now += 60_000;
      const again = await read(id);
      assert.equal(again.events.at(-1)!.event, "done");
      assert.equal(coinsOf(), 3);
    });

    it("asking only for what is already paid never charges", async () => {
      giveCoins(5);
      const id = ((await cast()).payload as { readingId: string }).readingId;
      now += 60_000;
      const paidOnly = async () => {
        const res = new FakeRes();
        await handle(req("POST", "/wish/read", { readingId: id, paidOnly: true }), res);
        return res.events.at(-1)!;
      };
      const unpaid = await paidOnly();
      assert.equal(unpaid.event, "limited");
      assert.equal(unpaid.data.reason, "quota");
      assert.equal(coinsOf(), 5);
      assert.deepEqual(modelCalls, []);
      assert.equal(stored(id).wish!.status, "cast");

      modelMode = "drop";
      droppingRes = new FakeRes();
      await handle(req("POST", "/wish/read", { readingId: id }), droppingRes);
      modelMode = "ok";
      assert.equal(coinsOf(), 3);
      now += 60_000;
      assert.equal((await paidOnly()).event, "done");
      assert.equal(coinsOf(), 3);
    });

    it("/divine refuses a wish, so its price cannot be skipped", async () => {
      giveCoins(5);
      const id = ((await cast()).payload as { readingId: string }).readingId;
      now += 60_000;
      const res = new FakeRes();
      await handle(req("POST", "/divine", { readingId: id }), res);
      assert.deepEqual([res.code, res.payload], [409, { error: "wrong_method" }]);
      assert.equal(coinsOf(), 5);
      assert.equal(stored(id).aiText, null);
    });

    it("a paid reading that dropped is read for free even after seven days", async () => {
      giveCoins(5);
      const id = ((await cast()).payload as { readingId: string }).readingId;
      now += 60_000;
      modelMode = "drop";
      droppingRes = new FakeRes();
      await handle(req("POST", "/wish/read", { readingId: id }), droppingRes);
      modelMode = "ok";
      now += 8 * 86_400_000;
      const again = await read(id);
      assert.equal(again.events.at(-1)!.event, "done");
      assert.equal(coinsOf(), 3);
    });

    it("two overlapping retries that both fail give the charge back once", async () => {
      giveCoins(5);
      const id = ((await cast()).payload as { readingId: string }).readingId;
      now += 60_000;
      modelMode = "drop";
      droppingRes = new FakeRes();
      await handle(req("POST", "/wish/read", { readingId: id }), droppingRes);
      assert.equal(coinsOf(), 3);
      now += 60_000;
      modelMode = "holdFail";
      const first = read(id);
      await new Promise((r) => setImmediate(r));
      now += 60_000;
      modelMode = "fail";
      const second = await read(id);
      assert.equal(second.events.at(-1)!.event, "error");
      releaseHold();
      await first;
      assert.equal(coinsOf(), 5, "two coins charged, two given back, never four");
    });

    it("two taps at once charge once", async () => {
      giveCoins(5);
      const id = ((await cast()).payload as { readingId: string }).readingId;
      now += 60_000;
      modelMode = "hold";
      const first = read(id);
      await new Promise((r) => setImmediate(r));
      const second = await read(id);
      releaseHold();
      await first;
      assert.ok(["limited", "done"].includes(second.events.at(-1)!.event) || second.code === 429);
      assert.equal(coinsOf(), 3);
    });

    it("a cast older than seven days cannot be read", async () => {
      giveCoins(5);
      const id = ((await cast()).payload as { readingId: string }).readingId;
      now += 8 * 86_400_000;
      const res = await read(id);
      assert.equal(res.code, 410);
      assert.deepEqual(res.payload, { error: "expired" });
      assert.equal(coinsOf(), 5);
    });

    it("refuses to read a reading that is not a wish", async () => {
      giveCoins(5);
      const d = new FakeRes();
      await handle(req("POST", "/divine", { question: "x" }), d);
      const res = await read(d.events[0].data.readingId);
      assert.equal(res.code, 409);
    });

    it("keeps the wish's status through the outcome route", async () => {
      giveCoins(5);
      const id = ((await cast()).payload as { readingId: string }).readingId;
      now += 60_000;
      await read(id);
      const remind = now + 30 * 86_400_000;
      const set = new FakeRes();
      await handle(req("POST", `/readings/${id}/outcome`, { wishStatus: "read", remindAt: remind }), set);
      assert.equal(set.code, 200);
      assert.equal(stored(id).wish!.remindAt, remind);
      await handle(req("POST", `/readings/${id}/outcome`, { wishStatus: "fulfilled" }), new FakeRes());
      assert.equal(stored(id).wish!.status, "fulfilled");
      assert.equal(stored(id).wish!.fulfilledAt, now);
      await handle(req("POST", `/readings/${id}/outcome`, { wishStatus: "thanked" }), new FakeRes());
      assert.equal(stored(id).wish!.thankedAt, now);
      const bad = new FakeRes();
      await handle(req("POST", `/readings/${id}/outcome`, { wishStatus: "cast" }), bad);
      assert.equal(bad.code, 400);
    });

    it("keeps the ticked tasks, and leaves them alone for an app that sends none", async () => {
      giveCoins(5);
      const id = ((await cast()).payload as { readingId: string }).readingId;
      await read(id);
      const post = async (extra: object) => {
        const res = new FakeRes();
        await handle(req("POST", `/readings/${id}/outcome`, { wishStatus: "read", ...extra }), res);
        return res.code;
      };
      assert.equal(await post({}), 200);
      assert.equal("tasksDone" in stored(id).wish!, false);
      assert.equal(await post({ tasksDone: [2, 0, 2] }), 200);
      assert.deepEqual(stored(id).wish!.tasksDone, [0, 2]);
      assert.equal(await post({}), 200);
      assert.deepEqual(stored(id).wish!.tasksDone, [0, 2]);
      for (const bad of [[9], [-1], [1.5], ["1"], "0", null]) assert.equal(await post({ tasksDone: bad }), 400);
      assert.deepEqual(stored(id).wish!.tasksDone, [0, 2]);
      assert.equal(await post({ tasksDone: [] }), 200);
      assert.deepEqual(stored(id).wish!.tasksDone, []);
    });

    it("a free journal still lists wishes older than its days", async () => {
      giveCoins(5);
      const id = ((await cast()).payload as { readingId: string }).readingId;
      const d = new FakeRes();
      now += 60_000;
      await handle(req("POST", "/divine", { question: "เก่า" }), d);
      now += 20 * 86_400_000;
      const list = new FakeRes();
      await handle(req("GET", "/readings"), list);
      const readings = (list.payload as { readings: { id: string; wish: { status: string } | null }[] }).readings;
      assert.deepEqual(readings.map((r) => r.id), [id]);
      assert.equal(readings[0].wish!.status, "cast");
    });

    it("a free journal still syncs when the wish query fails (index building)", async () => {
      giveCoins(5);
      const d = new FakeRes();
      await handle(req("POST", "/divine", { question: "งานใหม่" }), d);
      store.listWishReadings = async () => {
        throw new Error("9 FAILED_PRECONDITION: The query requires an index");
      };
      const list = new FakeRes();
      await handle(req("GET", "/readings"), list);
      assert.equal(list.code, 200);
      const readings = (list.payload as { readings: { question: string }[] }).readings;
      assert.deepEqual(readings.map((r) => r.question), ["งานใหม่"]);
    });
  });
});
