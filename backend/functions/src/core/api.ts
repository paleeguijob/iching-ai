/**
 * HTTP API for the app, written against small interfaces so it runs under Cloud Functions in
 * production and against in-memory fakes in tests. src/index.ts wires the Firebase versions.
 *
 * Every request carries:  Authorization: Bearer <Firebase ID token>
 *                         X-Firebase-AppCheck: <App Check token>
 *                         X-Device-Id: <stable per-install id>   (hashed before storage)
 */
import { createHash } from "node:crypto";
import { campaignActive, DEFAULT_CAMPAIGN } from "./campaign";
import { Cast, castHexagram, Coin, LineValue, resolveLines } from "./cast";
import { cleanStream } from "./clean";
import { estimateCostThb, GeminiError, Usage } from "./gemini";
import { Scripture } from "./hexagrams";
import { Lang, requestLang } from "./lang";
import {
  buildFollowUpPrompt,
  buildReadingPrompt,
  sectionsAsPlainText,
  buildSiamSiPrompt,
  Category,
  FollowUpTurn,
  MAX_FOLLOW_UP_CHARS,
  parseCategory,
  Prompt,
  sanitizeQuestion,
  scriptureContext,
  siamsiContext,
} from "./prompt";
import { findStick, SiamSiSet } from "./siamsi";
import {
  bangkokDay,
  Charge,
  ChargeDecision,
  chargeReading,
  DeviceDoc,
  grantAdReward,
  isPremium,
  MAX_FREE_RESUMES,
  QuotaStatus,
  refundReading,
  retryAfterSeconds,
  resumeReading,
  RuntimeConfig,
  status,
  UserDoc,
} from "./quota";
import { checkSafety } from "./safety";
import { mergeStreaks, parseStreak, StreakDoc } from "./streak";
import { SummarySplitter } from "./summary";

// ---------- transport ----------

export interface HttpReq {
  method: string;
  path: string;
  body: unknown;
  query: Record<string, unknown>;
  get(header: string): string | undefined;
}

export interface HttpRes {
  status(code: number): HttpRes;
  json(body: unknown): void;
  setHeader(name: string, value: string): void;
  write(chunk: string): boolean;
  end(): void;
  flushHeaders?(): void;
  on(event: "close", cb: () => void): void;
  headersSent: boolean;
  writableEnded: boolean;
}

/** Feedback from Settings: at most this many characters, and this many messages per seeker per Bangkok day. */
const FEEDBACK_MAX_CHARS = 1000;
const FEEDBACK_PER_DAY = 5;

export class HttpError extends Error {
  constructor(readonly status: number, readonly code: string, message = code, readonly extra: Record<string, unknown> = {}) {
    super(message);
  }
}

// ---------- storage ----------

export interface StoredReading {
  id: string;
  question: string;
  category: Category | null;
  /** Set when this reading interprets the account's year hexagram. */
  yearOf: number | null;
  lines: LineValue[];
  coins: Coin[][];
  primaryId: number;
  relatingId: number | null;
  aiText: string | null;
  /** One line for the share card; missing on readings made before it existed. */
  shareSummary?: string | null;
  source: "ai" | "scripture";
  model: string | null;
  tokensIn: number;
  tokensOut: number;
  charge: Charge | null;
  /** The connection dropped mid-reading: [charge] was kept, and [resumes] free retries have been used. */
  interrupted: { charge: Charge; resumes: number } | null;
  followUps: (FollowUpTurn & { at: number })[];
  followUpCount: number;
  outcome: "yes" | "no" | "partly" | null;
  outcomeNote: string | null;
  createdAt: number;
  /** Set on a Siam Si reading, which has no cast (lines/coins empty, primaryId 0). */
  siamsi?: { set: string; stick: number } | null;
  /** Language the reading was made in; readings from before 2.0 have none and are Thai. */
  lang?: Lang;
}

/** The one hexagram an account keeps for a campaign year; cast once on the server, never recast. */
export interface YearHexagram {
  year: number;
  primaryId: number;
  lines: LineValue[];
  coins: Coin[][];
  castAt: number;
}

export interface QuotaTxResult<T> {
  user?: UserDoc;
  device?: DeviceDoc | null;
  result: T;
}

