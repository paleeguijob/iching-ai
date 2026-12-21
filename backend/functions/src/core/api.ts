import { randomUUID } from "node:crypto";
/**
 * HTTP API for the app, written against small interfaces so it runs under Cloud Functions in
 * production and against in-memory fakes in tests. src/index.ts wires the Firebase versions.
 *
 * Every request carries:  Authorization: Bearer <Firebase ID token>
 *                         X-Firebase-AppCheck: <App Check token>
 *                         X-Device-Id: <stable per-install id>   (hashed before storage)
 */
import { campaignActive, DEFAULT_CAMPAIGN } from "./campaign";
import { Cast, castHexagram, resolveLines } from "./cast";
import { cleanStream } from "./clean";
import { estimateCostThb, GeminiError } from "./gemini";
import { Lang, requestLang } from "./lang";
import {
  buildFollowUpPrompt,
  buildReadingPrompt,
  sectionsAsPlainText,
  buildSiamSiPrompt,
  buildWishPrompt,
  MAX_FOLLOW_UP_CHARS,
  parseCategory,
  Prompt,
  sanitizeQuestion,
  scriptureContext,
  siamsiContext,
} from "./prompt";
import { findStick } from "./siamsi";
import {
  bangkokDay,
  Charge,
  ChargeDecision,
  chargeReading,
  chargeWish,
  festivalActive,
  grantAdReward,
  isPremium,
  MAX_FREE_RESUMES,
  QuotaStatus,
  refundReading,
  refundWish,
  retryAfterSeconds,
  resumeReading,
  RuntimeConfig,
  status,
} from "./quota";
import { checkSafety } from "./safety";
import { mergeStreaks, parseStreak } from "./streak";
import { SummarySplitter } from "./summary";
import { HttpReq, HttpRes, HttpError, StoredReading, YearHexagram, Deps, COINS_PER_PACK, WishCategory, WishVow } from "./contracts";
import { hashDevice, Sse, body, castFromStored, castEvent } from "./http";

export * from "./contracts";
export { createRevenueCatWebhook, parseEntitlements, revenueCatClient, uidsFromEvent } from "./revenuecat";
export type { RevenueCatEvent } from "./revenuecat";

