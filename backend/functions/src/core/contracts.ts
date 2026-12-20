/** The API's transport and the interfaces it is written against: Cloud Functions in production, fakes in tests. */

import { Coin, LineValue } from "./cast";
import { Usage } from "./gemini";
import { Scripture } from "./hexagrams";
import { Lang } from "./lang";
import { Category, FollowUpTurn, Prompt } from "./prompt";
import { SiamSiSet } from "./siamsi";
import { Charge, DeviceDoc, RuntimeConfig, UserDoc } from "./quota";
import { StreakDoc } from "./streak";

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

export class HttpError extends Error {
  constructor(readonly status: number, readonly code: string, message = code, readonly extra: Record<string, unknown> = {}) {
    super(message);
  }
}

// ---------- storage ----------

export type WishCategory = "work" | "money" | "love" | "health" | "family" | "study";
export type WishVow = "merit" | "release" | "oranges" | "help" | "other";
export type WishStatus = "cast" | "read" | "fulfilled" | "thanked" | "withdrawn";

/** What a wish-rite reading carries beyond a cast: the wish itself lives in [StoredReading.question]. */
export interface WishInfo {
  category: WishCategory;
  vow: WishVow | null;
  vowText: string | null;
  puaTosses: number;
  festivalId: string | null;
  status: WishStatus;
  remindAt: number | null;
  readAt: number | null;
  fulfilledAt: number | null;
  thankedAt: number | null;
  /** The sage's things to do that the seeker has ticked, counted from 0 and in order; absent until one is. */
  tasksDone?: number[];
}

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
  /** A wish reading takes two units, kept as a list. */
  charge: Charge | Charge[] | null;
  /** The connection dropped mid-reading: [charge] was kept, and [resumes] free retries have been used. */
  interrupted: { charge: Charge | Charge[]; resumes: number; stream?: string } | null;
  followUps: (FollowUpTurn & { at: number })[];
  followUpCount: number;
  outcome: "yes" | "no" | "partly" | null;
  outcomeNote: string | null;
  createdAt: number;
  /** Set on a Siam Si reading, which has no cast (lines/coins empty, primaryId 0). */
  siamsi?: { set: string; stick: number } | null;
  /** Language the reading was made in; readings from before 2.0 have none and are Thai. */
  lang?: Lang;
  /** Set on a wish-rite reading. */
  wish?: WishInfo | null;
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
  /**
   * Atomically clears [interrupted] when stream [stream] still holds it and no reading was written; true when it did.
   * Only then may that stream refund, so two streams on one charge never give it back twice.
   */
  releaseInterrupted(uid: string, id: string, stream: string): Promise<boolean>;
  /** Atomically bumps followUpCount when below [limit]; returns false when the limit is reached. */
  reserveFollowUp(uid: string, id: string, limit: number): Promise<boolean>;
  releaseFollowUp(uid: string, id: string): Promise<void>;
  appendFollowUp(uid: string, id: string, turn: FollowUpTurn & { at: number }): Promise<void>;
  /** Newest first; only readings made at or after [since] (epoch ms) when it is given. */
  listReadings(uid: string, limit: number, since?: number): Promise<StoredReading[]>;
  /** Every wish reading, newest first, whatever its age. */
  listWishReadings(uid: string, limit: number): Promise<StoredReading[]>;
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
