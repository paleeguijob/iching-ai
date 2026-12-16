# "เลือกการ์ด 1 ใบ: ไปต่อ หรือพอแค่นี้?" pick-a-card clip, same red/black Art look and Gemini male voice as ../art-redblack.
# Readings are cut down from description/dailyMessage of hexagrams 53, 52, 40 in backend/functions/data/hexagrams.json.
import sys
from pathlib import Path
HERE = Path(__file__).resolve().parent
sys.path[:0] = [str(HERE), str(HERE.parents[1] / 'art-redblack' / 'tools')]
REPO = HERE.parents[2]
STYLE = 'pick'
SRC = str(REPO)
SEGS = {}
CROP = ''
ART = 'frontend/core/resources/src/commonMain/composeResources/files/art/'
SHOT = 'docs/store/screenshots/ios/th/'
MEDIA = {
    'decide': dict(p=ART + 'cat_decision.png', size=(380, 430)),
    'puzzled': dict(p=ART + 'sage_puzzled.png', size=(500, 540)),
    'cheer': dict(p=ART + 'sage_cheer.png', size=(400, 440), blob=1),
    'searching': dict(p=ART + 'sage_searching.png', size=(400, 430)),
    'heads': dict(p=ART + 'coin_heads.png', size=(190, 190)),
    'yang': dict(p=ART + 'hex_yang.png', size=(420, 80)),
    'wind': dict(p=ART + 'tri_wind.png', size=(330, 270)),
    'mountain': dict(p=ART + 'tri_mountain.png', size=(330, 270)),
    'thunder': dict(p=ART + 'tri_thunder.png', size=(330, 270)),
    'icon': dict(p='docs/store/play-icon-512.png', size=(230, 230), r=52),
    's_cast': dict(p=SHOT + '03-cast.png', size=(325, 707), r=46),
}
CARDS = [
    dict(no=1, cn='漸', name='กวาเจี้ยน', pattern='001011'),
    dict(no=2, cn='艮', name='กวาเกิ้น', pattern='001001'),
    dict(no=3, cn='解', name='กวาเซี่ย', pattern='010100'),
]

BEATS = [
    dict(id='hook', sc='q', src='เรื่อง|ที่|ค้างใจ|คุณ|อยู่|ตอนนี้|/|ควร|ไปต่อ|/|หรือ|พอ|แค่นี้|ครับ'),
    dict(id='shuf', sc='shuffle', src='ผม|มี|การ์ด|อี้จิง|3=สาม|ใบ|/|นึกถึง|เรื่อง|นั้น|ไว้|ในใจ|/|แล้ว|ดู|ผม|สลับ|การ์ด|นะครับ'),
    dict(id='pick', sc='pick', src='เอาล่ะ|/|เลือก|มา|หนึ่งใบ|/|ใบที่|1,=หนึ่ง |2=สอง |หรือ|3=สาม'),
    dict(id='r1', sc='reveal', src='ใคร|เลือก|ใบที่|1=หนึ่ง|/|ได้|กวา|เจี้ยน|/|ต้นไม้|บน|ภูเขา|/|โต|ช้า|แต่|ราก|มั่นคง|/|เรื่อง|นี้|ไปต่อ|ได้|ครับ|/|แต่|ค่อย ๆ=ค่อยค่อย|ไป|ทีละขั้น|/|อย่า|เพิ่ง|รีบ|เอา|ผล', v=dict(
        card=0, bg='cream', icon='wind', theme=('ต้นไม้บนภูเขา', 'ต้นไม้'), big=('ไปต่อ', 'ไปต่อ'), rows=[('ค่อย ๆ ไปทีละขั้น', 'ทีละขั้น'), ('อย่าเพิ่งรีบเอาผล', 'รีบ')])),
    dict(id='r2', sc='reveal', src='ใบที่|2=สอง|/|กวา|เกิ้น|/|ภูเขา|ที่|ตั้ง|นิ่ง|/|ตอนนี้|ยัง|ไม่ต้อง|รีบ|ตัดสินใจ|/|พัก|ใจ|ให้|สงบ|ก่อน|/|แล้ว|ค่อย|ถาม|ตัวเอง|/|ว่า|เรื่อง|ไหน|ควร|พอ|แค่นี้', v=dict(
        card=1, bg='black', icon='mountain', theme=('ภูเขาที่ตั้งนิ่ง', 'ภูเขา'), big=('พักก่อน', 'พัก'), rows=[('ยังไม่ต้องรีบตัดสินใจ', 'ตัดสินใจ'), ('ถามใจ เรื่องไหนควรพอ', 'ถาม')])),
    dict(id='r3', sc='reveal', src='ใบที่|3=สาม|/|กวา|เซี่ย|/|ฟ้าใส|หลัง|พายุ|/|เรื่อง|ที่|ตึง|มานาน|/|ถึง|เวลา|คลี่คลาย|แล้ว|ครับ|/|ให้อภัย|แล้ว|เริ่มใหม่|/|ถ้า|มี|อะไร|ค้าง|อยู่|/|รีบ|จัดการ|ให้จบ', v=dict(
        card=2, bg='red', icon='thunder', theme=('ฟ้าใสหลังพายุ', 'ฟ้าใส'), big=('คลี่คลาย', 'คลี่คลาย'), rows=[('ให้อภัย แล้วเริ่มใหม่', 'ให้อภัย'), ('เรื่องค้าง รีบทำให้จบ', 'จัดการ')])),
    dict(id='cmt', sc='comment', src='คุณ|ได้|ใบ|ไหน|/|คอมเมนต์|บอก|ผม|หน่อย|นะครับ'),
    dict(id='cta', sc='own', src='แต่|ถ้า|อยาก|ถาม|เรื่อง|ของ|คุณเอง|/|โยนเหรียญ|ใน|แอป|/|อี้จิง|AI=เอไอ|ได้เลย|/|โหลด|ฟรี|/|ทั้ง|App Store=แอปสโตร์|/|และ|Play Store=เพลย์สโตร์|ครับ'),
]
