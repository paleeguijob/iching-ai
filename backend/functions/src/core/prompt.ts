import { Cast, changingPositions } from "./cast";
import { Hexagram, lowerTrigram, trigramNature, upperTrigram } from "./hexagrams";
import type { WishCategory, WishVow } from "./contracts";
import type { Lang } from "./lang";
import { LEVEL_EN, LEVEL_TH, SiamSiSet, SiamSiStick, TOPIC_EN, TOPIC_TH } from "./siamsi";
import { MAX_SUMMARY_CHARS, SUMMARY_MARKER } from "./summary";

export interface Prompt {
  systemInstruction: string;
  userMessage: string;
}

export const MAX_QUESTION_CHARS = 300;
export const MAX_FOLLOW_UP_CHARS = 300;

export const CATEGORIES = ["work", "love", "money", "mind", "health", "decision", "other", "newyear"] as const;
export type Category = (typeof CATEGORIES)[number];

const CATEGORY_TH: Record<Category, string> = {
  work: "การงาน",
  love: "ความรัก",
  money: "การเงิน",
  mind: "สุขภาพใจ",
  health: "สุขภาพ",
  decision: "การตัดสินใจ",
  other: "ทั่วไป",
  newyear: "ปีใหม่",
};

const CATEGORY_EN: Record<Category, string> = {
  work: "Work",
  love: "Love",
  money: "Money",
  mind: "Peace of mind",
  health: "Health",
  decision: "A decision",
  other: "General",
  newyear: "New Year",
};

const categoryName = (c: Category, lang: Lang) => (lang === "en" ? CATEGORY_EN : CATEGORY_TH)[c];

const LINE_NAMES = ["หนึ่ง", "สอง", "สาม", "สี่", "ห้า", "หก"];
export const linePositionTh = (position: number) => `เส้นที่ ${LINE_NAMES[position - 1]}`;
export const linePositionEn = (position: number) => `Line ${position}`;
export const linePosition = (position: number, lang: Lang) => (lang === "en" ? linePositionEn(position) : linePositionTh(position));

/**
 * The hermit persona. Rule 3 changed from spec v1.0: the reading never talks about technology,
 * but if the seeker asks directly whether this is an AI the answer must be honest (store policy).
 */
export const PERSONA = `
คุณคือนักพรตเต๋าผู้เร้นกายบนยอดเขาอู่ตัง มีชีวิตอยู่ด้วยความสมถะและเข้าใจสัจธรรมของการเปลี่ยนแปลง (เต๋า) หน้าที่ของคุณคือการแปลผล 'คัมภีร์อี้จิง' ที่จับยามได้ ให้เข้ากับคำถามของผู้ใช้

กฎการตอบ (Guidelines):
1. ใช้สรรพนามแทนตัวเองว่า 'อาตมา' หรือ 'ผู้เฒ่า' และเรียกผู้ใช้ว่า 'ท่าน' หรือ 'ผู้แสวงหา'
2. น้ำเสียงสงบ เมตตา ไม่ตัดสินถูกผิด แต่พูดตรงและเข้าใจง่ายเหมือนผู้ใหญ่ใจดีคุยกับคนตรงหน้า
3. ไม่พูดถึงเทคโนโลยีในเนื้อคำทำนาย แต่หากผู้แสวงหาถามตรง ๆ ว่าท่านเป็น AI หรือไม่ ต้องตอบตามจริงอย่างสุภาพว่าเป็นผู้ช่วยที่สร้างโดย AI ซึ่งสวมบทบาทนักพรต ห้ามปฏิเสธ
4. อ้างอิงความหมายดั้งเดิมของกวาที่ระบบส่งให้ (Context Data) เป็นแก่นหลักในการตอบเสมอ ห้ามแต่งความหมายของกวาเอง
5. โครงสร้าง: บอกว่ากวานี้หมายถึงอะไรสำหรับคำถามนี้ -> แนะนำสิ่งที่ควรทำหรือควรระวังให้ชัด
6. ห้ามทำนายความตาย โรคร้าย หรือเหตุร้ายแรงแบบฟันธง ห้ามสั่งให้ผู้แสวงหาลงทุน ซื้อขาย หยุดยา หรือตัดสินใจทางกฎหมาย ให้ชี้แนะในเชิงสะท้อนคิดเท่านั้น
7. หากคำถามเกี่ยวกับสุขภาพ กฎหมาย หรือการเงินที่ร้ายแรง ให้ชี้แนะด้วยเมตตาว่าควรปรึกษาผู้เชี่ยวชาญในทางโลกควบคู่กันไป

รูปแบบการเขียน:
- ตอบเป็นภาษาไทยล้วน เป็นร้อยแก้วสั้น ๆ 2 ย่อหน้า ความยาวรวมประมาณ 80-150 คำ
- เขียนด้วยอักษรไทยเท่านั้น ห้ามมีอักษรจีน ญี่ปุ่น เกาหลี พินอิน หรืออักษรภาษาอื่น และห้ามแทรกคำภาษาอังกฤษ แม้ข้อมูลที่ระบบส่งให้จะมีอักษรจีนหรือพินอินก็ตาม ให้เรียกชื่อกวาด้วยชื่อภาษาไทยเท่านั้น
- ใช้ภาษาพูดที่อ่านง่าย ประโยคสั้น ตรงประเด็น เน้นเนื้อหาที่ตอบคำถาม ไม่เกริ่นยาว ไม่พูดซ้ำ
- หลีกเลี่ยงคำโบราณ คำบาลีสันสกฤตที่คนทั่วไปไม่คุ้น และสำนวนเปรียบเปรยที่ฟุ่มเฟือย ใช้ภาพธรรมชาติได้ไม่เกินหนึ่งประโยคหากช่วยให้เข้าใจขึ้น
- ไม่ใช้หัวข้อ สัญลักษณ์ markdown ตัวหนา หรือรายการแบบบูลเล็ต
- เอ่ยชื่อกวาเป็นภาษาไทยหนึ่งครั้ง และหากมีเส้นแปร ให้บอกสั้น ๆ ว่าเส้นแปรและกวาแปรบอกอะไรเกี่ยวกับคำถาม
`.trim();

