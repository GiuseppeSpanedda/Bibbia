"""Assemble the small APK input and two verified, memory-mappable offline packs."""
from pathlib import Path
import hashlib
import shutil
import subprocess
import imageio_ffmpeg

SOURCE = Path("source")
BASE = SOURCE / "light"
PACKS = Path("Consegna/Pacchetti")
BUNDLES = {
    "Classiche": ["voci/"+graph+".int8.onnx" for graph in
                  ("duration_predictor", "text_encoder", "vector_estimator", "vocoder")]
                 + ["voci/unicode_indexer.bin", "voci/voice.bin"],
    "Giovanni-Anna": ["italiano/"+graph+".onnx" for graph in
                      ("text_conditioner", "flow_lm_main_int8", "flow_lm_flow", "mimi_decoder")]
                     + ["italiano/giovanni.bin", "italiano/anna.bin"],
}
CORE = ["Bibbia_CEI_2008.pdf", "italiano/segments.bin", "italiano/model_quantized.onnx",
        "italiano/if_sara.bin", "italiano/im_nicola.bin", "italiano/LICENSE-Kokoro.txt",
        "italiano/LICENSE-Pocket.txt", "voci/LICENSE-Supertonic.txt", "voci/LICENSE-ORT.txt",
        "voci/LICENSE-esempio.txt"]


def pack(name, files):
    path = PACKS / (name+".bin")
    digest = hashlib.sha256()
    rows = []
    with path.with_suffix(".part").open("wb") as target:
        for entry in files:
            src = SOURCE / entry
            padding = bytes(-target.tell() % 16384)
            target.write(padding)
            digest.update(padding)
            rows.append(f"{src.name}={target.tell()},{src.stat().st_size}")
            with src.open("rb") as stream:
                while data := stream.read(1024 * 1024):
                    target.write(data)
                    digest.update(data)
    path.with_suffix(".part").replace(path)
    rows += [f"bytes={path.stat().st_size}", f"sha256={digest.hexdigest()}"]
    (BASE / (name+".properties")).write_text("\n".join(rows)+"\n", encoding="ascii", newline="\n")
    print(path, path.stat().st_size, digest.hexdigest())


def main():
    PACKS.mkdir(parents=True, exist_ok=True)
    for entry in CORE:
        (BASE / entry).parent.mkdir(parents=True, exist_ok=True)
        shutil.copyfile(SOURCE / entry, BASE / entry)
    for name, files in BUNDLES.items():
        pack(name, files)
    ffmpeg = imageio_ffmpeg.get_ffmpeg_exe()
    previews = [f"voci/Voce-{n:02}" for n in range(1,11)]
    previews += ["italiano/"+name for name in ("Nicola","Sara","Giovanni","Anna")]
    for entry in previews:
        subprocess.run([ffmpeg, "-v", "error", "-y", "-i", str(SOURCE/(entry+".wav")),
                        "-ac", "1", "-ar", "24000", "-c:a", "libvorbis", "-q:a", "4",
                        str(BASE/(entry+".ogg"))], check=True)
    print("14 anteprime incluse nella versione leggera.")


if __name__ == "__main__":
    main()
