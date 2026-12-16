#!/usr/bin/env python3
"""Generate the versioned Heimdall delivery files from reviewed source and published APKs."""

import argparse
from collections import Counter
from hashlib import sha256
import json
from pathlib import Path
import re
from urllib.request import Request, urlopen
from xml.etree import ElementTree as ET

ROOT = Path(__file__).resolve().parents[1]
GITHUB_SLUG = "mastercook777/Heimdall-AYN-Thor-Assistant"
CNB_RELEASES = "https://cnb.cool/heimdall-assistant/heimdall-community-profiles/-/releases/download"
GITHUB_RELEASES = f"https://github.com/{GITHUB_SLUG}/releases/download"
SOURCE = ROOT / "assistant/src/main/res/values"
MAX_PACK = 512 * 1024
FORMAT = re.compile(r"%(?:(\d+)\$)?([-#+ 0,(<]*)(?:\d*)(?:\.\d+)?([a-zA-Z%])")
ESCAPE = re.compile(r"\\(u[0-9a-fA-F]{4}|.)", re.S)


def android_text(node):
    # Use plain texts. Styled resources continue to be read from the APK.
    if len(node):
        return None
    text = (node.text or "").strip()
    if text.startswith(("@", "?")):
        return None
    if text.startswith('"') and text.endswith('"'):
        text = text[1:-1]

    def decode(match):
        value = match[1]
        if value.startswith("u") and len(value) == 5:
            return chr(int(value[1:], 16))
        return {"n": "\n", "t": "\t", "r": "\r"}.get(value, value)

    return ESCAPE.sub(decode, text)


def resources(directory):
    strings, plurals, omitted = {}, {}, set()
    for path in sorted(directory.glob("*.xml")):
        for node in ET.parse(path).getroot():
            if node.tag not in {"string", "plurals"}:
                continue
            key = node.attrib["name"]
            if key in strings or key in plurals or key in omitted:
                raise ValueError(f"Duplicate resource {key} in {path}")
            if node.get("translatable") == "false":
                omitted.add(key)
                continue
            if node.tag == "string":
                value = android_text(node)
                if value is None:
                    omitted.add(key)
                elif node.get("formatted") == "false":
                    strings[key] = (value, False)
                else:
                    strings[key] = (value, True)
            else:
                values = {element.attrib["quantity"]: android_text(element) for element in node}
                if len(values) != len(node):
                    raise ValueError(f"Duplicate plural forms for {key}")
                if "other" not in values:
                    raise ValueError(f"Missing 'other' plural form for {key}")
                if any(value is None for value in values.values()):
                    omitted.add(key)
                else:
                    plurals[key] = values
    return strings, plurals, omitted


def placeholders(text):
    position = 0
    last = 0
    result = Counter()
    for match in FORMAT.finditer(text):
        index, flags, kind = match.groups()
        if kind in ("%", "n") or kind not in "bBhHsScCdoxXeEfgGaA":
            continue
        if index:
            last = int(index)
        elif "<" not in flags:
            position += 1
            last = position
        result[last, kind.lower()] += 1
    return result


def encode(value):
    return (json.dumps(value, ensure_ascii=False, indent=2, sort_keys=True) + "\n").encode("utf-8")


def build_language(args):
    if (not re.fullmatch(r"[a-z]{2,3}(?:-[A-Za-z0-9]{2,8})*", args.tag)
            or not args.label.strip() or len(args.label) > 60
            or args.revision < 1 or args.min_code < 1 or args.max_code < args.min_code):
        raise ValueError("Invalid language tag, label, revision or app version range")
    source_strings, source_plurals, source_omitted = resources(SOURCE)
    strings, plurals, omitted = resources(args.translations)
    missing = (source_strings.keys() - strings.keys()) | (source_plurals.keys() - plurals.keys())
    extra = (strings.keys() | plurals.keys()) - (
        source_strings.keys() | source_plurals.keys() | source_omitted)
    if missing or extra:
        raise ValueError(f"Missing keys: {sorted(missing)}; extra keys: {sorted(extra)}")
    pack_strings = {}
    for key, (original, formatted) in source_strings.items():
        translation = strings[key][0]
        if not translation.strip() and not original.strip():
            continue
        if not translation.strip() or (formatted and placeholders(original) != placeholders(translation)):
            raise ValueError(f"Invalid string or format parameters for {key}")
        pack_strings[key] = translation
    pack_plurals = {}
    for key, source_forms in source_plurals.items():
        forms = plurals[key]
        for category, translation in forms.items():
            if category not in ("zero", "one", "two", "few", "many", "other"):
                raise ValueError(f"Unknown plural category {category}")
            if placeholders(translation) != placeholders(source_forms.get(category, source_forms["other"])):
                raise ValueError(f"Invalid format parameters for {key}/{category}")
        pack_plurals[key] = forms
    header = {"tag": args.tag, "label": args.label, "revision": args.revision,
              "minVersionCode": args.min_code, "maxVersionCode": args.max_code}
    data = encode({"schema": 1, **header, "strings": pack_strings, "plurals": pack_plurals})
    if len(data) > MAX_PACK:
        raise ValueError("Language pack is larger than the Android limit")
    catalog_file = args.out / "languages/catalog.json"
    catalog = json.loads(catalog_file.read_text(encoding="utf-8")) if catalog_file.exists() else {
        "schema": 1, "languages": []}
    if catalog["schema"] != 1:
        raise ValueError("Unsupported language catalog version")
    entry = {**header, "size": len(data), "sha256": sha256(data).hexdigest()}
    pack = args.out / "languages" / args.tag / f"{args.revision}.json"
    if pack.exists() and pack.read_bytes() != data:
        raise ValueError("A language pack revision is immutable; choose a new revision")
    updated = []
    for previous in catalog["languages"]:
        overlap = (previous["tag"] == args.tag and previous["minVersionCode"] <= args.max_code
                   and previous["maxVersionCode"] >= args.min_code)
        if overlap and previous != entry and previous["revision"] >= args.revision:
            raise ValueError("New language revisions must increase for overlapping app versions")
        if not overlap:
            updated.append(previous)
        else:
            if previous["minVersionCode"] < args.min_code:
                updated.append({**previous, "maxVersionCode": args.min_code - 1})
            if previous["maxVersionCode"] > args.max_code:
                updated.append({**previous, "minVersionCode": args.max_code + 1})
    catalog["languages"] = sorted(updated + [entry], key=lambda item: (
        item["tag"], item["minVersionCode"]))
    encoded_catalog = encode(catalog)
    if len(catalog["languages"]) > 32 or len(encoded_catalog) > 32 * 1024:
        raise ValueError("Language catalog is larger than the Android limit")
    pack.parent.mkdir(parents=True, exist_ok=True)
    pack.write_bytes(data)
    catalog_file.write_bytes(encoded_catalog)
    print(f"{args.tag} r{args.revision}: {len(pack_strings)} strings, {len(pack_plurals)} plurals, {len(data)} bytes")


