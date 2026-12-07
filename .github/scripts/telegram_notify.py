#!/usr/bin/env python3
"""Publish CI and release APK notifications to a Telegram channel."""

from __future__ import annotations

import argparse
import hashlib
import html
import json
import os
import re
import sys
import time
import urllib.error
import urllib.request
import uuid
from pathlib import Path

from release_common import ReleaseError, git, is_ancestor, resolve_github_repository

CAPTION_LIMIT = 1000
MAX_CI_COMMITS = 6
MAX_RETRIES = 3
MD_LINK_RE = re.compile(r"\[([^\]]+)\]\((https?://[^)\s]+)\)")
MD_CODE_RE = re.compile(r"`([^`]+)`")
ZERO_SHA = "0" * 40


def file_sha256(path: Path) -> str:
    digest = hashlib.sha256()
    with path.open("rb") as handle:
        while chunk := handle.read(65536):
            digest.update(chunk)
    return digest.hexdigest()


def truncate_text(text: str, max_len: int) -> str:
    if max_len <= 0:
        return ""
    if len(text) <= max_len:
        return text
    if max_len == 1:
        return "…"
    return text[: max_len - 1].rstrip() + "…"


def fit_lines_into_budget(lines: list[str], budget: int, overflow_line: str | None = None) -> list[str]:
    if budget <= 0 or not lines:
        return []
    kept: list[str] = []
    used = 0
    for idx, line in enumerate(lines):
        sep = 1 if kept else 0
        need = sep + len(line)
        remaining_after = len(lines) - idx - 1
        reserve = (1 + len(overflow_line)) if (overflow_line and remaining_after > 0) else 0
        if used + need + reserve <= budget:
            kept.append(line)
            used += need
        else:
            if not kept:
                max_single = budget - (1 + len(overflow_line) if overflow_line else 0)
                if max_single > 4:
                    kept.append(truncate_text(line, max_single))
            if overflow_line and len(kept) < len(lines):
                while kept and kept[-1].startswith("<b>") and kept[-1].endswith("</b>"):
                    kept.pop()
                kept.append(overflow_line)
            break
    return kept


def format_ci_commits(repo: str, before_sha: str | None) -> tuple[list[str], str]:
    head_sha = git("rev-parse", "HEAD")
    head_short = head_sha[:7]
    commit_url = f"https://github.com/{repo}/commit/{head_sha}"

    shas: list[str] = []
    compare_url = commit_url
    if before_sha and before_sha != ZERO_SHA and is_ancestor(before_sha, "HEAD"):
        rev_list = git("rev-list", "--no-merges", f"{before_sha}..HEAD", check=False)
        shas = [s for s in rev_list.splitlines() if s]
        if len(shas) > 1:
            compare_url = f"https://github.com/{repo}/compare/{before_sha[:7]}...{head_short}"

    if not shas:
        shas = [head_sha]

    total = len(shas)
    lines: list[str] = []
    for sha in shas[:MAX_CI_COMMITS]:
        raw = git("show", "-s", "--format=%h%x00%s%x00%an", sha)
        short, subject, author = (raw.split("\x00", 2) + ["", "", ""])[:3]
        url = f"https://github.com/{repo}/commit/{sha}"
        safe_subject = html.escape(truncate_text(subject.strip(), 88))
        safe_author = html.escape(author.strip())
        lines.append(f'• <a href="{html.escape(url)}">{html.escape(short)}</a> {safe_subject} ({safe_author})')

    if total > MAX_CI_COMMITS:
        lines.append(f"• … and {total - MAX_CI_COMMITS} more commit(s)")
    return lines, compare_url


def build_ci_caption(
    apk_path: Path,
    version_name: str,
    version_code: str,
    repo: str,
    before_sha: str | None,
) -> tuple[str, str]:
    sha256 = file_sha256(apk_path)
    commit_lines, primary_url = format_ci_commits(repo, before_sha)

    header = (
        f"<b>ViPER4Android CI Build</b>\n"
        f"Version: <code>{html.escape(version_name)}</code> (<code>{html.escape(version_code)}</code>)"
    )
    footer = f"SHA-256: <code>{sha256}</code>"
    body_budget = CAPTION_LIMIT - len(header) - len(footer) - 4

    # Measure plain length conservatively; HTML anchor wrappers add overhead on top of visible text.
    kept_lines: list[str] = []
    used = 0
    for line in commit_lines:
        sep = 1 if kept_lines else 0
        if used + sep + len(line) <= body_budget:
            kept_lines.append(line)
            used += sep + len(line)
        else:
            break

    if not kept_lines and commit_lines:
        head_short = git("rev-parse", "--short=7", "HEAD")
        subject = git("show", "-s", "--format=%s", "HEAD")
        prefix = f"• <code>{html.escape(head_short)}</code> "
        kept_lines = [prefix + html.escape(truncate_text(subject, max(12, body_budget - len(prefix))))]

    body = "\n".join(kept_lines)
    caption = f"{header}\n\n{body}\n\n{footer}" if body else f"{header}\n\n{footer}"
    return caption, primary_url


