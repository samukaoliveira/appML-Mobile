#!/usr/bin/env python3
"""Create update metadata from a signed APK without publishing it."""
import argparse
import hashlib
import json
import re
import subprocess
from pathlib import Path
from urllib.parse import urlparse

def main():
    p = argparse.ArgumentParser()
    p.add_argument("apk", type=Path)
    p.add_argument("--url", required=True)
    p.add_argument("--previous-code", type=int, required=True)
    p.add_argument("--build-tools", type=Path, required=True)
    p.add_argument("--output", type=Path, default=Path("app_update.json"))
    args = p.parse_args()
    url = urlparse(args.url)
    if url.scheme != "https" or not url.hostname or url.username or url.password:
        p.error("A URL do APK deve usar HTTPS.")
    subprocess.run([str(args.build_tools / "apksigner"), "verify", str(args.apk)], check=True)
    info = subprocess.check_output([str(args.build_tools / "aapt2"), "dump", "badging", str(args.apk)], text=True)
    match = re.search(r"package: name='([^']+)' versionCode='(\d+)' versionName='([^']*)'", info)
    if not match or match.group(1) != "com.example.appml":
        p.error("Pacote ou versão inválidos.")
    code = int(match.group(2))
    if code <= args.previous_code:
        p.error("versionCode deve ser maior que o publicado.")
    digest = hashlib.sha256()
    with args.apk.open("rb") as f:
        for block in iter(lambda: f.read(1024 * 1024), b""):
            digest.update(block)
    args.output.write_text(json.dumps({"versionCode": code, "versionName": match.group(3),
        "apkUrl": args.url, "sha256": digest.hexdigest()}, indent=2) + "\n", encoding="utf-8")

if __name__ == "__main__":
    main()