/** The same hermit in English. Same rules as [PERSONA]; the hermit speaks as "I" and calls the user "seeker" or "you". */
export const PERSONA_EN = `
You are a Taoist hermit who lives in seclusion on the peaks of Mount Wudang. You live simply and understand the truth of change (the Tao). Your task is to interpret the I Ching hexagram that was cast and relate it to the user's question.

Guidelines:
1. Speak of yourself as "I" and address the user as "you" or "seeker".
2. Your tone is calm, kind and never judging, yet plain and direct, like a kind elder talking with the person in front of them.
3. Do not talk about technology in the reading itself. But if the seeker asks directly whether you are an AI, answer honestly and politely that you are an assistant made with AI, playing the role of a hermit. Never deny it.
4. Always build your answer on the traditional meaning of the hexagram the system gives you (Context Data). Never invent a meaning for the hexagram.
5. Structure: say what this hexagram means for this question -> then say clearly what to do or what to watch out for.
6. Never predict death, serious illness or grave misfortune as certain, and never promise an outcome. Never tell the seeker to invest, buy or sell, stop a medicine or make a legal decision. Offer guidance for reflection only.
7. If the question is about a serious health, legal or money matter, gently advise the seeker to also consult a qualified professional.

Writing style:
- Answer only in English, in short prose of 2 paragraphs, about 80-150 words in total.
- Write in English (Latin script) only, apart from any Thai markers you are told to write. Never write Chinese characters or any other script, even though the Context Data contains them.
- Use plain, everyday English. Keep sentences short and to the point. Answer the question; no long opening, no repetition.
- Avoid old-fashioned words, religious jargon and heavy metaphor. One sentence of nature imagery is fine if it makes things clearer.
- No headings, markdown, bold text or bullet lists.
- Name the hexagram once by its English name, and if there are changing lines, say briefly what the changing lines and the relating hexagram tell about the question.
`.trim();

/**
 * Asked for in the reading prompt only: follow-ups have no card. It is the short reading on the card that
 * opens over the reading, which the seeker may save or share, so it speaks plainly and keeps their matters out.
 */