def markdown_line_to_html(line: str) -> str:
    # Convert markdown links/code spans first, then escape remaining plain text segments.
    tokens: list[tuple[int, int, str]] = []
    for m in MD_LINK_RE.finditer(line):
        tokens.append((m.start(), m.end(), f'<a href="{html.escape(m.group(2))}">{html.escape(m.group(1))}</a>'))
    for m in MD_CODE_RE.finditer(line):
        if any(s <= m.start() < e for s, e, _ in tokens):
            continue
        tokens.append((m.start(), m.end(), f"<code>{html.escape(m.group(1))}</code>"))
    tokens.sort(key=lambda item: item[0])

    out: list[str] = []
    cursor = 0
    for start, end, replacement in tokens:
        if start < cursor:
            continue
        out.append(html.escape(line[cursor:start]))
        out.append(replacement)
        cursor = end
    out.append(html.escape(line[cursor:]))
    return "".join(out)


def format_release_notes(notes_file: Path | None) -> list[str]:
    if notes_file is None or not notes_file.exists():
        return []
    raw_lines = notes_file.read_text(encoding="utf-8").splitlines()
    formatted: list[str] = []
    for raw in raw_lines:
        stripped = raw.strip()
        if not stripped:
            continue
        if stripped.startswith("## "):
            heading = html.escape(stripped[3:].strip())
            formatted.append(f"<b>{heading}</b>")
        elif stripped.startswith("### "):
            heading = html.escape(stripped[4:].strip())
            formatted.append(f"<b>{heading}</b>")
        elif stripped.startswith("- "):
            formatted.append(f"• {markdown_line_to_html(stripped[2:].strip())}")
        else:
            formatted.append(markdown_line_to_html(stripped))
    return formatted


def build_release_caption(
    apk_path: Path,
    version_name: str,
    version_code: str,
    tag: str,
    is_rc: bool,
    notes_file: Path | None,
    repo: str,
) -> tuple[str, str]:
    sha256 = file_sha256(apk_path)
    release_url = f"https://github.com/{repo}/releases/tag/{tag}"
    badge = "Pre-release" if is_rc else "Release"

    header = (
        f"<b>ViPER4Android {html.escape(version_name)}</b> · <i>{badge}</i>\n"
        f"Tag: <code>{html.escape(tag)}</code> · Code: <code>{html.escape(version_code)}</code>"
    )
    footer = f"SHA-256: <code>{sha256}</code>"
    overflow_link = f'<a href="{html.escape(release_url)}">Read full changelog on GitHub</a>'
    body_budget = CAPTION_LIMIT - len(header) - len(footer) - 4

    notes_lines = format_release_notes(notes_file)
    kept = fit_lines_into_budget(notes_lines, body_budget, overflow_line=overflow_link)
    body = "\n".join(kept)
    caption = f"{header}\n\n{body}\n\n{footer}" if body else f"{header}\n\n{footer}"
    return caption, release_url


def encode_multipart(fields: dict[str, str], file_field: str, file_path: Path) -> tuple[bytes, str]:
    boundary = f"----ViperCiBoundary{uuid.uuid4().hex}"
    parts: list[bytes] = []
    for key, value in fields.items():
        parts.append(
            (
                f"--{boundary}\r\n"
                f'Content-Disposition: form-data; name="{key}"\r\n\r\n'
                f"{value}\r\n"
            ).encode("utf-8")
        )
    file_bytes = file_path.read_bytes()
    parts.append(
        (
            f"--{boundary}\r\n"
            f'Content-Disposition: form-data; name="{file_field}"; filename="{file_path.name}"\r\n'
            f"Content-Type: application/vnd.android.package-archive\r\n\r\n"
        ).encode("utf-8")
    )
    parts.append(file_bytes)
    parts.append(f"\r\n--{boundary}--\r\n".encode("utf-8"))
    return b"".join(parts), f"multipart/form-data; boundary={boundary}"


