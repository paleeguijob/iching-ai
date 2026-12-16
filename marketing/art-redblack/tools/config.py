# Promo clip for the อี้จิง Ai app, "เล่าเรื่องสไตล์ Art" (red/black pop-art), Gemini male voice.
# Claims come from docs/store/listing-th.md and docs/specs. Scenes: st_iching.py next to this file.
import sys
from pathlib import Path
HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
REPO = HERE.parents[2]
STYLE = 'iching'
SRC = str(REPO)
WHISPER = 'อี้จิงเอไอ คัมภีร์ กวา นักพรต เซียมซี โยนเหรียญ คำทำนาย ครับ'
SEGS = {}
CROP = ''
ART = 'frontend/core/resources/src/commonMain/composeResources/files/art/'
SHOT = 'docs/store/screenshots/ios/th/'
MEDIA = {
    'work': dict(p=ART + 'cat_work.png', size=(300, 300)),
    'love': dict(p=ART + 'cat_love.png', size=(320, 300)),
    'decide': dict(p=ART + 'cat_decision.png', size=(330, 380)),
    'puzzled': dict(p=ART + 'sage_puzzled.png', size=(560, 600)),
    'writing': dict(p=ART + 'sage_writing.png', size=(430, 470)),
    'cheer': dict(p=ART + 'sage_cheer.png', size=(400, 440), blob=1),
    'heads': dict(p=ART + 'coin_heads.png', size=(230, 230)),
    'tails': dict(p=ART + 'coin_tails.png', size=(230, 230)),
    'yang': dict(p=ART + 'hex_yang.png', size=(420, 80)),
    'cylinder': dict(p=ART + 'home_siamsi.png', size=(440, 560)),
    'icon': dict(p='docs/store/play-icon-512.png', size=(250, 250), r=56),
    's_home': dict(p=SHOT + '01-home.png', size=(370, 804), r=46),
    's_ask': dict(p=SHOT + '02-ask.png', size=(370, 804), r=46),
    's_card': dict(p=SHOT + '04-card.png', size=(370, 804), r=46),
    's_slip': dict(p=SHOT + '07-siamsi-slip.png', size=(370, 804), r=46),
}

BEATS = [
    dict(id='hook', sc='hook', src='มี|เรื่อง|ค้างใจ|/|ถาม|เพื่อน|10=สิบ|คน|/|ก็|ได้|10=สิบ|คำตอบ|/|ใช่ไหม|ครับ', v=dict(
        kicker='เรื่องที่ตัดสินใจไม่ได้สักที', title='ถาม 10 คน\nได้ 10 คำตอบ',
        picks=[('work', 'ค้างใจ', 235, 880, -8), ('love', 'เพื่อน', 835, 860, 7), ('decide', 'คำตอบ', 540, 900, -2)])),
    dict(id='book', sc='book', src='ลอง|ถาม|คัมภีร์|อี้จิง|/|ตำรา|จีน|/|อายุ|กว่า|3,000=สามพัน|ปี|ดู|ครับ', v={}),
    dict(id='ask', sc='ask', src='เปิด|แอป|/|พิมพ์|เรื่อง|ที่|อยากรู้|/|เช่น|/|ปีหน้า|ควร|เปลี่ยน|งาน|ใหม่|ดีไหม', v={}),
    dict(id='cast', sc='cast', src='แล้ว|โยน|3=สาม|เหรียญ|/|ให้ครบ|6=หก|ครั้ง|/|จะ|ได้|ภาพ|6=หก|เส้น|/|ที่|เรียกว่า|กวา', v={}),
    dict(id='read', sc='read', src='จากนั้น|นักพรต|AI=เอไอ|/|จะ|อธิบาย|ให้|เข้าใจ|ง่าย|/|โดย|อ้างอิง|จาก|ตัวบท|คัมภีร์', v={}),
    dict(id='siam', sc='siam', src='สาย|เซียมซี|ก็|มี|นะครับ|/|เขย่า|กระบอก|/|รับ|ใบ|พร้อม|คำแปล|ไทย', v={}),
    dict(id='notes', sc='notes', src='ข้อควรรู้|ครับ|/|คำทำนาย|สร้าง|โดย|AI=เอไอ|/|ไว้|เพื่อ|ความบันเทิง|/|และ|ทบทวน|ใจ|ตัวเอง', v=dict(
        rows=[('คำทำนายสร้างโดย AI', 'AI'), ('เพื่อความบันเทิง', 'บันเทิง'), ('ใช้ทบทวนใจตัวเอง', 'ทบทวน')])),
    dict(id='cta', sc='dl', src='แล้ว|คุณ|ล่ะ|/|มี|เรื่อง|ไหน|ค้างใจ|อยู่|/|โหลด|อี้จิง|AI=เอไอ|ฟรี|/|ได้|แล้ว|วันนี้|/|ทั้ง|App Store=แอปสโตร์|/|และ|Play Store=เพลย์สโตร์|ครับ', v={}),
]