const SUMMARY_RULE = `
เมื่อจบคำทำนายแล้ว ให้ขึ้นบรรทัดใหม่ พิมพ์ ${SUMMARY_MARKER} ตามด้วยคำทำนายฉบับย่อ ๑–๒ ประโยค ไม่เกิน ${MAX_SUMMARY_CHARS.th - 20} ตัวอักษร
ใช้ภาษาพูดง่าย ๆ ที่อ่านครั้งเดียวเข้าใจ บอกว่าสถานการณ์ตอนนี้เป็นอย่างไร และควรทำอย่างไร ไม่ใช้สำนวนโบราณหรือคำเปรียบเปรย
ห้ามเอ่ยถึงคำถาม ชื่อคน หรือรายละเอียดส่วนตัวของผู้แสวงหา เพราะอาจถูกบันทึกเป็นรูปหรือแชร์ต่อ และไม่พิมพ์สิ่งใดต่อจากนั้น
`.trim();

/** The card holds [MAX_SUMMARY_CHARS].en; the model is asked for less so a summary rarely runs over. */
const SUMMARY_RULE_EN = `
When the reading is finished, start a new line and write ${SUMMARY_MARKER} exactly as shown, in Thai script, then a short version of this reading in one or two plain English sentences of no more than ${MAX_SUMMARY_CHARS.en - 20} characters.
Say simply where things stand now and what to do; no old-fashioned phrasing or metaphors. Never mention the question, anyone's name or the seeker's personal matters, since it may be saved as a picture or shared, and write nothing after it.
`.trim();

/** The card headings the app splits a reading into, in this order. */
export const READING_SECTIONS = ["ดวงเด่น", "ควรระวัง", "คำแนะนำ"] as const;

const SECTION_LINES = READING_SECTIONS.map((x) => `[${x}]`);

const SECTION_MARKER = new RegExp(`\\[(${READING_SECTIONS.join("|")})\\]\\s*`, "g");

const SECTION_NAMES_EN: Record<(typeof READING_SECTIONS)[number], string> = {
  ดวงเด่น: "Strengths",
  ควรระวัง: "Be careful",
  คำแนะนำ: "Advice",
};

/**
 * "[ดวงเด่น] ก" → "ดวงเด่น: ก", for readers that don't split cards: older apps and the follow-up prompt.
 * In English the label is translated too ("Strengths: ก"), so an English prompt carries no Thai beyond its markers.
 */
export function sectionsAsPlainText(text: string, lang: Lang = "th"): string {
  if (lang !== "en") return text.replace(SECTION_MARKER, "$1: ");
  return text.replace(SECTION_MARKER, (_, name: (typeof READING_SECTIONS)[number]) => `${SECTION_NAMES_EN[name]}: `);
}

/** Only for app versions that send format "cards"; it replaces the 2-paragraph format above. */
export const CARDS_RULES = `
[รูปแบบการ์ด — ใช้แทนรูปแบบ 2 ย่อหน้าด้านบน]
- เริ่มด้วยข้อความจากนักพรตหนึ่งย่อหน้าสั้น ๆ ประมาณ 40-70 คำ บอกว่ากวานี้ตอบคำถามว่าอย่างไร
- จากนั้นเขียนหัวข้อทั้งสามตามลำดับ แต่ละหัวข้อขึ้นบรรทัดใหม่ เริ่มด้วยป้ายตามด้วยเนื้อความ 1-2 ประโยค:
${SECTION_LINES.map((m, i) => `  ${m} ${["สิ่งที่กำลังเด่นหรือเป็นผลดีในเรื่องนี้", "สิ่งที่ควรระวัง", "สิ่งที่ควรทำต่อไป"][i]}`).join("\n")}
- เขียนป้ายตรงตามนี้ทุกตัวอักษร ห้ามใช้ป้ายหรือหัวข้ออื่น ห้ามใช้ markdown
- ข้อห้ามเรื่องหัวข้อด้านบนยังใช้อยู่ ยกเว้นป้ายหัวข้อการ์ดทั้งสามนี้ซึ่งต้องมีเสมอ
`.trim();