def send_telegram_document(
    token: str,
    chat_id: str,
    apk_path: Path,
    caption: str,
    buttons: list[dict[str, str]],
) -> None:
    fields = {
        "chat_id": chat_id,
        "caption": caption,
        "parse_mode": "HTML",
        "reply_markup": json.dumps({"inline_keyboard": [buttons]}),
    }
    body, content_type = encode_multipart(fields, "document", apk_path)
    url = f"https://api.telegram.org/bot{token}/sendDocument"

    for attempt in range(1, MAX_RETRIES + 1):
        req = urllib.request.Request(
            url,
            data=body,
            method="POST",
            headers={"Content-Type": content_type, "Content-Length": str(len(body))},
        )
        try:
            with urllib.request.urlopen(req, timeout=120) as resp:
                payload = json.loads(resp.read().decode("utf-8"))
            if not payload.get("ok"):
                desc = payload.get("description", "Unknown Telegram API error")
                raise ReleaseError(f"Telegram API error: {desc}")
            return
        except urllib.error.HTTPError as err:
            raw_err = err.read().decode("utf-8", errors="replace")
            try:
                err_json = json.loads(raw_err)
            except json.JSONDecodeError:
                err_json = {}
            desc = err_json.get("description") or raw_err or f"HTTP {err.code}"
            if err.code == 429 and attempt < MAX_RETRIES:
                retry_after = int(err_json.get("parameters", {}).get("retry_after", 5))
                time.sleep(min(max(retry_after, 1), 30))
                continue
            if err.code >= 500 and attempt < MAX_RETRIES:
                time.sleep(2**attempt)
                continue
            # Never surface the full request URL because it embeds the bot token.
            raise ReleaseError(f"Telegram HTTP {err.code}: {desc}") from None
        except urllib.error.URLError as err:
            if attempt < MAX_RETRIES:
                time.sleep(2**attempt)
                continue
            raise ReleaseError(f"Telegram network error: {err.reason}") from None


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    subparsers = parser.add_subparsers(dest="mode", required=True)

    ci_parser = subparsers.add_parser("ci", help="Notify channel for a CI push build.")
    ci_parser.add_argument("--apk", required=True, type=Path)
    ci_parser.add_argument("--version-name", required=True)
    ci_parser.add_argument("--version-code", required=True)
    ci_parser.add_argument("--before-sha", default="")
    ci_parser.add_argument("--run-url", required=True)
    ci_parser.add_argument("--repo", default="")
    ci_parser.add_argument("--dry-run", action="store_true")

    rel_parser = subparsers.add_parser("release", help="Notify channel for a tagged release.")
    rel_parser.add_argument("--apk", required=True, type=Path)
    rel_parser.add_argument("--version-name", required=True)
    rel_parser.add_argument("--version-code", required=True)
    rel_parser.add_argument("--tag", required=True)
    rel_parser.add_argument("--is-rc", default="false")
    rel_parser.add_argument("--notes-file", type=Path, default=None)
    rel_parser.add_argument("--repo", default="")
    rel_parser.add_argument("--dry-run", action="store_true")

    args = parser.parse_args()

    try:
        if not args.apk.is_file():
            raise ReleaseError(f"APK file not found: {args.apk}")

        repo = resolve_github_repository(args.repo or None)
        if args.mode == "ci":
            caption, commit_or_compare_url = build_ci_caption(
                apk_path=args.apk,
                version_name=args.version_name,
                version_code=args.version_code,
                repo=repo,
                before_sha=args.before_sha or None,
            )
            buttons = [
                {"text": "View Run", "url": args.run_url},
                {"text": "Changes", "url": commit_or_compare_url},
            ]
        else:
            caption, release_url = build_release_caption(
                apk_path=args.apk,
                version_name=args.version_name,
                version_code=args.version_code,
                tag=args.tag,
                is_rc=args.is_rc.lower() == "true",
                notes_file=args.notes_file,
                repo=repo,
            )
            buttons = [{"text": "GitHub Release", "url": release_url}]

        if args.dry_run:
            print(f"APK: {args.apk} ({args.apk.stat().st_size} bytes)")
            print(f"Caption length: {len(caption)} / {CAPTION_LIMIT}")
            print(f"Buttons: {json.dumps(buttons)}")
            print("--- CAPTION ---")
            print(caption)
            return 0

        token = os.environ.get("TELEGRAM_BOT_TOKEN", "").strip()
        chat_id = os.environ.get("TELEGRAM_CHAT_ID", "").strip()
        if not token or not chat_id:
            print("::notice::TELEGRAM_BOT_TOKEN or TELEGRAM_CHAT_ID not set; skipping Telegram notification.")
            return 0

        send_telegram_document(token, chat_id, args.apk, caption, buttons)
        print(f"Posted {args.apk.name} to Telegram.")
        return 0
    except ReleaseError as err:
        print(f"::error::{err}", file=sys.stderr)
        return 1


if __name__ == "__main__":
    raise SystemExit(main())