export interface Store {
  /** Reads users/{uid} and devices/{deviceHash} (when given) in one transaction and writes back what [fn] returns. */
  quotaTx<T>(uid: string, deviceHash: string | null, fn: (user: UserDoc, device: DeviceDoc | null) => QuotaTxResult<T>): Promise<T>;
  createReading(uid: string, reading: Omit<StoredReading, "id">): Promise<string>;
  getReading(uid: string, id: string): Promise<StoredReading | null>;
  updateReading(uid: string, id: string, patch: Partial<Omit<StoredReading, "id">>): Promise<void>;
  deleteReading(uid: string, id: string): Promise<void>;
  /** Atomically bumps followUpCount when below [limit]; returns false when the limit is reached. */
  reserveFollowUp(uid: string, id: string, limit: number): Promise<boolean>;
  releaseFollowUp(uid: string, id: string): Promise<void>;
  appendFollowUp(uid: string, id: string, turn: FollowUpTurn & { at: number }): Promise<void>;
  /** Newest first; only readings made at or after [since] (epoch ms) when it is given. */
  listReadings(uid: string, limit: number, since?: number): Promise<StoredReading[]>;
  addReport(report: { uid: string; readingId: string; reason: string; note: string; createdAt: number }): Promise<void>;
  /**
   * Saves [feedback] unless its sender already sent [limit] messages on Bangkok [day]; returns false then. The count
   * and the save happen in one transaction, so parallel sends cannot get past the limit.
   */
  addFeedbackWithinLimit(
    feedback: { uid: string; message: string; appVersion: string; platform: string; premium: boolean; createdAt: number },
    day: string,
    limit: number,
  ): Promise<boolean>;
  setPremiumUntil(uid: string, premiumUntil: number | null): Promise<void>;
  /** Adds coins once per transaction id, across all accounts; returns false if it was already granted. */
  grantCoins(uid: string, transactionId: string, coins: number): Promise<boolean>;
  /** Takes back a refunded pack (never below zero), once; a pack refunded before it was granted is never granted. */
  revokeCoins(uid: string, transactionId: string, coins: number): Promise<boolean>;
  /** Applies [fn] to the stored streak (empty when there is none) in one transaction; returns what was saved. */
  updateStreak(uid: string, fn: (stored: StreakDoc) => StreakDoc): Promise<StreakDoc>;
  /** Moves coins, readings and the streak from [fromUid] to [toUid], then deletes [fromUid]'s data. Safe to repeat. */
  mergeUser(fromUid: string, toUid: string): Promise<void>;
  deleteUser(uid: string): Promise<void>;
  getYearHexagram(uid: string, year: number): Promise<YearHexagram | null>;
  /** Keeps the first claim: returns the stored hexagram when there is one, else saves [candidate]. Also unlocks the cinnabar_gold theme, in the same transaction. */
  claimYearHexagram(uid: string, candidate: YearHexagram): Promise<YearHexagram>;
}

export interface Entitlements {
  premiumUntil: number | null;
  /** Consumable coin purchases, by store transaction id. */
  coinPurchases: { transactionId: string; productId: string }[];
}

export interface Deps {
  verifyIdToken(token: string): Promise<{ uid: string }>;
  verifyAppCheck(token: string): Promise<void>;
  store: Store;
  scripture: Scripture;
  /** Siam Si sets by id (data/siamsi/). */
  siamsi: Map<string, SiamSiSet>;
  config(): Promise<RuntimeConfig>;
  streamModel(prompt: Prompt, model: string, signal: AbortSignal): AsyncGenerator<string, Usage>;
  /** RevenueCat lookup; null when RevenueCat is not configured. */
  fetchEntitlements: ((uid: string) => Promise<Entitlements>) | null;
  deleteAuthUser(uid: string): Promise<void>;
  /** Whether the login is still anonymous; null when it no longer exists. */
  isAnonymousUser(uid: string): Promise<boolean | null>;
  deletePurchaser: ((uid: string) => Promise<void>) | null;
  now(): number;
  log: { info(msg: string, data?: object): void; warn(msg: string, data?: object): void; error(msg: string, data?: object): void };
  /** Skip App Check (emulator only). */
  skipAppCheck?: boolean;
}

export const COINS_PER_PACK: Record<string, number> = { iching_coins_10: 10 };

// ---------- helpers ----------

const hashDevice = (raw: string | undefined): string | null => {
  const id = raw?.trim();
  if (!id || id.length < 8 || id.length > 200) return null;
  return createHash("sha256").update(`iching-device:${id}`).digest("hex").slice(0, 40);
};

class Sse {
  private closed = false;
  constructor(private readonly res: HttpRes) {
    res.status(200);
    res.setHeader("Content-Type", "text/event-stream; charset=utf-8");
    res.setHeader("Cache-Control", "no-cache, no-transform");
    res.setHeader("X-Accel-Buffering", "no");
    res.flushHeaders?.();
    res.on("close", () => (this.closed = true));
  }
  get isClosed() {
    return this.closed || this.res.writableEnded;
  }
  send(event: string, data: unknown) {
    if (!this.isClosed) this.res.write(`event: ${event}\ndata: ${JSON.stringify(data)}\n\n`);
  }
  end() {
    if (!this.res.writableEnded) this.res.end();
  }
}

const body = (req: HttpReq): Record<string, unknown> =>
  req.body && typeof req.body === "object" ? (req.body as Record<string, unknown>) : {};

function castFromStored(scripture: Scripture, r: StoredReading): Cast {
  return resolveLines(scripture, r.lines, r.coins);
}

const castEvent = (readingId: string, cast: Cast, question: string) => ({
  readingId,
  question,
  lines: cast.lines,
  coins: cast.coins,
  primaryId: cast.primary.id,
  relatingId: cast.relating?.id ?? null,
});

// ---------- the API ----------

