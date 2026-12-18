"""Rebuild local-only Bible and voice assets from the project root."""
from pathlib import Path
import hashlib
import json
import shutil
import subprocess
import sys
import tarfile
import urllib.request

PDF = Path("source/Bibbia_CEI_2008.pdf")
PDF_HASH = "d1ce24279cbc0a512a2efcf73e649ffd60fefb14672f92d0601c03dfb4583f0d"
VOICE = Path("source/voci")
BUNDLE = "sherpa-onnx-supertonic-3-tts-int8-2026-05-11"
MODEL = f"https://github.com/k2-fsa/sherpa-onnx/releases/download/tts-models/{BUNDLE}.tar.bz2"
FILES = {
    Path("app/libs/onnxruntime-android-1.23.2.aar"):
        "https://repo.maven.apache.org/maven2/com/microsoft/onnxruntime/onnxruntime-android/1.23.2/onnxruntime-android-1.23.2.aar",
    VOICE / "LICENSE-ORT.txt": "https://raw.githubusercontent.com/microsoft/onnxruntime/v1.23.2/LICENSE",
    VOICE / "LICENSE-Supertonic.txt": "https://huggingface.co/Supertone/supertonic-3/raw/main/LICENSE",
}
HASHES = {Path(p): h for p, h in json.loads(Path("tools/assets.json").read_text()).items()}


def verified(path, digest):
    return path.is_file() and hashlib.sha256(path.read_bytes()).hexdigest() == digest


def install(path, data):
    if hashlib.sha256(data).hexdigest() != HASHES[path]:
        raise ValueError(f"SHA-256 inatteso per {path}")
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_bytes(data)


def run(script):
    subprocess.run([sys.executable, f"tools/{script}.py"], check=True)


def main():
    if not verified(PDF, PDF_HASH):
        sys.exit(f"Occorre il PDF originale in {PDF} (SHA-256 {PDF_HASH}).")
    Path("tmp").mkdir(exist_ok=True)
    if not Path("app/src/main/assets/verses.tsv").exists():
        run("spans")
        run("extract")
    run("verify")
    run("links")
    for path, url in FILES.items():
        if not verified(path, HASHES[path]):
            print("Download", path, flush=True)
            with urllib.request.urlopen(url, timeout=120) as response:
                install(path, response.read())
    missing = {p for p, h in HASHES.items() if p not in FILES and not verified(p, h)}
    if missing:
        print("Download Supertonic 3 INT8", flush=True)
        archive = Path("tmp") / (BUNDLE + ".tar.bz2")
        with urllib.request.urlopen(MODEL, timeout=180) as response, archive.open("wb") as file:
            shutil.copyfileobj(response, file)
        wanted = {("LICENSE" if p.name == "LICENSE-esempio.txt" else p.name): p for p in missing}
        with tarfile.open(archive, "r|bz2") as bundle:
            for entry in bundle:
                name = Path(entry.name).name
                if entry.isfile() and name in wanted and entry.size < 100_000_000:
                    install(wanted.pop(name), bundle.extractfile(entry).read())
        if wanted:
            raise ValueError(f"File mancanti nel modello: {list(wanted)}")
    samples = [f"Voce-{k:02d}.wav" for k in (5, 10)]
    if not all((VOICE / name).is_file() for name in samples):
        run("provini")
        for name in samples:
            shutil.copyfile(Path("tmp/provini") / name, VOICE / name)
    run("italian")
    run("packs")
    print("Testo, modelli, licenze e quattro provini pronti.")


if __name__ == "__main__":
    main()