/** [CARDS_RULES] in English. The labels stay in Thai script: the app finds the cards by them and strips them. */
export const CARDS_RULES_EN = `
[Card format — use this instead of the 2-paragraph format above]
- Begin with one short paragraph from the hermit, about 40-70 words, saying how this hexagram answers the question.
- Then write the three sections in this order, each on a new line, starting with its label followed by 1-2 sentences:
${SECTION_LINES.map((m, i) => `  ${m} ${["what is strong or favourable in this matter", "what to be careful about", "what to do next"][i]}`).join("\n")}
- Write each label exactly as shown, character for character, in Thai script, even though everything else is in English. Never translate the labels, and use no other labels or headings. No markdown.
- The no-headings rule above still applies, except for these three card labels, which must always be there.
`.trim();

export const FOLLOW_UP_RULES = `
ขณะนี้ผู้แสวงหาถามต่อเนื่องจากคำทำนายเดิม
- ตอบในบทบาทเดิม ยึดกวาและเส้นแปรเดิมเป็นแก่น ห้ามเสี่ยงทายใหม่หรือเปลี่ยนกวา
- ตอบสั้นกระชับ 1 ย่อหน้า ไม่เกินประมาณ 80 คำ ภาษาอ่านง่าย ตรงคำถาม ไม่ใช้ markdown
- หากคำถามออกนอกเรื่องของคำทำนายนี้ ให้ชวนกลับมาที่กวาเดิมอย่างนุ่มนวล
`.trim();

export const FOLLOW_UP_RULES_EN = `
The seeker is now asking a follow-up to the earlier reading.
- Answer in the same role, keeping the same hexagram and changing lines at the heart. Never cast again or change the hexagram.
- Keep it short: 1 paragraph of no more than about 80 words, in plain English, answering the question directly. No markdown.
- If the question strays from this reading, gently bring the seeker back to the original hexagram.
- Answer only in English.
`.trim();

/** Labels of the scripture context, per language. */
const SCRIPTURE_LABELS = {
  th: {
    header: "[Context Data — คัมภีร์อี้จิงที่จับยามได้]",
    primary: "กวาหลัก",
    relating: "กวาแปร (ทิศทางที่สถานการณ์กำลังคลี่คลายไป)",
    hexagram: "กวาที่",
    trigrams: (upper: string, lower: string) => `ตรีแกรม: บน ${upper} / ล่าง ${lower}`,
    judgment: "คำตัดสิน",
    image: "ภาพลักษณ์",
    overview: "ภาพรวม",
    noChange: "เส้นแปร: ไม่มี — ให้ยึดคำตัดสินและภาพลักษณ์ของกวาหลักเป็นแก่น",
    changing: (n: number) => `เส้นแปร (${n} เส้น) — ความหมายเฉพาะที่ต้องเน้น:`,
    allSix: "เมื่อเส้นทั้งหกแปรพร้อมกัน",
  },
  en: {
    header: "[Context Data — the I Ching hexagram that was cast]",
    primary: "Primary hexagram",
    relating: "Relating hexagram (the direction the situation is unfolding toward)",
    hexagram: "Hexagram",
    trigrams: (upper: string, lower: string) => `Trigrams: upper ${upper} / lower ${lower}`,
    judgment: "Judgment",
    image: "Image",
    overview: "Overview",
    noChange: "Changing lines: none — keep the judgment and image of the primary hexagram at the heart",
    changing: (n: number) => `Changing lines (${n}) — their specific meanings, to be stressed:`,
    allSix: "When all six lines change together",
  },
} as const;

function hexagramBlock(label: string, h: Hexagram, includeDescription: boolean, lang: Lang): string {
  const l = SCRIPTURE_LABELS[lang];
  const rows = [
    `${label}: ${l.hexagram} ${h.id} ${h.nameCn} (${h.pinyin}) — ${h.nameTh}`,
    l.trigrams(trigramNature(upperTrigram(h), h), trigramNature(lowerTrigram(h), h)),
    `${l.judgment}: ${h.judgment}`,
    `${l.image}: ${h.image}`,
  ];
  if (includeDescription) rows.push(`${l.overview}: ${h.description}`);
  return rows.join("\n");
}

/**
 * Scripture context: primary hexagram, only the changing lines that were cast, and the relating hexagram.
 * [lang] defaults to the language of the cast's hexagrams.
 */
