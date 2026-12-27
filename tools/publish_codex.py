#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""发布图鉴热更新资源包到 GitHub prerelease（标签 codex-bundle）。

注意：使用 --prerelease 标记，绝不干扰 /releases/latest 的 APK 更新检测！

用法：
    python tools/publish_codex.py --version 2 --notes "优化 3D 浮雕光影"
    python tools/publish_codex.py --version 2 --min-app 1.14.0 --notes "xxx"
"""
import argparse
import hashlib
import json
import os
import subprocess
import sys
import zipfile

REPO_ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC_DIR = os.path.join(REPO_ROOT, "web-codex")
ASSETS_DIR = os.path.join(REPO_ROOT, "app", "src", "main", "assets", "web", "codex")
TAG = "codex-bundle"
REPO = "david0702/studyclock"


def sha256(path):
    h = hashlib.sha256()
    with open(path, "rb") as f:
        for chunk in iter(lambda: f.read(1 << 16), b""):
            h.update(chunk)
    return h.hexdigest()


def sync_and_zip(version, min_app, notes, out_dir):
    # 更新 web-codex/bundle.json 与 app.js 里的 BUNDLE_VERSION
    bundle_json = os.path.join(SRC_DIR, "bundle.json")
    with open(bundle_json, "w", encoding="utf-8", newline="\n") as f:
        json.dump(
            {
                "bundleId": "codex",
                "bundleVersion": version,
                "minAppVersion": min_app,
                "notes": notes,
            },
            f,
            ensure_ascii=False,
            indent=2,
        )
        f.write("\n")

    app_js = os.path.join(SRC_DIR, "app.js")
    text = open(app_js, encoding="utf-8").read()
    import re
    new_text = re.sub(r"const BUNDLE_VERSION = \d+;", f"const BUNDLE_VERSION = {version};", text, count=1)
    with open(app_js, "w", encoding="utf-8", newline="\n") as f:
        f.write(new_text)

    # 打包 zip（仅根目录平铺文件，无嵌套文件夹）
    os.makedirs(out_dir, exist_ok=True)
    zip_path = os.path.join(out_dir, "codex-bundle.zip")
    with zipfile.ZipFile(zip_path, "w", compression=zipfile.ZIP_DEFLATED) as zf:
        for name in sorted(os.listdir(SRC_DIR)):
            full = os.path.join(SRC_DIR, name)
            if os.path.isfile(full):
                zf.write(full, arcname=name)

    digest = sha256(zip_path)
    size = os.path.getsize(zip_path)
    manifest = {
        "bundleId": "codex",
        "bundleVersion": version,
        "minAppVersion": min_app,
        "notes": notes,
        "zipUrl": f"https://github.com/{REPO}/releases/download/{TAG}/codex-bundle.zip",
        "sha256": digest,
        "size": size,
    }
    manifest_path = os.path.join(out_dir, "codex-manifest.json")
    with open(manifest_path, "w", encoding="utf-8", newline="\n") as f:
        json.dump(manifest, f, ensure_ascii=False, indent=2)
        f.write("\n")

    return zip_path, manifest_path, digest, size


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--version", type=int, required=True)
    ap.add_argument("--min-app", default="1.14.0")
    ap.add_argument("--notes", default="")
    ap.add_argument("--local-only", action="store_true")
    ap.add_argument("--out-dir", default=os.path.join(os.environ.get("TEMP", "."), "codex-dist"))
    args = ap.parse_args()

    notes = args.notes or f"图鉴热更新 v{args.version}"
    zip_path, manifest_path, digest, size = sync_and_zip(args.version, args.min_app, notes, args.out_dir)
    print(f"Packed {zip_path} ({size} bytes, sha256={digest})")

    if args.local_only:
        return

    notes_file = os.path.join(args.out_dir, "notes.md")
    with open(notes_file, "w", encoding="utf-8", newline="\n") as f:
        f.write(notes + "\n")

    exists = subprocess.run(["gh", "release", "view", TAG], cwd=REPO_ROOT, capture_output=True, text=True)
    if exists.returncode == 0:
        subprocess.run(["gh", "release", "upload", TAG, zip_path, manifest_path, "--clobber"], cwd=REPO_ROOT, check=True)
        subprocess.run(["gh", "release", "edit", TAG, "--prerelease", "--notes-file", notes_file], cwd=REPO_ROOT, check=True)
    else:
        subprocess.run(
            ["gh", "release", "create", TAG, zip_path, manifest_path, "--prerelease", "--title", f"图鉴热更新 v{args.version}", "--notes-file", notes_file],
            cwd=REPO_ROOT,
            check=True,
        )
    print(f"Published prerelease: https://github.com/{REPO}/releases/tag/{TAG}")


if __name__ == "__main__":
    try:
        sys.stdout.reconfigure(encoding="utf-8", errors="replace")
    except Exception:
        pass
    main()
