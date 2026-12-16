import type { Lang } from "./lang";
import type { PosterAudience, PosterLink } from "./poster";

/**
 * Home's banner carousel: a list of time-boxed artworks, each optionally leading to a screen of the app.
 * Times are epoch ms; Firestore stores ISO strings. The image is a bare file name under Hosting's content/banners/.
 * Unlike the single poster, a bad entry drops only itself, so one typo never empties the whole carousel.
 */
export interface Banner {
  id: string;
  enabled: boolean;
  startsAt: number;
  endsAt: number;
  image: string;
  alt: string;
  /** English artwork and its alt text; both or neither. Without them English seekers do not see this banner. */
  imageEn?: string;
  altEn?: string;
  audience: PosterAudience;
  link: PosterLink | null;
}

/** What /status sends for each banner running now, in the request's language. */
export interface StatusBanner {
  id: string;
  image: string;
  alt: string;
  link: PosterLink | null;
  endsAt: number;
}

/** The most banners /status sends; more would only be swiped past. */
export const MAX_STATUS_BANNERS = 6;

const LINKS: readonly string[] = ["paywall", "daily", "year", "library", "journal"];
// A bare file name: no slashes, so no "..", absolute path or URL can point the app elsewhere.
const IMAGE = /^[A-Za-z0-9][A-Za-z0-9._-]*\.(webp|png|jpg|jpeg)$/;
const MAX_ALT = 120;

const toMs = (v: unknown): number | null => {
  if (typeof v !== "string") return null;
  const t = Date.parse(v);
  return Number.isNaN(t) ? null : t;
};

const text = (v: unknown, max: number): v is string => typeof v === "string" && v.length > 0 && v.length <= max;

/** One stored banner; null when any field is missing, mistyped, too long or inconsistent. */
export function parseBanner(raw: unknown): Banner | null {
  if (typeof raw !== "object" || raw === null) return null;
  const r = raw as Record<string, unknown>;
  if (typeof r.id !== "string" || !/^\S+$/.test(r.id)) return null;
  if (typeof r.enabled !== "boolean") return null;
  const startsAt = toMs(r.startsAt);
  const endsAt = toMs(r.endsAt);
  if (startsAt === null || endsAt === null || endsAt <= startsAt) return null;
  if (typeof r.image !== "string" || !IMAGE.test(r.image)) return null;
  if (!text(r.alt, MAX_ALT)) return null;
  if (r.audience !== "free" && r.audience !== "all") return null;
  let link: PosterLink | null = null;
  if (r.link !== undefined && r.link !== null) {
    if (typeof r.link !== "string" || !LINKS.includes(r.link)) return null;
    link = r.link as PosterLink;
  }
  const english =
    typeof r.imageEn === "string" && IMAGE.test(r.imageEn) && text(r.altEn, MAX_ALT)
      ? { imageEn: r.imageEn, altEn: r.altEn }
      : {};
  return { id: r.id, enabled: r.enabled, startsAt, endsAt, image: r.image, alt: r.alt, ...english, audience: r.audience, link };
}

/**
 * The stored list, keeping the good entries in order. [invalid] holds the positions dropped (bad entry or a repeated id),
 * so the config check can say which ones never show.
 */
export function parseBanners(raw: unknown): { banners: Banner[]; invalid: number[] } {
  if (!Array.isArray(raw)) return { banners: [], invalid: raw === undefined || raw === null ? [] : [-1] };
  const banners: Banner[] = [];
  const invalid: number[] = [];
  const seen = new Set<string>();
  raw.forEach((item, i) => {
    const b = parseBanner(item);
    if (b === null || seen.has(b.id)) {
      invalid.push(i);
      return;
    }
    seen.add(b.id);
    banners.push(b);
  });
  return { banners, invalid };
}

/** The banners running at [now] for this seeker, in stored order, at most [MAX_STATUS_BANNERS]. */
export function bannersFor(list: Banner[], premium: boolean, now: number, lang: Lang = "th"): StatusBanner[] {
  const out: StatusBanner[] = [];
  for (const b of list) {
    if (out.length >= MAX_STATUS_BANNERS) break;
    if (!b.enabled || now < b.startsAt || now >= b.endsAt) continue;
    if (b.audience === "free" && premium) continue;
    if (lang === "en") {
      if (!b.imageEn || !b.altEn) continue;
      out.push({ id: b.id, image: b.imageEn, alt: b.altEn, link: b.link, endsAt: b.endsAt });
    } else {
      out.push({ id: b.id, image: b.image, alt: b.alt, link: b.link, endsAt: b.endsAt });
    }
  }
  return out;
}