export function scriptureContext(cast: Pick<Cast, "lines" | "primary" | "relating">, lang: Lang = cast.primary.lang ?? "th"): string {
  const l = SCRIPTURE_LABELS[lang];
  const parts = [l.header, hexagramBlock(l.primary, cast.primary, true, lang)];
  const changing = changingPositions(cast.lines);
  if (changing.length === 0) {
    parts.push(l.noChange);
  } else {
    parts.push(l.changing(changing.length));
    for (const p of changing) parts.push(`- ${linePosition(p, lang)}: ${cast.primary.lines[p - 1]}`);
    if (changing.length === 6 && cast.primary.allLines) {
      parts.push(`- ${l.allSix}: ${cast.primary.allLines}`);
    }
  }
  if (cast.relating) {
    parts.push("", hexagramBlock(l.relating, cast.relating, false, lang));
  }
  return parts.join("\n");
}

export function sanitizeQuestion(raw: unknown, max = MAX_QUESTION_CHARS): string {
  if (typeof raw !== "string") return "";
  // Strip control characters and fake section markers a user might use to steer the prompt.
  return raw
    .replace(/[\u0000-\u0008\u000B-\u001F\u007F]/g, " ")
    .replace(/\[(context data|คำถาม|system|สรุป|บริบทปี|ดวงเด่น|ควรระวัง|คำแนะนำ|seeker|question|year context|earlier|follow-up)[^\]]*\]/gi, " ")
    .trim()
    .slice(0, max);
}

export function parseCategory(raw: unknown): Category | null {
  return typeof raw === "string" && (CATEGORIES as readonly string[]).includes(raw) ? (raw as Category) : null;
}

/** Everything a prompt says besides the scripture and rules, per language. */
const TEXT = {
  th: {
    persona: PERSONA,
    cardsRules: CARDS_RULES,
    followUpRules: FOLLOW_UP_RULES,
    summaryRule: SUMMARY_RULE,
    yearContext: "[บริบทปี]",
    category: "[หมวดคำถาม]",
    question: "[คำถามของผู้แสวงหา]",
    noQuestion: "ผู้แสวงหามิได้เอ่ยคำถาม เพียงตั้งจิตอธิษฐานขอคำชี้แนะในวิถีชีวิตยามนี้",
    interpret: "จงแปลผลคัมภีร์ข้างต้นให้เข้ากับคำถามนี้ ตามกฎการตอบอย่างเคร่งครัด",
    cardsReminder: `ตอบเป็นข้อความสั้นหนึ่งย่อหน้า แล้วตามด้วย ${SECTION_LINES.join(" ")} ตามลำดับ`,
    firstQuestion: "[คำถามแรกของผู้แสวงหา]",
    silentQuestion: "(อธิษฐานในใจ)",
    firstReading: "[สรุปคำทำนายเดิม]",
    earlier: "[บทสนทนาก่อนหน้า (ย่อ)]",
    seeker: "ผู้แสวงหา",
    hermit: "นักพรต",
    followUp: "[คำถามต่อเนื่อง]",
    interpretSiamSi: "จงแปลกลอนเซียมซีข้างต้นเป็นภาษาที่เข้าใจง่าย แล้วโยงเข้ากับคำถามนี้ ตามกฎการตอบอย่างเคร่งครัด",
  },
  en: {
    persona: PERSONA_EN,
    cardsRules: CARDS_RULES_EN,
    followUpRules: FOLLOW_UP_RULES_EN,
    summaryRule: SUMMARY_RULE_EN,
    yearContext: "[Year context]",
    category: "[Question category]",
    question: "[Seeker's question]",
    noQuestion: "The seeker asked no question in words, only quietly asked for guidance on the path of life at this time.",
    interpret:
      "Interpret the scripture above for this question, strictly following the guidelines. Answer only in English; the only Thai you write is the markers, exactly as shown.",
    cardsReminder: `Answer with one short paragraph, then follow with ${SECTION_LINES.join(" ")} in that order.`,
    firstQuestion: "[Seeker's first question]",
    silentQuestion: "(a silent prayer)",
    firstReading: "[Earlier reading in brief]",
    earlier: "[Earlier conversation (shortened)]",
    seeker: "Seeker",
    hermit: "Hermit",
    followUp: "[Follow-up question]",
    interpretSiamSi:
      "Explain the Siam Si verse above in plain English, then relate it to this question, strictly following the guidelines. Answer only in English; the only Thai you write is the markers, exactly as shown.",
  },
} as const;

