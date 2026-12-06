#!/usr/bin/env python3
"""Render release notes for a fork release tag."""

from __future__ import annotations

import argparse
import os
import re
import sys

from release_common import (
    REPOSITORY_RE,
    ReleaseError,
    ReleaseTag,
    git,
    is_ancestor,
    latest_upstream_ancestor,
    parse_tag,
    previous_release,
    resolve_github_repository,
)

TYPE_RE = re.compile(r"^(?P<type>[A-Za-z][A-Za-z0-9]*)(?:\([^)]*\))?!?:\s*")
BREAKING_RE = re.compile(r"^[A-Za-z][A-Za-z0-9]*(?:\([^)]*\))?!:")
CO_AUTHOR_RE = re.compile(
    r"^Co-authored-by:\s*(.+?)\s*<[^>]*>\s*$",
    re.IGNORECASE | re.MULTILINE,
)
CHERRY_PICK_RE = re.compile(
    r"^\(cherry picked from commit ([0-9a-f]{7,40})\)$",
    re.IGNORECASE | re.MULTILINE,
)

GROUPS = [
    ("breaking", "Breaking Changes"),
    ("feat", "Features"),
    ("fix", "Fixes"),
    ("perf", "Performance"),
    ("refactor", "Refactoring"),
    ("i18n", "Internationalization"),
    ("other", "Other Changes"),
]


def upstream_url(repository: str, version: str) -> str:
    return f"https://github.com/{repository}/releases/tag/{version}"


def commit_url(repository: str, sha: str) -> str:
    return f"https://github.com/{repository}/commit/{sha}"


def classify(subject: str, body: str) -> str:
    if BREAKING_RE.match(subject) or "BREAKING CHANGE:" in body or "BREAKING-CHANGE:" in body:
        return "breaking"

    match = TYPE_RE.match(subject)
    if match is None:
        return "other"

    commit_type = match.group("type").lower()
    if commit_type in {"feat", "fix", "perf", "refactor", "i18n"}:
        return commit_type
    return "other"


def description(subject: str) -> str:
    stripped = TYPE_RE.sub("", subject, count=1).strip()
    return stripped or subject


def collect_commits(
    previous: ReleaseTag | None,
    target_tag: str,
    upstream_base: str,
    previous_upstream: str | None,
) -> list[str]:
    if previous is None:
        return git(
            "rev-list", "--no-merges", "--reverse", f"{upstream_base}..{target_tag}"
        ).splitlines()

    all_commits = git(
        "rev-list", "--no-merges", "--reverse", f"{previous.tag}..{target_tag}"
    ).splitlines()
    if previous_upstream == upstream_base:
        return all_commits

    upstream_commits = set(
        git("rev-list", "--no-merges", f"{previous.tag}..{upstream_base}").splitlines()
    )
    return [sha for sha in all_commits if sha not in upstream_commits]


def commit_details(sha: str) -> tuple[str, str, str]:
    raw = git("show", "-s", "--format=%an%x00%s%x00%b", sha)
    parts = raw.split("\x00", 2)
    author = parts[0].strip() if len(parts) > 0 else ""
    subject = parts[1].strip() if len(parts) > 1 else ""
    body = parts[2].strip() if len(parts) > 2 else ""
    return author, subject, body


def format_authors(author: str, body: str) -> str:
    seen: set[str] = set()
    names: list[str] = []
    for candidate in [author, *CO_AUTHOR_RE.findall(body)]:
        name = candidate.strip()
        key = name.casefold()
        if name and key not in seen:
            seen.add(key)
            names.append(name)
    return ", ".join(names)


def render(
    target: ReleaseTag,
    upstream_repository: str,
    repository: str | None = None,
) -> str:
    if not REPOSITORY_RE.fullmatch(upstream_repository):
        raise ReleaseError(
            f"Invalid upstream repository '{upstream_repository}'. Expected owner/repo."
        )
    target_repository = resolve_github_repository(repository)

    upstream_base = latest_upstream_ancestor(target.tag)

    previous = previous_release(target, stable_only=not target.is_rc)
    if previous is not None and not is_ancestor(previous.tag, target.tag):
        raise ReleaseError(
            f"Previous fork tag {previous.tag} is not an ancestor of {target.tag}. "
            "Do not rewrite released history; create a new tag instead."
        )
    previous_upstream = (
        latest_upstream_ancestor(previous.tag) if previous is not None else None
    )

    shas = collect_commits(previous, target.tag, upstream_base, previous_upstream)

    grouped: dict[str, list[str]] = {key: [] for key, _ in GROUPS}
    for sha in shas:
        author, subject, body = commit_details(sha)
        key = classify(subject, body)
        authors_text = format_authors(author, body)
        commit_link = f"[{sha[:7]}]({commit_url(target_repository, sha)})"
        cherry_match = CHERRY_PICK_RE.search(body)
        if cherry_match is not None:
            upstream_sha = cherry_match.group(1)
            upstream_link = (
                f"[{upstream_sha[:7]}]({commit_url(upstream_repository, upstream_sha)})"
            )
            links = f"{commit_link}, upstream {upstream_link}"
        else:
            links = commit_link
        entry = (
            f"- {description(subject)} — {authors_text} ({links})"
            if authors_text
            else f"- {description(subject)} ({links})"
        )
        grouped[key].append(entry)

    lines = [f"## ViPER4Android {target.version_name}", ""]
    lines.append(
        f"Based on upstream [{upstream_base}]"
        f"({upstream_url(upstream_repository, upstream_base)})."
    )

    if previous_upstream is not None and previous_upstream != upstream_base:
        lines.append("")
        lines.append(
            f"Upstream synced from "
            f"[{previous_upstream}]"
            f"({upstream_url(upstream_repository, previous_upstream)}) to "
            f"[{upstream_base}]"
            f"({upstream_url(upstream_repository, upstream_base)})."
        )

    lines.append("")

    if not shas:
        lines.append("No fork changes in this release.")
    else:
        for key, title in GROUPS:
            entries = grouped[key]
            if not entries:
                continue
            lines.append(f"### {title}")
            lines.append("")
            lines.extend(entries)
            lines.append("")

    return "\n".join(lines).rstrip() + "\n"


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("tag")
    parser.add_argument(
        "--repo",
        default=os.environ.get("GITHUB_REPOSITORY"),
        help="Target fork repository in owner/repo form (defaults to GITHUB_REPOSITORY or origin remote).",
    )
    parser.add_argument(
        "--upstream-repo",
        default=os.environ.get("UPSTREAM_REPOSITORY", "likelikeslike/ViPER4Android"),
        help="Upstream repository in owner/repo form.",
    )
    args = parser.parse_args()

    try:
        target = parse_tag(args.tag)
        print(render(target, args.upstream_repo, args.repo), end="")
        return 0
    except ReleaseError as error:
        print(f"error: {error}", file=sys.stderr)
        return 1


if __name__ == "__main__":
    raise SystemExit(main())
