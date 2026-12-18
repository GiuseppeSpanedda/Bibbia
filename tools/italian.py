"""Build the Italian speech assets locally. The Bible never leaves the build directory."""
from pathlib import Path
import ctypes as c
import hashlib
import json
import os
import re
import shutil
import struct
import subprocess
import urllib.request

WORK = Path("tmp/mobile")
OUT = Path("source/italiano")
SRC = Path("app/src/main/java/it/giuseppe/bibbia")
FILES = json.loads(Path("tools/italian.json").read_text())
CLASSES = WORK / "classes"
JAR = WORK / "ort-desktop.jar"
CP = os.pathsep.join(map(str, (CLASSES, JAR)))


def valid(path, expected):
    if not path.is_file():
        return False
    with path.open("rb") as f:
        return hashlib.file_digest(f, "sha256").hexdigest() == expected


def fetch():
    for name, (url, digest) in FILES.items():
        dest = Path(name)
        if valid(dest, digest):
            continue
        print("Download", dest, flush=True)
        dest.parent.mkdir(parents=True, exist_ok=True)
        temp = dest.with_suffix(".part")
        with urllib.request.urlopen(url, timeout=180) as response, temp.open("wb") as target:
            shutil.copyfileobj(response, target)
        if not valid(temp, digest):
            raise ValueError(f"SHA-256 inatteso per {dest}")
        temp.replace(dest)


def compile_java(*files):
    subprocess.run(["javac", "-encoding", "UTF-8", "-cp", CP, "-d", CLASSES, *files], check=True)


def phonemizer():
    import espeakng_loader
    lib = espeakng_loader.load_library()
    if lib.espeak_Initialize(2, 0, espeakng_loader.get_data_path().encode(), 0) <= 0 or lib.espeak_SetVoiceByName(b"it"):
        raise RuntimeError("eSpeak NG italiano non disponibile")
    lib.espeak_TextToPhonemes.restype = c.c_char_p
    vocab = json.loads((WORK/"kokoro.json").read_text(encoding="utf-8"))["vocab"]
    def encode(line):
        fragments = []
        for part in re.split(r"([.,:;!?…]+|\b[Èè]\b)", line):
            if not part.strip():
                continue
            if part in ("è", "È"):
                fragments.append("ɛ")
            elif part[0] in ".,:;!?…":
                if fragments:
                    fragments[-1] += part
            else:
                raw = c.c_char_p(part.strip().encode("utf-8"))
                while raw.value:
                    ipa = lib.espeak_TextToPhonemes(c.byref(raw), 1, 2).decode("utf-8")
                    fragments.append(re.sub(r"\([a-z-]+\)", "", ipa))
        sounds = " ".join(" ".join(fragments).split())
        for old, new in (("tʃ","ʧ"),("dʒ","ʤ"),("ɪ","i"),("ʊ","u"),("g","ɡ"),("erbˈɔzi","erbˈozi")):
            sounds = sounds.replace(old,new)
        return bytes(vocab[x] for x in sounds if x in vocab)
    return encode


def segments():
    kokoro = phonemizer()
    compile_java(SRC/"Bible.java", SRC/"Pronunciation.java", "tools/VoiceText.java")
    subprocess.run(["java", "-cp", CP, "it.giuseppe.bibbia.VoiceText"], check=True)
    offsets, body = [], bytearray()
    count = 0
    for row in (WORK/"text.tsv").read_text(encoding="utf-8").splitlines():
        num, pos, text, hint = row.split("\t")
        if int(pos) == 0:
            assert int(num) == len(offsets)
            offsets.append(len(body))
        if text == "—":
            continue
        def clean(t):
            t = re.sub('[«»“”"()\\[\\]]', '', t).replace('’',"'").replace('–',',')
            t = re.sub(r"([.!?…])\s*[,;:]",r"\1",t).strip()
            if not t or t[-1] not in ".!?…":
                t = t.rstrip(" ,;:-—")+"."
            return t[:1].upper()+t[1:]
        ipa = kokoro(clean(hint))
        if not 1 <= len(ipa) <= 509:
            raise ValueError((num, pos, len(ipa)))
        body += struct.pack("<IH", int(pos), len(ipa)) + ipa
        count += 1
    assert len(offsets) == 35729
    offsets.append(len(body))
    with (OUT/"segments.bin").open("wb") as output:
        output.write(struct.pack(f"<{len(offsets)}I", *offsets))
        output.write(body)
    print(f"{count} segmenti vocali, incluse due frasi di anteprima.", flush=True)


def main():
    WORK.mkdir(exist_ok=True, parents=True)
    OUT.mkdir(exist_ok=True, parents=True)
    fetch()
    segments()
    compile_java(SRC/"ItalianVoice.java", "tools/VoiceDemo.java")
    subprocess.run(["java", "-cp", CP, "it.giuseppe.bibbia.VoiceDemo"], check=True)


if __name__ == "__main__":
    main()