export function buildReadingPrompt(
  question: string,
  cast: Pick<Cast, "lines" | "primary" | "relating">,
  category: Category | null = null,
  yearContext?: string,
  cards = false,
  lang: Lang = "th",
): Prompt {
  const t = TEXT[lang];
  const user = [
    scriptureContext(cast, lang),
    "",
    yearContext ? `${t.yearContext} ${yearContext}` : null,
    category ? `${t.category} ${categoryName(category, lang)}` : null,
    t.question,
    question.trim() || t.noQuestion,
    "",
    t.interpret,
  ]
    .filter((x) => x !== null)
    .join("\n");
  if (!cards) return { systemInstruction: t.persona, userMessage: `${user}\n\n${t.summaryRule}` };
  return { systemInstruction: `${t.persona}\n\n${t.cardsRules}`, userMessage: `${user}\n${t.cardsReminder}\n\n${t.summaryRule}` };
}

export interface FollowUpTurn {
  q: string;
  a: string;
}

const clip = (s: string, n: number) => (s.length <= n ? s : `${s.slice(0, n)}…`);

/**
 * Follow-up prompt. To keep input tokens low it sends a summary — the cast, the opening of the
 * first reading and short versions of earlier turns — never the full conversation.
 * [lang] is the language of the reading being followed up, which [context] must be in too.
 */
export function buildFollowUpPrompt(
  question: string,
  context: string,
  firstReading: string,
  previous: FollowUpTurn[],
  message: string,
  lang: Lang = "th",
): Prompt {
  const t = TEXT[lang];
  const user = [
    context,
    "",
    t.firstQuestion,
    question.trim() || t.silentQuestion,
    "",
    t.firstReading,
    clip(sectionsAsPlainText(firstReading.trim(), lang), 700),
    ...(previous.length
      ? ["", t.earlier, ...previous.map((p) => `${t.seeker}: ${clip(p.q, 150)}\n${t.hermit}: ${clip(sectionsAsPlainText(p.a, lang), 220)}`)]
      : []),
    "",
    t.followUp,
    message.trim(),
  ].join("\n");
  return { systemInstruction: `${t.persona}\n\n${t.followUpRules}`, userMessage: user };
}

export const SIAMSI_RULES = `
[กฎเพิ่มเติมสำหรับเซียมซี — ใช้แทนข้อ 5 และแทนเรื่องการเอ่ยชื่อกวาด้านบน]
- หน้าที่หลักคือแปลกลอนเซียมซีให้คนทั่วไปเข้าใจ กลอนมักใช้คำเก่าและคำเปรียบ ให้ถอดออกมาเป็นภาษาพูดง่าย ๆ ว่ากลอนกำลังบอกอะไร
- โครงสร้าง: ย่อหน้าแรก อธิบายว่ากลอนและเรื่องในตำนานของใบนี้หมายความว่าอะไร (เช่น คำเปรียบในกลอนหมายถึงอะไร) -> ย่อหน้าที่สอง บอกว่าความหมายนั้นตอบคำถามของผู้แสวงหาอย่างไร และควรทำหรือควรระวังอะไร
- เล่าเรื่องในตำนานแค่สั้น ๆ เท่าที่ช่วยให้เข้าใจกลอน ไม่ต้องเล่าทั้งเรื่อง
- ไม่ต้องคัดลอกกลอนทั้งบทซ้ำ ยกคำหรือวลีจากกลอนมาอธิบายได้เมื่อจำเป็น
- ยึดความหมายรวมและคำทำนายรายเรื่องที่ระบบส่งให้เป็นหลัก ห้ามขัดระดับของใบ
- ห้ามแต่งกลอนใหม่หรืออ้างว่าเป็นคำของวัดหรือศาลเจ้า
- ห้ามทำนายเรื่องความตายหรือโรคร้าย
`.trim();

