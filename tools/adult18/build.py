#!/usr/bin/env python3
"""Builds app/src/main/res/raw/adult18.bin: a compact fingerprint list of adult domains.

Sources (both permissively licensed), downloaded by you into any folder:
  StevenBlack/hosts  alternates/porn-only/hosts   (MIT)
  blocklistproject/Lists  porn.txt                (Unlicense)
Usage:  python3 build.py porn-only.hosts porn.txt
Only 40-bit SHA-256 fingerprints are shipped, never the names. Format: "SCAD", k, count, Golomb-Rice gaps.
"""
import hashlib, os, re, struct, sys

# Mainstream sites, shared hosting parents and dating apps that must never be closed by the list.
ALLOW = set("""
google.com youtube.com reddit.com redd.it twitter.com x.com instagram.com facebook.com whatsapp.com wikipedia.org
amazon.com amazon.in flipkart.com linkedin.com github.com github.io gitlab.io blogspot.com wordpress.com tumblr.com
medium.com substack.com vercel.app netlify.app pages.dev workers.dev web.app firebaseapp.com herokuapp.com
cloudfront.net amazonaws.com googleusercontent.com b-cdn.net in.net eu.cc co.in org.in 51.la
yandex.by yandex.ru yandex.com kinopoisk.ru cosmopolitan.com ekstrabladet.dk character.ai xiaohongshu.com
opensea.io match.com badoo.com gotinder.com tinder.com grindr.com bumble.com dmm.com suruga-ya.jp
pinterest.com quora.com telegram.org t.me discord.com vimeo.com dailymotion.com imgur.com flickr.com
paypal.com apple.com microsoft.com netflix.com hotstar.com primevideo.com spotify.com twitch.tv
""".split())

def read(path):
    out = set()
    with open(path, encoding="utf-8", errors="ignore") as f:
        for line in f:
            line = line.strip().lower()
            if not line or line.startswith("#"):
                continue
            p = line.split()
            d = p[1] if len(p) > 1 and p[0] in ("0.0.0.0", "127.0.0.1") else p[0]
            if d.startswith("*."):
                d = d[2:]
            if d.startswith("www."):
                d = d[4:]
            d = d.strip(".")
            if "." in d and re.fullmatch(r"[a-z0-9._\-]+", d) and d not in ("0.0.0.0", "localhost.localdomain"):
                out.add(d)
    return out

def name_rules_catch(d):
    """The app already closes these by name (see Adult.java), so they need no fingerprint."""
    labels = d.split(".")
    return labels[-1] in ("xxx", "porn", "adult", "sex", "sexy") or any(
        s in l for l in labels for s in ("porn", "hentai", "xvideos", "xnxx", "xhamster"))

def main():
    all_ = set()
    for p in sys.argv[1:]:
        all_ |= read(p)
    risky = all_ - ALLOW
    keep = set()
    for d in risky:
        parts = d.split(".")
        parents = {".".join(parts[i:]) for i in range(1, len(parts) - 1)}
        if name_rules_catch(d) or not parents.isdisjoint(risky):
            continue
        keep.add(d)
    values = sorted({int.from_bytes(hashlib.sha256(d.encode()).digest()[:5], "big") for d in keep})
    n = len(values)
    k = max(1, int((2 ** 40 / n) * 0.693).bit_length() - 1)
    out, acc, bits, prev = bytearray(), 0, 0, 0
    def put(v, w):
        nonlocal acc, bits
        acc = (acc << w) | v
        bits += w
        while bits >= 8:
            bits -= 8
            out.append((acc >> bits) & 255)
        acc &= (1 << bits) - 1
    for v in values:
        gap, prev = v - prev, v
        q = gap >> k
        while q >= 30:
            put((1 << 30) - 1, 30)
            q -= 30
        put((1 << (q + 1)) - 2, q + 1)
        put(gap & ((1 << k) - 1), k)
    if bits:
        out.append((acc << (8 - bits)) & 255)
    dest = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "app", "src", "main", "res", "raw", "adult18.bin")
    with open(dest, "wb") as f:
        f.write(b"SCAD" + struct.pack(">BI", k, n) + bytes(out))
    print(f"read {len(all_)}, shipped {n}, k={k}, {os.path.getsize(dest)} bytes")

if __name__ == "__main__":
    main()
