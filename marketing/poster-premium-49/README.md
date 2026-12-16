# โปสเตอร์ Premium 49 บาท

ใช้งานอยู่ (11 ธ.ค. 2026): `premium-49-v2.webp` / `premium-en-v2.webp` ภาพเหรียญยักษ์ (`assets/hero-b.png`)

- prompt ภาพ: `docs/design/poster-premium-v3-prompts.md` (รอบ 3 ที่ใช้อยู่) · รอบก่อน: `poster-premium-monthly-prompts.md`, `poster-premium-v2-prompts.md`
- `poster.html` จัดวางโปสเตอร์ 1080×1350 · `?lang=en` = ฉบับอังกฤษ (ไม่มีราคา) · `?hero=a` = ภาพรถไฟบนคัมภีร์ (ค่าเริ่มต้นในไฟล์คือ a ต้องใส่ `hero=b` สำหรับฉบับที่ใช้อยู่)

## สร้างภาพใหม่หลังแก้ `poster.html`

ตั้งชื่อไฟล์ใหม่ทุกครั้ง (เช่น `-v3`) แล้วเปลี่ยน `image` / `imageEn` ใน `config/runtime.poster` เพราะเครื่องผู้ใช้อาจเก็บภาพชื่อเดิมไว้ในแคช

```bash
cd marketing/poster-premium-49
C="/Applications/Google Chrome.app/Contents/MacOS/Google Chrome"
for l in th en; do "$C" --headless=new --hide-scrollbars --force-device-scale-factor=1 --window-size=1080,1350 --virtual-time-budget=4000 --allow-file-access-from-files --screenshot=$PWD/out-$l.png "file://$PWD/poster.html?lang=$l&hero=b"; done
cwebp -q 90 out-th.png -o ../../backend/hosting/public/content/posters/premium-49-v3.webp
cwebp -q 90 out-en.png -o ../../backend/hosting/public/content/posters/premium-en-v3.webp
```