export function createApi(deps: Deps) {
  async function authenticate(req: HttpReq, cfg: RuntimeConfig): Promise<string> {
    const auth = req.get("authorization") ?? "";
    const token = auth.startsWith("Bearer ") ? auth.slice(7).trim() : "";
    if (!token) throw new HttpError(401, "unauthenticated");
    if (cfg.enforceAppCheck && !deps.skipAppCheck) {
      const appCheck = req.get("x-firebase-appcheck");
      if (!appCheck) throw new HttpError(401, "app_check_missing");
      await deps.verifyAppCheck(appCheck).catch(() => {
        throw new HttpError(401, "app_check_invalid");
      });
    }
    try {
      return (await deps.verifyIdToken(token)).uid;
    } catch {
      throw new HttpError(401, "unauthenticated");
    }
  }

  /** The status poster follows the language of the request (X-App-Lang), never the language of a stored reading. */
  const readStatus = (req: HttpReq, uid: string, deviceHash: string | null, cfg: RuntimeConfig): Promise<QuotaStatus> => {
    const lang = requestLang(req.get("x-app-lang"), cfg);
    return deps.store.quotaTx(uid, deviceHash, (user, device) => ({ result: status(user, device, cfg, deps.now(), lang) }));
  };

  /**
   * Streams an AI reading for an existing cast, charging quota first and refunding on failure.
   * [lang] is the language [prompt] was built in; it sets the share summary's length limit.
   */
  async function interpret(
    req: HttpReq,
    sse: Sse,
    uid: string,
    deviceHash: string | null,
    cfg: RuntimeConfig,
    reading: StoredReading,
    prompt: Prompt,
    lang: Lang,
  ) {
    const resuming = reading.interrupted && reading.interrupted.resumes < MAX_FREE_RESUMES ? reading.interrupted : null;
    const decision = await deps.store.quotaTx<ChargeDecision>(uid, deviceHash, (user, device) => {
      const d = resuming ? resumeReading(user, resuming.charge, cfg, deps.now()) : chargeReading(user, device, cfg, deps.now());
      return d.ok ? { user: d.user, device: d.device, result: d } : { result: d };
    });
    if (!decision.ok) {
      sse.send("limited", {
        reason: decision.reason,
        retryAfterSeconds: decision.retryAfterSeconds ?? null,
        status: await readStatus(req, uid, deviceHash, cfg),
      });
      return;
    }

    // Marked as interrupted before the model starts: a retry that arrives while this stream still runs
    // (the drop not noticed yet) resumes on this charge instead of paying again. Cleared on success or refund.
    const inFlight = { charge: decision.charge, resumes: resuming ? resuming.resumes + 1 : 0 };
    await deps.store.updateReading(uid, reading.id, { interrupted: inFlight });

    const abort = new AbortController();
    const watcher = setInterval(() => sse.isClosed && abort.abort(), 500);
    let text = "";
    const show = (visible: string) => {
      if (!visible) return;
      text += visible;
      sse.send("delta", { text: visible });
    };
    try {
      const stream = cleanStream(deps.streamModel(prompt, decision.model, abort.signal));
      const splitter = new SummarySplitter(lang);
      let step = await stream.next();
      while (!step.done) {
        show(splitter.push(step.value));
        step = await stream.next();
      }
      const usage = step.value;
      const end = splitter.finish();
      show(end.text);
      await deps.store.updateReading(uid, reading.id, {
        aiText: text.trim(),
        shareSummary: end.summary,
        source: "ai",
        model: decision.model,
        tokensIn: usage.tokensIn,
        tokensOut: usage.tokensOut,
        charge: decision.charge,
        interrupted: null,
      });
      deps.log.info("reading_cost", {
        uid,
        model: decision.model,
        charge: decision.charge,
        tokensIn: usage.tokensIn,
        tokensOut: usage.tokensOut,
        costThb: Number(estimateCostThb(decision.model, usage).toFixed(4)),
      });
      sse.send("done", { model: decision.model, shareSummary: end.summary, status: await readStatus(req, uid, deviceHash, cfg) });
    } catch (e) {
      // The connection dropped after some words: keep the charge, since they saw part of it, but
      // not the fragment, which the app discards. A retry regenerates the whole reading for free.
      if (sse.isClosed && text.trim().length > 0) {
        return; // [inFlight] stays: the next retry is free.
      }
      await deps.store.quotaTx(uid, deviceHash, (user, device) => {
        const back = refundReading(user, device, decision.charge);
        return { user: back.user, device: back.device, result: null };
      });
      await deps.store.updateReading(uid, reading.id, { interrupted: null });
      const code = e instanceof GeminiError ? e.code : "internal";
      deps.log.warn("reading_failed", { uid, code, detail: (e as Error).message });
      sse.send("error", { code, refunded: true });
    } finally {
      clearInterval(watcher);
    }
  }

  async function divine(req: HttpReq, res: HttpRes, uid: string, deviceHash: string | null, cfg: RuntimeConfig) {
    const b = body(req);
    let lang = requestLang(req.get("x-app-lang"), cfg);
    const existingId = typeof b.readingId === "string" ? b.readingId : null;
    let reading: StoredReading;
    let cast: Cast;

    if (existingId) {
      const found = await deps.store.getReading(uid, existingId);
      if (!found) throw new HttpError(404, "reading_not_found");
      if (found.siamsi) throw new HttpError(409, "wrong_method");
      reading = found;
      lang = found.lang ?? "th";
      cast = castFromStored(deps.scripture.forLang(lang), found);
    } else {
      const question = sanitizeQuestion(b.question);
      // No reading yet: the reply is in the language asked for; both languages' phrases are checked.
      const safety = checkSafety(question, lang);
      if (safety.kind === "crisis") {
        const sse = new Sse(res);
        deps.log.info("safety_redirect", { uid, topic: safety.topic });
        sse.send("safety", { topic: safety.topic, message: safety.message });
        sse.end();
        return;
      }
      let yearOf: number | null = null;
      if (b.mode === "year") {
        const year = await deps.store.getYearHexagram(uid, cfg.campaign?.year ?? DEFAULT_CAMPAIGN.year);
        if (!year) throw new HttpError(409, "no_year_hexagram");
        cast = resolveLines(deps.scripture.forLang(lang), year.lines, year.coins);
        yearOf = year.year;
      } else {
        cast = castHexagram(deps.scripture.forLang(lang));
      }
      const data: Omit<StoredReading, "id"> = {
        question,
        category: yearOf !== null ? "newyear" : parseCategory(b.category),
        yearOf,
        lines: cast.lines,
        coins: cast.coins,
        primaryId: cast.primary.id,
        relatingId: cast.relating?.id ?? null,
        aiText: null,
        source: "scripture",
        model: null,
        tokensIn: 0,
        tokensOut: 0,
        charge: null,
        interrupted: null,
        followUps: [],
        followUpCount: 0,
        outcome: null,
        outcomeNote: null,
        createdAt: deps.now(),
        lang: cast.primary.lang ?? "th", // the language actually served, Thai when the English scripture is incomplete
      };
      reading = { id: await deps.store.createReading(uid, data), ...data };
    }

    const sse = new Sse(res);
    sse.send("cast", castEvent(reading.id, cast, reading.question));
    if (reading.aiText) {
      // Already interpreted (e.g. the app retried after a dropped connection): replay, never re-charge.
      sse.send("delta", { text: reading.aiText });
      sse.send("done", { model: reading.model, shareSummary: reading.shareSummary ?? null, status: await readStatus(req, uid, deviceHash, cfg) });
    } else {
      const served = cast.primary.lang ?? "th"; // the language of the scripture in the prompt
      const prompt = buildReadingPrompt(
        reading.question,
        cast,
        reading.category,
        reading.yearOf != null
          ? served === "en"
            ? (cfg.campaign ?? DEFAULT_CAMPAIGN).yearContextEn // none → English prompts leave it out, never Thai
            : (cfg.campaign?.yearContext ?? DEFAULT_CAMPAIGN.yearContext)
          : undefined,
        b.format === "cards",
        served,
      );
      await interpret(req, sse, uid, deviceHash, cfg, reading, prompt, served);
    }
    sse.end();
  }

  /** The hermit's interpretation of a Siam Si slip the app drew; the slip text always comes from the server's own file. */
  async function siamsiInterpret(req: HttpReq, res: HttpRes, uid: string, deviceHash: string | null, cfg: RuntimeConfig) {
    if (!cfg.siamsiEnabled) throw new HttpError(503, "siamsi_disabled");
    if (!cfg.aiEnabled) throw new HttpError(503, "ai_disabled");
    const b = body(req);
    const requested = requestLang(req.get("x-app-lang"), cfg);
    const existingId = typeof b.readingId === "string" ? b.readingId : null;
    let reading: StoredReading;

    if (existingId) {
      const found = await deps.store.getReading(uid, existingId);
      if (!found || !found.siamsi) throw new HttpError(404, "reading_not_found");
      reading = found;
    } else {
      const setId = typeof b.set === "string" ? b.set : "";
      const stick = typeof b.stick === "number" && Number.isInteger(b.stick) ? b.stick : -1;
      const served = cfg.siamsiSets.some((r) => r.id === setId) ? findStick(deps.siamsi, setId, stick, requested) : null;
      if (!served) throw new HttpError(400, "bad_stick");
      const question = sanitizeQuestion(b.question);
      const safety = checkSafety(question, requested);
      if (safety.kind === "crisis") {
        const sse = new Sse(res);
        deps.log.info("safety_redirect", { uid, topic: safety.topic });
        sse.send("safety", { topic: safety.topic, message: safety.message });
        sse.end();
        return;
      }
      const data: Omit<StoredReading, "id"> = {
        question,
        category: parseCategory(b.category),
        yearOf: null,
        lines: [],
        coins: [],
        primaryId: 0,
        relatingId: null,
        aiText: null,
        source: "scripture",
        model: null,
        tokensIn: 0,
        tokensOut: 0,
        charge: null,
        interrupted: null,
        followUps: [],
        followUpCount: 0,
        outcome: null,
        outcomeNote: null,
        createdAt: deps.now(),
        siamsi: { set: setId, stick },
        lang: served.lang, // the language actually served, Thai when the set has no complete English file
      };
      reading = { id: await deps.store.createReading(uid, data), ...data };
    }

    const sse = new Sse(res);
    sse.send("reading", { readingId: reading.id });
    if (reading.aiText) {
      sse.send("delta", { text: reading.aiText });
      sse.send("done", { model: reading.model, shareSummary: reading.shareSummary ?? null, status: await readStatus(req, uid, deviceHash, cfg) });
    } else {
      const slip = findStick(deps.siamsi, reading.siamsi!.set, reading.siamsi!.stick, reading.lang ?? "th");
      if (!slip) throw new HttpError(404, "reading_not_found");
      const prompt = buildSiamSiPrompt(reading.question, slip.set, slip.stick, reading.category, slip.lang);
      await interpret(req, sse, uid, deviceHash, cfg, reading, prompt, slip.lang);
    }
    sse.end();
  }

  async function followUp(req: HttpReq, res: HttpRes, uid: string, deviceHash: string | null, cfg: RuntimeConfig) {
    const b = body(req);
    const id = typeof b.readingId === "string" ? b.readingId : "";
    const message = sanitizeQuestion(b.message, MAX_FOLLOW_UP_CHARS);
    if (!id || !message) throw new HttpError(400, "bad_request");
    const st = await readStatus(req, uid, deviceHash, cfg);
    if (!st.premium) throw new HttpError(403, "premium_required");
    if (!cfg.aiEnabled) throw new HttpError(503, "ai_disabled");
    const reading = await deps.store.getReading(uid, id);
    if (!reading || !reading.aiText) throw new HttpError(404, "reading_not_found");

    const sse = new Sse(res);
    const safety = checkSafety(message, requestLang(req.get("x-app-lang"), cfg));
    if (safety.kind === "crisis") {
      sse.send("safety", { topic: safety.topic, message: safety.message });
      sse.end();
      return;
    }
    if (!(await deps.store.reserveFollowUp(uid, id, cfg.followUpsPerReading))) {
      sse.send("limited", { reason: "follow_up_limit", retryAfterSeconds: null, status: st });
      sse.end();
      return;
    }
    const model = cfg.forceModel ?? cfg.freeModel;
    const context = followUpContext(reading);
    const prompt = buildFollowUpPrompt(reading.question, context.text, reading.aiText, reading.followUps, message, context.lang);
    const abort = new AbortController();
    const watcher = setInterval(() => sse.isClosed && abort.abort(), 500);
    let text = "";
    try {
      const stream = cleanStream(deps.streamModel(prompt, model, abort.signal));
      let step = await stream.next();
      while (!step.done) {
        text += step.value;
        sse.send("delta", { text: step.value });
        step = await stream.next();
      }
      await deps.store.appendFollowUp(uid, id, { q: message, a: text.trim(), at: deps.now() });
      deps.log.info("follow_up_cost", {
        uid,
        model,
        tokensIn: step.value.tokensIn,
        tokensOut: step.value.tokensOut,
        costThb: Number(estimateCostThb(model, step.value).toFixed(4)),
      });
      sse.send("done", { model, remaining: Math.max(0, cfg.followUpsPerReading - reading.followUpCount - 1) });
    } catch (e) {
      if (sse.isClosed && text.trim()) {
        await deps.store.appendFollowUp(uid, id, { q: message, a: text.trim(), at: deps.now() });
      } else {
        await deps.store.releaseFollowUp(uid, id);
        sse.send("error", { code: e instanceof GeminiError ? e.code : "internal", refunded: true });
      }
    } finally {
      clearInterval(watcher);
    }
    sse.end();
  }

  async function syncPurchases(uid: string) {
    if (!deps.fetchEntitlements) throw new HttpError(503, "purchases_not_configured");
    const ent = await deps.fetchEntitlements(uid);
    await deps.store.setPremiumUntil(uid, ent.premiumUntil);
    for (const p of ent.coinPurchases) {
      const coins = COINS_PER_PACK[p.productId];
      if (coins) await deps.store.grantCoins(uid, p.transactionId, coins);
    }
  }

  /**
   * A passed expiry may only mean the renewal webhook has not arrived, so ask the store before
   * treating the seeker as lapsed. A real lapse clears premiumUntil, which stops further asking.
   */
  async function refreshLapsedPremium(uid: string) {
    if (!deps.fetchEntitlements) return;
    const until = await deps.store.quotaTx(uid, null, (user) => ({ result: user.premiumUntil }));
    if (until === null || until > deps.now()) return;
    await syncPurchases(uid).catch((e) => deps.log.warn("premium_refresh_failed", { uid, detail: String(e) }));
  }

  /** Already gone counts as done: the app may be retrying after the first answer was lost. */
  async function deleteLogin(uid: string) {
    await deps.deleteAuthUser(uid).catch((e) => {
      if ((e as { code?: string })?.code !== "auth/user-not-found") throw e;
    });
  }

  const deletePurchaserQuietly = async (uid: string) => {
    if (deps.deletePurchaser) await deps.deletePurchaser(uid).catch((e) => deps.log.warn("revenuecat_delete_failed", { uid, e: String(e) }));
  };

  /**
   * Signing into an existing account from a fresh install leaves the install's anonymous account
   * behind. Holding its ID token proves it is the caller's, and only anonymous accounts can be
   * absorbed, so a leaked token of a real account cannot be used to empty it.
   */
  async function mergeAnonymousAccount(uid: string, fromIdToken: string) {
    const from = await deps.verifyIdToken(fromIdToken).catch(() => {
      throw new HttpError(403, "merge_refused");
    });
    if (from.uid === uid) throw new HttpError(400, "bad_request");
    const anonymous = await deps.isAnonymousUser(from.uid);
    if (anonymous === false) throw new HttpError(403, "merge_refused");
    if (anonymous === null) return;
    await deps.store.mergeUser(from.uid, uid);
    await deletePurchaserQuietly(from.uid);
    await deleteLogin(from.uid);
    deps.log.info("account_merged", { from: from.uid, to: uid });
  }

  /** The context in the reading's language, and that language: Thai if the English text has since gone missing. */
  function followUpContext(reading: StoredReading): { text: string; lang: Lang } {
    // A reading keeps the language it was made in, whatever the header or config say now.
    const lang = reading.lang ?? "th";
    if (!reading.siamsi) {
      const cast = castFromStored(deps.scripture.forLang(lang), reading);
      const served = cast.primary.lang ?? "th";
      return { text: scriptureContext(cast, served), lang: served };
    }
    const slip = findStick(deps.siamsi, reading.siamsi.set, reading.siamsi.stick, lang);
    if (!slip) throw new HttpError(404, "reading_not_found");
    return { text: siamsiContext(slip.set, slip.stick, slip.lang), lang: slip.lang };
  }

  const toClientReading = (r: StoredReading) => ({
    id: r.id,
    question: r.question,
    category: r.category,
    yearOf: r.yearOf,
    lines: r.lines,
    primaryId: r.primaryId,
    relatingId: r.relatingId,
    aiText: r.aiText,
    source: r.source,
    followUps: r.followUps,
    outcome: r.outcome,
    outcomeNote: r.outcomeNote,
    createdAt: r.createdAt,
    siamsi: r.siamsi ?? null,
    lang: r.lang ?? "th",
  });

  /** The year hexagram stays viewable after the campaign; only a new cast needs it to be active. */
  async function castYearHexagram(uid: string, cfg: RuntimeConfig): Promise<YearHexagram> {
    const year = cfg.campaign?.year ?? DEFAULT_CAMPAIGN.year;
    const existing = await deps.store.getYearHexagram(uid, year);
    if (existing) return existing;
    if (!campaignActive(cfg.campaign, deps.now())) throw new HttpError(409, "campaign_inactive");
    const wait = await deps.store.quotaTx<number | null>(uid, null, (user) => ({ result: retryAfterSeconds(user, cfg, deps.now()) }));
    if (wait !== null) throw new HttpError(429, "rate_limited", "rate_limited", { retryAfterSeconds: wait });
    const cast = castHexagram(deps.scripture);
    return deps.store.claimYearHexagram(uid, { year, primaryId: cast.primary.id, lines: cast.lines, coins: cast.coins, castAt: deps.now() });
  }

  /** Single entry point: routes by method + path. */
  return async function handle(req: HttpReq, res: HttpRes): Promise<void> {
    try {
      const cfg = await deps.config();
      const uid = await authenticate(req, cfg);
      const deviceHash = hashDevice(req.get("x-device-id"));
      const route = `${req.method.toUpperCase()} ${req.path.replace(/\/+$/, "") || "/"}`;
      const b = body(req);

      if (route !== "POST /purchases/sync" && route !== "DELETE /account") await refreshLapsedPremium(uid);

      if (route === "POST /divine") return await divine(req, res, uid, deviceHash, cfg);
      if (route === "POST /follow-up") return await followUp(req, res, uid, deviceHash, cfg);
      if (route === "POST /siamsi/interpret") return await siamsiInterpret(req, res, uid, deviceHash, cfg);

      if (route === "GET /status") {
        res.status(200).json(await readStatus(req, uid, deviceHash, cfg));
        return;
      }
      if (route === "POST /ad-reward") {
        const granted = await deps.store.quotaTx<{ granted: boolean; reason?: string }>(uid, deviceHash, (user, device) => {
          const g = grantAdReward(user, device, cfg, deps.now());
          return g.ok ? { user: g.user, device: g.device, result: { granted: true as const } } : { result: { granted: false as const, reason: g.reason } };
        });
        res.status(200).json({ ...granted, status: await readStatus(req, uid, deviceHash, cfg) });
        return;
      }
      if (route === "POST /report") {
        const readingId = typeof b.readingId === "string" ? b.readingId : "";
        const reason = typeof b.reason === "string" ? b.reason.slice(0, 40) : "other";
        const note = typeof b.note === "string" ? b.note.slice(0, 500) : "";
        if (!readingId) throw new HttpError(400, "bad_request");
        await deps.store.addReport({ uid, readingId, reason, note, createdAt: deps.now() });
        res.status(200).json({ ok: true });
        return;
      }
      if (route === "POST /feedback") {
        const message = typeof b.message === "string" ? b.message.trim().slice(0, FEEDBACK_MAX_CHARS) : "";
        if (!message) throw new HttpError(400, "bad_request");
        const now = deps.now();
        const appVersion = typeof b.appVersion === "string" ? b.appVersion.slice(0, 20) : "";
        const platform = typeof b.platform === "string" ? b.platform.slice(0, 20) : "";
        const premium = await deps.store.quotaTx(uid, null, (user) => ({ result: isPremium(user, now) }));
        const saved = await deps.store.addFeedbackWithinLimit({ uid, message, appVersion, platform, premium, createdAt: now }, bangkokDay(now), FEEDBACK_PER_DAY);
        if (!saved) throw new HttpError(429, "feedback_limit");
        res.status(200).json({ ok: true });
        return;
      }
      if (route === "GET /readings") {
        // Free accounts get back the days their journal shows; Premium gets everything.
        const st = await readStatus(req, uid, deviceHash, cfg);
        const since = st.journalDays == null ? undefined : deps.now() - st.journalDays * 86_400_000;
        const limit = Math.min(500, Math.max(1, Number(req.query.limit) || 200));
        // Apps from before reading cards would show the markers as text; they get plain labelled lines instead.
        const cards = req.query.format === "cards";
        const readings = (await deps.store.listReadings(uid, limit, since)).map(toClientReading);
        res.status(200).json({
          readings: cards ? readings : readings.map((r) => ({ ...r, aiText: r.aiText && sectionsAsPlainText(r.aiText, r.lang) })),
        });
        return;
      }
      const outcome = route.match(/^POST \/readings\/([A-Za-z0-9_-]{1,64})\/outcome$/);
      if (outcome) {
        const value = b.outcome;
        if (value !== null && value !== "yes" && value !== "no" && value !== "partly") throw new HttpError(400, "bad_request");
        if (!(await deps.store.getReading(uid, outcome[1]))) throw new HttpError(404, "reading_not_found");
        await deps.store.updateReading(uid, outcome[1], {
          outcome: value,
          outcomeNote: typeof b.note === "string" ? b.note.slice(0, 2000) : null,
        });
        res.status(200).json({ ok: true });
        return;
      }
      const removed = route.match(/^DELETE \/readings\/([A-Za-z0-9_-]{1,64})$/);
      if (removed) {
        await deps.store.deleteReading(uid, removed[1]);
        res.status(200).json({ ok: true });
        return;
      }
      if (route === "POST /streak") {
        // The app sends what it has; both sides then keep the merge, so a reinstall gets it back.
        const sent = parseStreak(b, deps.now());
        if (!sent) throw new HttpError(400, "bad_request");
        res.status(200).json({ streak: await deps.store.updateStreak(uid, (stored) => mergeStreaks(stored, sent)) });
        return;
      }
      if (route === "POST /purchases/sync") {
        await syncPurchases(uid);
        res.status(200).json(await readStatus(req, uid, deviceHash, cfg));
        return;
      }
      if (route === "GET /year-hexagram") {
        const found = await deps.store.getYearHexagram(uid, cfg.campaign?.year ?? DEFAULT_CAMPAIGN.year);
        if (!found) throw new HttpError(404, "year_hexagram_not_found");
        res.status(200).json(found);
        return;
      }
      if (route === "POST /year-hexagram") {
        res.status(200).json(await castYearHexagram(uid, cfg));
        return;
      }
      if (route === "POST /account/merge") {
        if (typeof b.fromIdToken !== "string" || !b.fromIdToken) throw new HttpError(400, "bad_request");
        await mergeAnonymousAccount(uid, b.fromIdToken);
        res.status(200).json(await readStatus(req, uid, deviceHash, cfg));
        return;
      }
      if (route === "DELETE /account") {
        await deps.store.deleteUser(uid);
        await deletePurchaserQuietly(uid);
        await deleteLogin(uid);
        deps.log.info("account_deleted", { uid });
        res.status(200).json({ ok: true });
        return;
      }
      throw new HttpError(404, "not_found");
    } catch (e) {
      const err = e instanceof HttpError ? e : new HttpError(500, "internal");
      if (!(e instanceof HttpError)) deps.log.error("api_error", { detail: (e as Error)?.message, stack: (e as Error)?.stack });
      if (err.status === 401) deps.log.warn("request_rejected", { code: err.code, path: req.path });
      if (!res.headersSent) res.status(err.status).json({ error: err.code, ...err.extra });
      else if (!res.writableEnded) {
        res.write(`event: error\ndata: ${JSON.stringify({ code: err.code })}\n\n`);
        res.end();
      }
    }
  };
}

