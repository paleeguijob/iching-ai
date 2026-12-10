/** RevenueCat: the webhook that keeps premium and coins in step with the store, and its REST client. */

import { HttpReq, HttpRes, Entitlements, Deps, COINS_PER_PACK } from "./contracts";
import { body } from "./http";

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
