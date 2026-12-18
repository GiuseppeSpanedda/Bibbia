"""Stage just the four offline narrators in the APK asset directory."""
from pathlib import Path
import shutil
import struct
import subprocess
import imageio_ffmpeg

SOURCE = Path("source")
BASE = SOURCE / "four"
CORE = ["Bibbia_CEI_2008.pdf", "italiano/segments.bin", "italiano/model_quantized.onnx",
        "italiano/if_sara.bin", "italiano/im_nicola.bin", "italiano/LICENSE-Kokoro.txt",
        "voci/LICENSE-Supertonic.txt", "voci/LICENSE-ORT.txt", "voci/LICENSE-esempio.txt",
        "voci/unicode_indexer.bin"] + ["voci/"+graph+".int8.onnx" for graph in
        ("duration_predictor", "text_encoder", "vector_estimator", "vocoder")]


def profiles():
    # The original contains two float32 tensors, timbre and duration, for ten speakers.
    data = (SOURCE / "voci/voice.bin").read_bytes()
    assert struct.unpack_from("<6Q", data) == (10, 50, 256, 10, 8, 16)
    tone, timing = 50*256*4, 8*16*4
    assert len(data) == 48 + 10*(tone + timing)
    for n in (5, 10):
        start = 48 + (n-1)*tone
        offset = 48 + 10*tone + (n-1)*timing
        yield f"voci/Voce-{n:02}.bin", data[start:start+tone] + data[offset:offset+timing]


def main():
    for entry in CORE:
        (BASE / entry).parent.mkdir(parents=True, exist_ok=True)
        shutil.copyfile(SOURCE / entry, BASE / entry)
    for entry, data in profiles():
        (BASE / entry).write_bytes(data)
    ffmpeg = imageio_ffmpeg.get_ffmpeg_exe()
    for entry in ("voci/Voce-05", "voci/Voce-10", "italiano/Nicola", "italiano/Sara"):
        subprocess.run([ffmpeg, "-v", "error", "-y", "-i", str(SOURCE/(entry+".wav")),
                        "-ac", "1", "-ar", "24000", "-c:a", "libvorbis", "-q:a", "4",
                        str(BASE/(entry+".ogg"))], check=True)
    print("Quattro voci e relative anteprime incluse.")


if __name__ == "__main__":
    main()
