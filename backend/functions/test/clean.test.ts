import { strict as assert } from "node:assert";
import { describe, it } from "node:test";
import { cleanModelText, cleanStream } from "../src/core/clean";

describe("cleanModelText", () => {
  it("leaves ordinary Thai and English untouched", () => {
    for (const s of [
      "อาตมาเห็นว่า กวาเฉียน — ฟ้า บอกให้ท่านเพียรต่อไป ๑๒๓ 2026!\n\n[ดวงเด่น] ดี\n[สรุป] ใจนิ่ง",
      "The Creative (Qián) asks you to keep going: be patient, and act.",
      "ทำทีละขั้น 🙏",
    ]) assert.equal(cleanModelText(s), s);
  });

  it("drops Chinese, Japanese, Korean and other scripts", () => {
    assert.equal(cleanModelText("กวาเฉียน 乾 นี้บอกว่า"), "กวาเฉียน นี้บอกว่า");
    assert.equal(cleanModelText("กวาเฉียน (乾) บอกว่า"), "กวาเฉียน บอกว่า");
    assert.equal(cleanModelText("ความสงบ平和ในใจ"), "ความสงบในใจ");
    assert.equal(cleanModelText("ท่านควรรอ ждать ก่อน"), "ท่านควรรอ ก่อน");
    assert.equal(cleanModelText("ใจเย็นๆ 마음 ไว้"), "ใจเย็นๆ ไว้");
    assert.equal(cleanModelText("ความเพียร�จะพาไป"), "ความเพียรจะพาไป");
    assert.equal(cleanModelText("ສະບາຍดี"), "ดี");
  });

  it("turns fullwidth punctuation into plain punctuation", () => {
    assert.equal(cleanModelText("ใจเย็น，แล้วรอ。"), "ใจเย็น, แล้วรอ ");
  });

  it("keeps line breaks", () => {
    assert.equal(cleanModelText("ก 乾\n\nข"), "ก \n\nข");
  });
});

describe("cleanStream", () => {
  it("cleans each chunk, skips chunks left empty and passes the usage through", async () => {
    async function* source() {
      yield "กวา";
      yield "乾";
      yield "เฉียน";
      return { tokensIn: 3, tokensOut: 4 };
    }
    const out: string[] = [];
    const s = cleanStream(source());
    let step = await s.next();
    while (!step.done) {
      out.push(step.value);
      step = await s.next();
    }
    assert.deepEqual(out, ["กวา", "เฉียน"]);
    assert.deepEqual(step.value, { tokensIn: 3, tokensOut: 4 });
  });
});