// ---------- RevenueCat ----------

export interface RevenueCatEvent {
  type?: string;
  app_user_id?: string;
  original_app_user_id?: string;
  aliases?: string[];
  transferred_from?: string[];
  transferred_to?: string[];
  product_id?: string;
  transaction_id?: string;
}

/** Firebase uids the webhook event refers to (RevenueCat anonymous ids are skipped). */
export function uidsFromEvent(event: RevenueCatEvent): string[] {
  const ids = new Set<string>();
  const add = (id?: string) => id && !id.startsWith("$RCAnonymousID") && ids.add(id);
  add(event.app_user_id);
  add(event.original_app_user_id);
  (event.aliases ?? []).forEach(add);
  (event.transferred_from ?? []).forEach(add);
  (event.transferred_to ?? []).forEach(add);
  return [...ids];
}

/**
 * Webhook: RevenueCat's own advice is to re-read the subscriber on every event rather than
 * interpreting each event type, so ordering and retries cannot leave a wrong state. The exception
 * is a refunded coin pack: coins are our own ledger, so only this event can take them back.
 */
export function createRevenueCatWebhook(deps: Pick<Deps, "store" | "fetchEntitlements" | "log">, authSecret: () => string) {
  return async function handle(req: HttpReq, res: HttpRes): Promise<void> {
    const expected = authSecret();
    if (!expected || req.get("authorization") !== `Bearer ${expected}`) {
      res.status(401).json({ error: "unauthorized" });
      return;
    }
    const event = (body(req).event ?? {}) as RevenueCatEvent;
    if (event.type === "TEST" || !deps.fetchEntitlements) {
      res.status(200).json({ ok: true });
      return;
    }
    try {
      const refundedCoins = event.type === "CANCELLATION" && event.product_id ? COINS_PER_PACK[event.product_id] : undefined;
      const holder = uidsFromEvent(event)[0];
      if (refundedCoins && event.transaction_id && holder) await deps.store.revokeCoins(holder, event.transaction_id, refundedCoins);
      for (const uid of uidsFromEvent(event)) {
        const ent = await deps.fetchEntitlements(uid);
        await deps.store.setPremiumUntil(uid, ent.premiumUntil);
        for (const p of ent.coinPurchases) {
          const coins = COINS_PER_PACK[p.productId];
          if (coins) await deps.store.grantCoins(uid, p.transactionId, coins);
        }
      }
      deps.log.info("revenuecat_event", { type: event.type, uids: uidsFromEvent(event) });
      res.status(200).json({ ok: true });
    } catch (e) {
      deps.log.error("revenuecat_webhook_failed", { detail: (e as Error).message });
      // Non-2xx makes RevenueCat retry later.
      res.status(500).json({ error: "retry" });
    }
  };
}

