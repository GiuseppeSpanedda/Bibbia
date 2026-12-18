"""Build the optional offline chat engine for 64-bit Android. Run from the project root."""
from pathlib import Path
import hashlib, os, shutil, subprocess, sys, urllib.request, zipfile

sdk = Path(os.environ["ANDROID_HOME"]).resolve()
ndk = sdk / "ndk/27.1.12297006"
cmake = sdk / "cmake/3.22.1/bin"
suffix = ".exe" if os.name == "nt" else ""
archive = Path("tmp/llama-b6500.zip")
archive.parent.mkdir(exist_ok=True)
if not archive.exists():
    with urllib.request.urlopen("https://codeload.github.com/ggml-org/llama.cpp/zip/refs/tags/b6500", timeout=120) as r:
        archive.write_bytes(r.read())
if hashlib.sha256(archive.read_bytes()).hexdigest() != "0ef1b128945db9e0efa587f4e4c2ae45fee09c47dc3c4be06469b5148ac43207":
    raise ValueError("Archivio llama.cpp non valido")
with zipfile.ZipFile(archive) as z:
    if not Path("tmp/llama.cpp-b6500/CMakeLists.txt").exists():
        z.extractall("tmp")
for abi in sys.argv[1:] or ("arm64-v8a", "x86_64"):
    assert abi in ("arm64-v8a", "x86_64")
    build = Path("tmp") / ("native-" + abi)
    exe = cmake / ("cmake"+suffix)
    subprocess.run([exe,"-S","app/src/main/cpp","-B",build,"-G","Ninja",
        "-DCMAKE_MAKE_PROGRAM="+(cmake/("ninja"+suffix)).as_posix(),
        "-DCMAKE_TOOLCHAIN_FILE="+(ndk/"build/cmake/android.toolchain.cmake").as_posix(),
        "-DANDROID_PLATFORM=android-26","-DANDROID_ABI="+abi,
        "-DANDROID_STL=c++_static","-DANDROID_SUPPORT_FLEXIBLE_PAGE_SIZES=ON",
        "-DCMAKE_BUILD_TYPE=Release"],check=True)
    subprocess.run([exe,"--build",build,"--target","study","--parallel","6"],check=True)
    dest = Path("app/libs/ai") / abi
    dest.mkdir(parents=True,exist_ok=True)
    shutil.copyfile(build/"libstudy.so",dest/"libstudy.so")
