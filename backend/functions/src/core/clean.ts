import type { Usage } from "./gemini";

/**
 * Small models now and then slip a stray character from another script into a Thai or English
 * reading (a Chinese hexagram name, a Lao or Cyrillic letter, a broken "�"). Readings are only ever
 * Thai and Latin script, so anything else is dropped before the seeker sees it.
 */
const FOREIGN_SCRIPT = new RegExp(
  [
    "[",
    "\\p{Script=Han}\\p{Script=Hiragana}\\p{Script=Katakana}\\p{Script=Hangul}\\p{Script=Bopomofo}",
    "\\p{Script=Cyrillic}\\p{Script=Greek}\\p{Script=Arabic}\\p{Script=Hebrew}\\p{Script=Armenian}\\p{Script=Georgian}",
    "\\p{Script=Devanagari}\\p{Script=Bengali}\\p{Script=Gurmukhi}\\p{Script=Gujarati}\\p{Script=Tamil}\\p{Script=Telugu}",
    "\\p{Script=Kannada}\\p{Script=Malayalam}\\p{Script=Sinhala}\\p{Script=Tibetan}\\p{Script=Ethiopic}",
    "\\p{Script=Lao}\\p{Script=Khmer}\\p{Script=Myanmar}",
    // CJK punctuation not mapped below, halfwidth katakana, private use, the replacement character, zero-width marks.
    "\\u3000-\\u303F\\uFF61-\\uFFEF\\uE000-\\uF8FF\\uFFFD\\u200B-\\u200D\\u2060\\uFEFF",
    "]",
  ].join(""),
  "gu",
);

/** Fullwidth and CJK punctuation the model writes in place of the plain one. */
const PUNCTUATION: Record<string, string> = { "，": ", ", "、": ", ", "。": " ", "：": ": ", "；": "; ", "！": "! ", "？": "? ", "（": " (", "）": ") " };

/** Drops characters from scripts a reading never uses; leaves Thai, Latin, digits, punctuation and line breaks as they are. */
export function cleanModelText(text: string): string {
  const mapped = text.replace(/[，、。：；！？（）]/g, (c) => PUNCTUATION[c]);
  const stripped = mapped.replace(FOREIGN_SCRIPT, "");
  if (stripped === text) return text;
  return stripped
    .replace(/\(\s*[,;:/\-–—]*\s*\)/g, "") // "(乾)" or "(乾, Qián)" minus its Chinese leaves an empty or near-empty pair
    .replace(/[ \t]{2,}/g, " ")
    .replace(/ +([,.!?:;)])/g, "$1");
}

/** [cleanModelText] over each chunk of a model stream; the usage at the end passes through. */
export async function* cleanStream(stream: AsyncGenerator<string, Usage>): AsyncGenerator<string, Usage> {
  let step = await stream.next();
  while (!step.done) {
    const text = cleanModelText(step.value);
    if (text) yield text;
    step = await stream.next();
  }
  return step.value;
}
