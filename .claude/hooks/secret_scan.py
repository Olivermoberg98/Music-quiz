"""PostToolUse hook: flag hardcoded Spotify secrets/tokens in a file Claude just wrote or edited.

Reads the hook payload (JSON) on stdin. If the edited file looks like it contains a
client secret or OAuth token, prints a JSON "block" decision so Claude is told to
move it to an environment variable. Never prints the secret itself.
"""
import json
import os
import re
import sys

PATTERNS = [
    ("hardcoded client secret",
     re.compile(r"""(?i)client[_-]?secret\s*[:=]\s*['"][0-9a-f]{32}['"]""")),
    ("Spotify OAuth token cache (refresh_token)",
     re.compile(r'"refresh_token"\s*:\s*"[^"]{20,}"')),
    ("Spotify access token",
     re.compile(r"\bBQ[A-Za-z0-9_-]{100,}")),
]
MAX_BYTES = 2_000_000


def main() -> None:
    try:
        payload = json.load(sys.stdin)
    except ValueError:
        return
    tool_input = payload.get("tool_input") or {}
    path = tool_input.get("file_path") or (payload.get("tool_response") or {}).get("filePath")
    if not path or not os.path.isfile(path) or os.path.getsize(path) > MAX_BYTES:
        return
    try:
        with open(path, encoding="utf-8", errors="ignore") as f:
            lines = f.read().splitlines()
    except OSError:
        return

    hits = []
    for lineno, line in enumerate(lines, 1):
        for label, rx in PATTERNS:
            if rx.search(line):
                hits.append(f"line {lineno}: {label}")
    if not hits:
        return

    name = os.path.basename(path)
    reason = (
        f"Possible secret in {path} ({'; '.join(hits[:5])}). Do not hardcode Spotify "
        "secrets or tokens: read them from SPOTIPY_CLIENT_ID / SPOTIPY_CLIENT_SECRET "
        "environment variables, keep token caches gitignored, and do not echo the value."
    )
    print(json.dumps({
        "decision": "block",
        "reason": reason,
        "systemMessage": f"Secret scan: possible hardcoded secret in {name}",
    }))


if __name__ == "__main__":
    main()
