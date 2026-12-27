#!/usr/bin/env python3
"""Set GitHub Actions repository secrets via the REST API.

Usage:
    set_github_secret.py <owner/repo> NAME=VALUE [NAME2=VALUE2 ...]

Values are read from the command line arguments, encrypted with the repository
public key (libsodium sealed box) and uploaded. Nothing is written to disk.
"""
import base64
import json
import sys
import urllib.request

from nacl import encoding, public


def api(method, url, token, data=None):
    req = urllib.request.Request(url, method=method)
    req.add_header("Authorization", f"Bearer {token}")
    req.add_header("Accept", "application/vnd.github+json")
    req.add_header("X-GitHub-Api-Version", "2022-11-28")
    if data is not None:
        body = json.dumps(data).encode()
        req.add_header("Content-Type", "application/json")
        req.data = body
    with urllib.request.urlopen(req, timeout=60) as resp:
        raw = resp.read().decode()
        return json.loads(raw) if raw else {}


def main():
    token = os.environ.get("GITHUB_TOKEN", "")
    if not token:
        print("GITHUB_TOKEN is not set", file=sys.stderr)
        sys.exit(1)
    repo = sys.argv[1]
    pairs = []
    for arg in sys.argv[2:]:
        name, _, value = arg.partition("=")
        pairs.append((name, value))

    key_resp = api("GET", f"https://api.github.com/repos/{repo}/actions/secrets/public-key", token)
    key_id = key_resp["key_id"]
    public_key = public.PublicKey(key_resp["key"].encode(), encoding.Base64Encoder())

    for name, value in pairs:
        sealed = public.SealedBox(public_key).encrypt(value.encode())
        encrypted = base64.b64encode(sealed).decode()
        api("PUT", f"https://api.github.com/repos/{repo}/actions/secrets/{name}", token, {
            "encrypted_value": encrypted,
            "key_id": key_id,
        })
        print(f"secret set: {name}")


if __name__ == "__main__":
    import os
    main()
