#!/usr/bin/env python3
"""Parse and validate fork release tags."""

from __future__ import annotations

import argparse
import os
import re
import sys
from pathlib import Path

from release_common import (
    FORK_TAG_RE,
    ReleaseError,
    ReleaseTag,
    all_fork_tags,
    git,
    is_ancestor,
    latest_upstream_ancestor,
    parse_tag,
    previous_release,
)


def write_github_output(release: ReleaseTag) -> None:
    output_path = os.environ.get("GITHUB_OUTPUT")
    if not output_path:
        raise ReleaseError("--github-output requires GITHUB_OUTPUT to be set.")

    with open(output_path, "a", encoding="utf-8") as output:
        output.write(f"version_name={release.version_name}\n")
        output.write(f"version_code={release.version_code}\n")
        output.write(f"is_rc={'true' if release.is_rc else 'false'}\n")
        output.write(f"upstream_version={release.upstream_version}\n")


def print_summary(release: ReleaseTag) -> None:
    print(
        f"{release.tag}: versionName={release.version_name} "
        f"versionCode={release.version_code} rc={str(release.is_rc).lower()} "
        f"upstream={release.upstream_version}"
    )


def check_release(tag: str) -> tuple[ReleaseTag, str]:
    target = parse_tag(tag)
    upstream_base = latest_upstream_ancestor("HEAD")

    tag_commit = git("rev-parse", "--verify", f"refs/tags/{target.tag}^{{commit}}")
    head_commit = git("rev-parse", "HEAD")
    if tag_commit != head_commit:
        raise ReleaseError(
            f"Tag {target.tag} points at {tag_commit[:12]}, but HEAD is {head_commit[:12]}."
        )

    existing = [release for release in all_fork_tags() if release.tag != target.tag]
    if existing:
        highest = max(existing, key=lambda release: release.version_code)
        if target.version_code <= highest.version_code:
            raise ReleaseError(
                f"{target.tag} has versionCode {target.version_code}, but "
                f"{highest.tag} already uses {highest.version_code}. "
                "Bump N or M so the versionCode increases."
            )

        seen: dict[int, str] = {}
        for release in existing:
            if release.version_code in seen:
                raise ReleaseError(
                    f"Existing tags {seen[release.version_code]} and {release.tag} "
                    f"share versionCode {release.version_code}."
                )
            seen[release.version_code] = release.tag

    previous = previous_release(target, stable_only=not target.is_rc)
    if previous is not None and not is_ancestor(previous.tag, "HEAD"):
        raise ReleaseError(
            f"Previous fork tag {previous.tag} is not an ancestor of HEAD. "
            "Do not rewrite released history; create a new tag instead."
        )

    return target, upstream_base


def resolve_ci_snapshot() -> tuple[str, int]:
    merged_tags = git("tag", "--merged", "HEAD").splitlines()
    fork_tags = [
        parse_tag(tag.strip())
        for tag in merged_tags
        if FORK_TAG_RE.fullmatch(tag.strip()) is not None
    ]
    short_sha = git("rev-parse", "--short=7", "HEAD")

    if not fork_tags:
        try:
            upstream = latest_upstream_ancestor("HEAD")
            ahead = int(git("rev-list", "--count", f"{upstream}..HEAD"))
        except ReleaseError:
            gradle_file = Path(__file__).resolve().parents[2] / "app" / "build.gradle.kts"
            gradle_text = gradle_file.read_text(encoding="utf-8") if gradle_file.exists() else ""
            match = re.search(r'releaseVersionName\s*=.*"(\d+\.\d+\.\d+)"', gradle_text)
            upstream = match.group(1) if match else "2.1.2"
            ahead = int(git("rev-list", "--count", "HEAD"))
        major, minor, patch = (int(part) for part in upstream.split("."))
        base = ReleaseTag(
            tag=f"v{major}.{minor}.{patch}.1",
            major=major,
            minor=minor,
            patch=patch,
            revision=1,
            rc=None,
        )
        version_name = f"{major}.{minor}.{patch}.1-dev.{ahead}.g{short_sha}"
        version_code = base.version_code - 99
        return version_name, version_code

    latest = max(fork_tags, key=lambda release: release.version_code)
    ahead = int(git("rev-list", "--count", f"{latest.tag}..HEAD"))
    if ahead == 0:
        return latest.version_name, latest.version_code

    if latest.is_rc:
        base_ver = f"{latest.major}.{latest.minor}.{latest.patch}.{latest.revision}"
        version_name = f"{base_ver}-rc.{latest.rc}.dev.{ahead}.g{short_sha}"
        return version_name, latest.version_code

    if latest.revision >= 99:
        return f"{latest.version_name}-dev.{ahead}.g{short_sha}", latest.version_code

    next_rev = ReleaseTag(
        tag=f"v{latest.major}.{latest.minor}.{latest.patch}.{latest.revision + 1}",
        major=latest.major,
        minor=latest.minor,
        patch=latest.patch,
        revision=latest.revision + 1,
        rc=None,
    )
    version_name = f"{next_rev.version_name}-dev.{ahead}.g{short_sha}"
    # Reserve build slot 0 (< rc.1 = 1..98 < stable = 99) so releases upgrade cleanly over CI builds.
    version_code = next_rev.version_code - 99
    return version_name, version_code


def write_ci_github_output(version_name: str, version_code: int) -> None:
    output_path = os.environ.get("GITHUB_OUTPUT")
    if not output_path:
        raise ReleaseError("--github-output requires GITHUB_OUTPUT to be set.")

    with open(output_path, "a", encoding="utf-8") as output:
        output.write(f"version_name={version_name}\n")
        output.write(f"version_code={version_code}\n")


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    subparsers = parser.add_subparsers(dest="command", required=True)

    parse_parser = subparsers.add_parser("parse", help="Parse a tag and print its version.")
    parse_parser.add_argument("tag")
    parse_parser.add_argument(
        "--github-output",
        action="store_true",
        help="Write version_name, version_code, is_rc, and upstream_version to GITHUB_OUTPUT.",
    )

    check_parser = subparsers.add_parser(
        "check",
        help="Validate the tag, upstream base, ancestry, and versionCode order.",
    )
    check_parser.add_argument("tag")

    ci_parser = subparsers.add_parser(
        "ci-snapshot",
        help="Compute versionName and versionCode for CI push builds from reachable tags.",
    )
    ci_parser.add_argument(
        "--github-output",
        action="store_true",
        help="Write version_name and version_code to GITHUB_OUTPUT.",
    )

    args = parser.parse_args()

    try:
        if args.command == "parse":
            release = parse_tag(args.tag)
            if args.github_output:
                write_github_output(release)
            else:
                print_summary(release)
        elif args.command == "ci-snapshot":
            version_name, version_code = resolve_ci_snapshot()
            if args.github_output:
                write_ci_github_output(version_name, version_code)
            else:
                print(f"versionName={version_name} versionCode={version_code}")
        else:
            release, upstream_base = check_release(args.tag)
            print(
                f"OK: {release.tag} -> versionName={release.version_name}, "
                f"versionCode={release.version_code}, upstreamBase={upstream_base}"
            )
        return 0
    except ReleaseError as error:
        print(f"error: {error}", file=sys.stderr)
        return 1


if __name__ == "__main__":
    raise SystemExit(main())
