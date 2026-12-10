/** Request helpers shared by the API and the RevenueCat webhook: device ids, request bodies, server-sent events. */

import { createHash } from "node:crypto";
import { Cast, resolveLines } from "./cast";
import { Scripture } from "./hexagrams";
import { HttpReq, HttpRes, StoredReading } from "./contracts";

export const hashDevice = (raw: string | undefined): string | null => {
  const id = raw?.trim();
  if (!id || id.length < 8 || id.length > 200) return null;
  return createHash("sha256").update(`iching-device:${id}`).digest("hex").slice(0, 40);
};

export class Sse {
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

export const body = (req: HttpReq): Record<string, unknown> =>
  req.body && typeof req.body === "object" ? (req.body as Record<string, unknown>) : {};

export function castFromStored(scripture: Scripture, r: StoredReading): Cast {
  return resolveLines(scripture, r.lines, r.coins);
}

export const castEvent = (readingId: string, cast: Cast, question: string) => ({
  readingId,
  question,
  lines: cast.lines,
  coins: cast.coins,
  primaryId: cast.primary.id,
  relatingId: cast.relating?.id ?? null,
});