def network(url):
    request = Request(url, headers={"User-Agent": "Heimdall delivery verification", "Accept-Encoding": "identity"})
    return urlopen(request, timeout=45)


def verify_download(url, expected_size, expected_hash):
    count = 0
    checksum = sha256()
    with network(url) as response:
        if not response.url.startswith("https://"):
            raise ValueError("APK download requires HTTPS")
        while chunk := response.read(1024 * 1024):
            count += len(chunk)
            if count > expected_size:
                raise ValueError(f"Unexpected download size from {url}")
            checksum.update(chunk)
    if count != expected_size or checksum.hexdigest() != expected_hash:
        raise ValueError(f"Published APK size or SHA-256 differs at {url}")


def build_update(args):
    tag = args.tag
    if not re.fullmatch(r"v\d+\.\d+\.\d+-alpha\.[1-9]\d*", tag):
        raise ValueError("Expected an immutable versioned Alpha tag")
    asset_name = f"heimdall-{tag}.apk"
    with network(f"https://api.github.com/repos/{GITHUB_SLUG}/releases/tags/{tag}") as response:
        release = json.load(response)
    if release.get("draft") or not release.get("prerelease") or not release.get("immutable"):
        raise ValueError("GitHub Alpha must be published and immutable")
    assets = {asset["name"]: asset for asset in release["assets"]}
    if set(assets) != {asset_name, "SHA256SUMS.txt"}:
        raise ValueError("Published Alpha does not have the expected verified asset set")
    asset = assets[asset_name]
    digest = asset.get("digest", "")
    size = asset["size"]
    if not re.fullmatch(r"sha256:[a-f0-9]{64}", digest) or not (0 < size <= 512 * 1024 * 1024):
        raise ValueError("Published APK lacks valid asset integrity metadata")
    with network(f"https://raw.githubusercontent.com/{GITHUB_SLUG}/{tag}/version.properties") as response:
        version = dict(line.split("=", 1) for line in response.read().decode().splitlines()
                       if line and not line.startswith("#"))
    code = int(version["VERSION_CODE"])
    if code < 1 or version["VERSION_NAME"] != tag[1:]:
        raise ValueError("Tag version metadata mismatch")
    expected_hash = digest.removeprefix("sha256:")
    verify_download(f"{GITHUB_RELEASES}/{tag}/{asset_name}", size, expected_hash)
    verify_download(f"{CNB_RELEASES}/{tag}/{asset_name}", size, expected_hash)
    notes = json.loads(args.notes.read_text(encoding="utf-8"))
    if ("en" not in notes or len(notes) > 32
            or any(not isinstance(note, str) or not note.strip() or len(note) > 2500
                   for note in notes.values())):
        raise ValueError("Expected bounded plain-text notes by language, including en")
    path = args.out / "updates/alpha.json"
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_bytes(encode({"schema": 1, "channel": "alpha", "packageName": "com.mastercook777.heimdall",
                            "versionCode": code, "versionName": tag[1:], "size": size,
                            "sha256": expected_hash, "notes": notes}))
    print(f"{tag}: GitHub and CNB downloads match {expected_hash}; staged {path}")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    sub = parser.add_subparsers(required=True)
    language = sub.add_parser("language")
    language.add_argument("--tag", required=True)
    language.add_argument("--label", required=True)
    language.add_argument("--revision", type=int, required=True)
    language.add_argument("--min-code", type=int, required=True)
    language.add_argument("--max-code", type=int, required=True)
    language.add_argument("--translations", type=Path, required=True)
    language.add_argument("--out", type=Path, required=True)
    language.set_defaults(run=build_language)
    update = sub.add_parser("update")
    update.add_argument("--tag", required=True)
    update.add_argument("--notes", type=Path, required=True)
    update.add_argument("--out", type=Path, required=True)
    update.set_defaults(run=build_update)
    args = parser.parse_args()
    try:
        args.run(args)
    except (OSError, ValueError, KeyError) as error:
        parser.exit(1, f"{error}\n")


if __name__ == "__main__":
    main()