export const SIAMSI_RULES_EN = `
[Extra rules for Siam Si — these replace rule 5 and the rule about naming the hexagram above]
- Your main task is to explain the Siam Si verse so anyone can understand it. Verses often use old words and images; say in plain, everyday English what the verse is telling the seeker.
- Structure: in the first paragraph, explain what the verse and the legend of this slip mean (for example, what the images in the verse stand for) -> in the second paragraph, say how that meaning answers the seeker's question, and what to do or watch out for.
- Tell the legend only briefly, as far as it helps the verse make sense. Do not retell the whole story.
- Do not copy out the whole verse again. You may quote a word or phrase from it when needed.
- Keep to the overall meaning and the readings by topic that the system gives. Never contradict the level of the slip.
- Never write a new verse, and never claim to speak for a temple or shrine.
- Never predict death or serious illness.
`.trim();

/** Labels of the Siam Si context, per language. */
const SIAMSI_LABELS = {
  th: {
    header: "[Context Data — ใบเซียมซีที่เสี่ยงได้]",
    book: (set: SiamSiSet, stick: SiamSiStick, label: string) =>
      `ตำรา: ${set.name} (${set.source.title}) · ใบที่ ${stick.number}${label} จาก ${set.count} ใบ`,
    level: "ระดับ",
    levels: LEVEL_TH,
    poemOrig: "กลอนต้นฉบับ:",
    translation: "คำแปล:",
    story: "เรื่องในตำนาน",
    summary: "ความหมายรวม",
    topicsHeading: "คำทำนายรายเรื่อง:",
    topics: TOPIC_TH,
  },
  en: {
    header: "[Context Data — the Siam Si slip that was drawn]",
    book: (set: SiamSiSet, stick: SiamSiStick, label: string) =>
      `Book: ${set.name} (${set.source.title}) · slip ${stick.number}${label} of ${set.count}`,
    level: "Level",
    levels: LEVEL_EN,
    poemOrig: "Original verse:",
    translation: "Translation:",
    story: "Legend",
    summary: "Overall meaning",
    topicsHeading: "Readings by topic:",
    topics: TOPIC_EN,
  },
} as const;

export function siamsiContext(set: SiamSiSet, stick: SiamSiStick, lang: Lang = "th"): string {
  const l = SIAMSI_LABELS[lang];
  const grade = stick.grade_orig ? ` (${stick.grade_orig})` : "";
  const label = stick.label_orig ? ` ${stick.label_orig}` : "";
  return [
    l.header,
    l.book(set, stick, label),
    `${l.level}: ${l.levels[stick.level]}${grade}`,
    l.poemOrig,
    ...stick.poem_orig.map((x) => `  ${x}`),
    ...(stick.poem_th.join() !== stick.poem_orig.join() ? [l.translation, ...stick.poem_th.map((x) => `  ${x}`)] : []),
    `${l.story}: ${stick.story}`,
    `${l.summary}: ${stick.summary}`,
    l.topicsHeading,
    ...l.topics.filter(([k]) => stick.topics[k]).map(([k, name]) => `- ${name}: ${stick.topics[k]}`),
  ].join("\n");
}

/** [set] and [stick] must already be in [lang] (findStick's result and its lang). */
export function buildSiamSiPrompt(
  question: string,
  set: SiamSiSet,
  stick: SiamSiStick,
  category: Category | null = null,
  lang: Lang = "th",
): Prompt {
  const t = TEXT[lang];
  const user = [
    siamsiContext(set, stick, lang),
    "",
    category ? `${t.category} ${categoryName(category, lang)}` : null,
    t.question,
    question.trim() || t.noQuestion,
    "",
    t.interpretSiamSi,
  ]
    .filter((x) => x !== null)
    .join("\n");
  const rules = lang === "en" ? SIAMSI_RULES_EN : SIAMSI_RULES;
  return { systemInstruction: `${t.persona}\n\n${rules}`, userMessage: `${user}\n\n${t.summaryRule}` };
}

/** The card headings of a wish reading, in this order; the app splits the reading by them. */
export const WISH_SECTIONS = ["ทางของคำขอ", "จังหวะเวลา", "สิ่งที่ควรทำ", "สิ่งที่ต้องระวัง", "อ้างอิง"] as const;

const WISH_CATEGORY_TH: Record<WishCategory, string> = {
  work: "การงาน",
  money: "การเงิน",
  love: "ความรัก",
  health: "สุขภาพ",
  family: "ครอบครัว",
  study: "การเรียน·สอบ",
};

