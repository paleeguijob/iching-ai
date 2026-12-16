"""Gemini TTS for clip/voice/script.txt. Key from GEMINI_API_KEY.  python make_voice.py <out.wav> [voice]"""
import base64, json, os, re, sys, urllib.request, urllib.error, wave
from pathlib import Path
MODEL = "gemini-3.8-flash-tts"
STYLE = ("Read the Thai script below aloud, and only the script. Natural, fluent Central Thai, a warm young Thai man telling a story to a friend: "
         "calm, inviting, a little mysterious, conversational rhythm, lively social-video pace, no long pauses.\n\n")
text = (Path(__file__).resolve().parents[1] / "clip/voice/script.txt").read_text().strip()
out = sys.argv[1]; voice = sys.argv[2] if len(sys.argv) > 2 else "Achird"
body = {"contents": [{"parts": [{"text": STYLE + text}]}],
        "generationConfig": {"responseModalities": ["AUDIO"], "speechConfig": {"voiceConfig": {"prebuiltVoiceConfig": {"voiceName": voice}}}}}
req = urllib.request.Request(f"https://generativelanguage.googleapis.com/v1beta/models/{MODEL}:generateContent", data=json.dumps(body).encode(),
                             headers={"Content-Type": "application/json", "x-goog-api-key": os.environ["GEMINI_API_KEY"]})
try: d = json.load(urllib.request.urlopen(req, timeout=180))
except urllib.error.HTTPError as e: sys.exit(f"{e.code} {e.read().decode()[:600]}")
part = next(p["inlineData"] for p in d["candidates"][0]["content"]["parts"] if "inlineData" in p)
raw = base64.b64decode(part["data"]); rate = int((re.search(r"rate=(\d+)", part["mimeType"]) or [0, 24000])[1])
if raw[:4] == b"RIFF": open(out, "wb").write(raw)
else:
    with wave.open(out, "wb") as w: w.setnchannels(1); w.setsampwidth(2); w.setframerate(rate); w.writeframes(raw)
print(out, part["mimeType"], d.get("usageMetadata"))