const FEEDBACK_MAX_CHARS = 1000;
const WISH_CATEGORIES: WishCategory[] = ["work", "money", "love", "health", "family", "study"];
const WISH_VOWS: WishVow[] = ["merit", "release", "oranges", "help", "other"];
const MAX_VOW_CHARS = 60;
/** A wish cast may still be read (paid for) within this long. */
const WISH_PAY_WINDOW_MS = 7 * 86_400_000;
const FEEDBACK_PER_DAY = 5;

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
    // A wish reading keeps a list of charges and is read through wishRead instead.
    const kept = reading.interrupted;
    const resuming = kept && !Array.isArray(kept.charge) && kept.resumes < MAX_FREE_RESUMES ? { charge: kept.charge, resumes: kept.resumes } : null;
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
    await streamCharged(req, sse, uid, deviceHash, cfg, reading, prompt, lang, decision, resuming ? resuming.resumes + 1 : 0, async () => {
      await deps.store.quotaTx(uid, deviceHash, (user, device) => {
        const back = refundReading(user, device, decision.charge);
        return { user: back.user, device: back.device, result: null };
      });
    });
  }

  /**
   * Streams a reading that is already paid for: [refund] gives the charge back when the model fails, and
   * [onDone] adds fields to the finished reading.
   */
  async function streamCharged(
    req: HttpReq,
    sse: Sse,
    uid: string,
    deviceHash: string | null,
    cfg: RuntimeConfig,
    reading: StoredReading,
    prompt: Prompt,
    lang: Lang,
    decision: { charge: Charge | Charge[]; model: string },
    resumes: number,
    refund: () => Promise<void>,
    onDone: () => Partial<StoredReading> = () => ({}),
  ) {
    // Marked as interrupted before the model starts: a retry that arrives while this stream still runs
    // (the drop not noticed yet) resumes on this charge instead of paying again. Cleared on success or refund.
    // [stream] names this stream: only the one still holding the charge may give it back (see releaseInterrupted).
    const inFlight = { charge: decision.charge, resumes, stream: randomUUID() };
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
        ...onDone(),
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
      // Another stream took over this charge (or finished the reading): it settles the charge, not this one.
      if (await deps.store.releaseInterrupted(uid, reading.id, inFlight.stream)) await refund();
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
      // A wish is read only through /wish/read, at its own price.
      if (found.siamsi || found.wish) throw new HttpError(409, "wrong_method");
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

  async function wishCast(req: HttpReq, res: HttpRes, uid: string, cfg: RuntimeConfig) {
    if (!cfg.wishEnabled) throw new HttpError(503, "wish_disabled");
    const b = body(req);
    if (typeof b.category !== "string" || !WISH_CATEGORIES.includes(b.category as WishCategory)) throw new HttpError(400, "bad_request");
    const vow = typeof b.vow === "string" && WISH_VOWS.includes(b.vow as WishVow) ? (b.vow as WishVow) : null;
    const vowText = vow === "other" && typeof b.vowText === "string" ? b.vowText.trim().slice(0, MAX_VOW_CHARS) || null : null;
    const wish = sanitizeQuestion(b.wish);
    const safety = checkSafety(`${wish} ${vowText ?? ""}`, "th");
    if (safety.kind === "crisis") {
      deps.log.info("safety_redirect", { uid, topic: safety.topic });
      res.status(200).json({ safety: { topic: safety.topic, message: safety.message } });
      return;
    }
    const cast = castHexagram(deps.scripture.forLang("th"));
    const festivalId = festivalActive(cfg.wishFestival, deps.now()) ? cfg.wishFestival!.id : null;
    const data: Omit<StoredReading, "id"> = {
      question: wish,
      category: null,
      yearOf: null,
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
      lang: "th",
      wish: {
        category: b.category as WishCategory,
        vow,
        vowText,
        puaTosses: typeof b.puaTosses === "number" && Number.isInteger(b.puaTosses) ? Math.min(99, Math.max(1, b.puaTosses)) : 1,
        festivalId,
        status: "cast",
        remindAt: null,
        readAt: null,
        fulfilledAt: null,
        thankedAt: null,
      },
    };
    const readingId = await deps.store.createReading(uid, data);
    res.status(200).json({ readingId, lines: cast.lines, coins: cast.coins, primaryId: cast.primary.id, relatingId: cast.relating?.id ?? null, festivalId });
  }

  async function wishRead(req: HttpReq, res: HttpRes, uid: string, deviceHash: string | null, cfg: RuntimeConfig) {
    if (!cfg.wishEnabled) throw new HttpError(503, "wish_disabled");
    const b = body(req);
    const id = typeof b.readingId === "string" ? b.readingId : "";
    const reading = id ? await deps.store.getReading(uid, id) : null;
    if (!reading) throw new HttpError(404, "reading_not_found");
    const wish = reading.wish;
    if (!wish) throw new HttpError(409, "wrong_method");
    // A charge already taken (the stream dropped) is honoured however late the seeker comes back for it.
    if (!reading.aiText && !reading.interrupted && deps.now() - reading.createdAt > WISH_PAY_WINDOW_MS) throw new HttpError(410, "expired");

    const sse = new Sse(res);
    sse.send("reading", { readingId: reading.id });
    if (reading.aiText) {
      sse.send("delta", { text: reading.aiText });
      sse.send("done", { model: reading.model, shareSummary: reading.shareSummary ?? null, status: await readStatus(req, uid, deviceHash, cfg) });
      sse.end();
      return;
    }
    if (!cfg.aiEnabled) {
      sse.send("limited", { reason: "ai_disabled", retryAfterSeconds: null, status: await readStatus(req, uid, deviceHash, cfg) });
      sse.end();
      return;
    }
    const kept = reading.interrupted;
    const resuming = kept && Array.isArray(kept.charge) && kept.resumes < MAX_FREE_RESUMES ? { charge: kept.charge, resumes: kept.resumes } : null;
    // A page opened again asks whether the seeker already paid; only their own tap may take a unit.
    if (b.paidOnly === true && !resuming) {
      sse.send("limited", { reason: "quota", retryAfterSeconds: null, status: await readStatus(req, uid, deviceHash, cfg) });
      sse.end();
      return;
    }
    type Paid = { ok: true; charge: Charge[]; model: string } | { ok: false; reason: string; retryAfterSeconds?: number };
    const decision = await deps.store.quotaTx<Paid>(uid, deviceHash, (user) => {
      if (resuming) {
        const r = resumeReading(user, "coin", cfg, deps.now());
        return r.ok ? { user: r.user, result: { ok: true, charge: resuming.charge, model: cfg.forceModel ?? cfg.premiumModel } } : { result: r };
      }
      const d = chargeWish(user, cfg, deps.now());
      return d.ok ? { user: d.user, result: { ok: true, charge: d.charge, model: d.model } } : { result: d };
    });
    if (!decision.ok) {
      sse.send("limited", { reason: decision.reason, retryAfterSeconds: decision.retryAfterSeconds ?? null, status: await readStatus(req, uid, deviceHash, cfg) });
      sse.end();
      return;
    }
    const cast = castFromStored(deps.scripture.forLang("th"), reading);
    const festival = wish.festivalId && cfg.wishFestival?.id === wish.festivalId ? cfg.wishFestival.nameTh : null;
    const prompt = buildWishPrompt(reading.question, cast, wish, festival);
    await streamCharged(
      req,
      sse,
      uid,
      deviceHash,
      cfg,
      reading,
      prompt,
      "th",
      decision,
      resuming ? resuming.resumes + 1 : 0,
      async () => {
        await deps.store.quotaTx(uid, deviceHash, (user) => ({ user: refundWish(user, decision.charge), result: null }));
      },
      () => ({ wish: { ...wish, status: "read", readAt: deps.now() } }),
    );
    sse.end();
  }

  /** The ticked tasks as sent: whole numbers 0–8, each once and in order. An app that sends none changes none. */
  function tasksDoneOf(v: unknown): { tasksDone?: number[] } {
    if (v === undefined) return {};
    if (!Array.isArray(v) || v.some((n) => !Number.isInteger(n) || n < 0 || n > 8)) throw new HttpError(400, "bad_request");
    return { tasksDone: [...new Set(v as number[])].sort((x, y) => x - y) };
  }

  /** The app moves a wish along: reminder set, tasks ticked, fulfilled, thanked or withdrawn. */
  async function wishOutcome(uid: string, reading: StoredReading, b: Record<string, unknown>) {
    const next = b.wishStatus;
    if (next !== "read" && next !== "fulfilled" && next !== "thanked" && next !== "withdrawn") throw new HttpError(400, "bad_request");
    const remindAt = typeof b.remindAt === "number" && Number.isFinite(b.remindAt) ? b.remindAt : b.remindAt === null ? null : reading.wish!.remindAt;
    const at = deps.now();
    await deps.store.updateReading(uid, reading.id, {
      wish: {
        ...reading.wish!,
        status: next,
        remindAt,
        ...tasksDoneOf(b.tasksDone),
        fulfilledAt: next === "fulfilled" ? at : reading.wish!.fulfilledAt,
        thankedAt: next === "thanked" ? at : reading.wish!.thankedAt,
      },
    });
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
    wish: r.wish ?? null,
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
      if (route === "POST /wish/cast") return await wishCast(req, res, uid, cfg);
      if (route === "POST /wish/read") return await wishRead(req, res, uid, deviceHash, cfg);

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
        const listed = await deps.store.listReadings(uid, limit, since);
        // Wishes are paid for and wait months to come true, so a free journal keeps them past its days.
        // Old apps sync here too: a failing wish query (an index still building) must not cost them their journal.
        if (since !== undefined) {
          try {
            const seen = new Set(listed.map((r) => r.id));
            listed.push(...(await deps.store.listWishReadings(uid, limit)).filter((r) => !seen.has(r.id)));
            listed.sort((a, b) => b.createdAt - a.createdAt);
          } catch (e) {
            deps.log.error("wish_list_failed", { uid, detail: String(e) });
          }
        }
        const readings = listed.map(toClientReading);
        res.status(200).json({
          readings: cards ? readings : readings.map((r) => ({ ...r, aiText: r.aiText && sectionsAsPlainText(r.aiText, r.lang) })),
        });
        return;
      }
      const outcome = route.match(/^POST \/readings\/([A-Za-z0-9_-]{1,64})\/outcome$/);
      if (outcome) {
        if (b.wishStatus !== undefined) {
          const found = await deps.store.getReading(uid, outcome[1]);
          if (!found) throw new HttpError(404, "reading_not_found");
          if (!found.wish) throw new HttpError(409, "wrong_method");
          await wishOutcome(uid, found, b);
          res.status(200).json({ ok: true });
          return;
        }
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