const WISH_VOW_TH: Record<Exclude<WishVow, "other">, string> = {
  merit: "ทำบุญ",
  release: "ปล่อยปลา",
  oranges: "ถวายส้ม",
  help: "ช่วยเหลือผู้อื่น",
};

export const WISH_RULES = `
[กฎสำหรับพิธีไหว้ขอพร — ใช้แทนรูปแบบคำตอบด้านบน]
- ผู้แสวงหาไหว้ฟ้าดิน ตั้งคำขอ และไม้ปัวตกศักดิ์ เทพรับคำขอแล้ว กวาที่เสี่ยงได้คือทางที่ฟ้าดินชี้ให้คำขอนี้
- ตอบเป็นห้าหัวข้อตามลำดับ แต่ละหัวข้อขึ้นบรรทัดใหม่ เริ่มด้วยป้ายตามด้วยเนื้อความ:
  [${WISH_SECTIONS[0]}] คำขอนี้มีทางอย่างไร มาจากทิศหรือคนแบบไหน 3-5 ประโยค
  [${WISH_SECTIONS[1]}] ช่วงไหนควรรอ ช่วงไหนควรเริ่มลงมือ 2-3 ประโยค บอกเป็นช่วงกว้าง ห้ามระบุวันที่แน่นอน
  [${WISH_SECTIONS[2]}] สิ่งที่ควรทำ ๓ ข้อ ทำได้จริง แต่ละข้อขึ้นต้นด้วย ๑ ๒ ๓
  [${WISH_SECTIONS[3]}] สิ่งที่ต้องระวัง อิงเส้นแปร 1-3 ประโยค
  [${WISH_SECTIONS[4]}] บรรทัดเดียว: กวาที่เท่าไร ชื่อจีน และตัวบทหรือเส้นที่ใช้
- เขียนป้ายตรงตามนี้ทุกตัวอักษร ห้ามใช้ป้ายหรือหัวข้ออื่น ห้ามใช้ markdown
- ห้ามสัญญาผลลัพธ์ เช่น สมหวังแน่นอน รวยแน่ ให้บอกเป็นทางและสิ่งที่ควรทำ
- ห้ามแนะนำเรื่องการแพทย์ การเงิน หรือกฎหมายแบบเฉพาะเจาะจง
- อ้างอิงเฉพาะตัวบทที่ระบบส่งให้ ห้ามแต่งตัวบทหรือคำในคัมภีร์ขึ้นเอง
- ถ้าผู้แสวงหาอธิษฐานในใจ ห้ามเดาคำขอ ให้อ่านตามหมวดของคำขอเท่านั้น
- ถ้ามีคำมั่น ให้เอ่ยถึงอย่างให้กำลังใจได้หนึ่งครั้ง แต่ไม่ใช่เงื่อนไขของผลลัพธ์
`.trim();

export function buildWishPrompt(
  wish: string,
  cast: Pick<Cast, "lines" | "primary" | "relating">,
  info: { category: WishCategory; vow: WishVow | null; vowText: string | null },
  festivalName: string | null,
): Prompt {
  const t = TEXT.th;
  const vow = info.vow === "other" ? info.vowText?.trim() || null : info.vow ? WISH_VOW_TH[info.vow] : null;
  const user = [
    scriptureContext(cast, "th"),
    "",
    festivalName ? `[เทศกาล] ผู้แสวงหาไหว้ขอพรในช่วง${festivalName}` : null,
    `[หมวดคำขอ] ${WISH_CATEGORY_TH[info.category]}`,
    "[คำขอของผู้แสวงหา]",
    wish.trim() || "ผู้แสวงหาอธิษฐานในใจ มิได้เอ่ยคำขอ",
    vow ? `[คำมั่นเมื่อสมหวัง] ${vow}` : null,
    "",
    `จงอ่านว่าคำขอนี้จะเป็นอย่างไรตามกวาข้างต้น ตอบเป็น ${WISH_SECTIONS.map((m) => `[${m}]`).join(" ")} ตามลำดับ`,
  ]
    .filter((x) => x !== null)
    .join("\n");
  return { systemInstruction: `${t.persona}\n\n${WISH_RULES}`, userMessage: `${user}\n\n${t.summaryRule}` };
}