interface RcSubscriber {
  subscriber?: {
    entitlements?: Record<string, { expires_date?: string | null }>;
    non_subscriptions?: Record<string, { id?: string; store_transaction_id?: string }[]>;
  };
}

export const PREMIUM_ENTITLEMENT = "iching_premium";
const FOREVER = Date.UTC(2100, 0, 1);

export function parseEntitlements(json: RcSubscriber, now: number): Entitlements {
  const premium = json.subscriber?.entitlements?.[PREMIUM_ENTITLEMENT];
  let premiumUntil: number | null = null;
  if (premium) {
    premiumUntil = premium.expires_date ? Date.parse(premium.expires_date) : FOREVER;
    if (!Number.isFinite(premiumUntil) || premiumUntil <= now) premiumUntil = null;
  }
  const coinPurchases: Entitlements["coinPurchases"] = [];
  for (const [productId, list] of Object.entries(json.subscriber?.non_subscriptions ?? {})) {
    for (const p of list) {
      const transactionId = p.store_transaction_id || p.id;
      if (transactionId) coinPurchases.push({ transactionId, productId });
    }
  }
  return { premiumUntil, coinPurchases };
}

/** GET https://api.revenuecat.com/v1/subscribers/{uid} with the secret API key. */
export function revenueCatClient(apiKey: () => string, now: () => number, fetchImpl: typeof fetch = fetch) {
  const headers = () => ({ Authorization: `Bearer ${apiKey()}`, "Content-Type": "application/json" });
  return {
    async fetchEntitlements(uid: string): Promise<Entitlements> {
      const r = await fetchImpl(`https://api.revenuecat.com/v1/subscribers/${encodeURIComponent(uid)}`, { headers: headers() });
      if (!r.ok) throw new Error(`RevenueCat HTTP ${r.status}`);
      return parseEntitlements((await r.json()) as RcSubscriber, now());
    },
    async deleteSubscriber(uid: string): Promise<void> {
      const r = await fetchImpl(`https://api.revenuecat.com/v1/subscribers/${encodeURIComponent(uid)}`, { method: "DELETE", headers: headers() });
      if (!r.ok && r.status !== 404) throw new Error(`RevenueCat HTTP ${r.status}`);
    },
  };
}

