#!/usr/bin/env python3
"""Parse and validate fork release tags."""

from __future__ import annotations

import argparse
import os
import sys

from release_common import (
    ReleaseError,
    ReleaseTag,
    all_fork_tags,
    git,
    is_ancestor,
    parse_tag,
    previous_release,
    require_upstream_tag,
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


def check_release(tag: str) -> ReleaseTag:
    target = parse_tag(tag)
    require_upstream_tag(target)

    tag_commit = git("rev-parse", "--verify", f"refs/tags/{target.tag}^{{commit}}")
    head_commit = git("rev-parse", "HEAD")
    if tag_commit != head_commit:
        raise ReleaseError(
            f"Tag {target.tag} points at {tag_commit[:12]}, but HEAD is {head_commit[:12]}."
        )

    if not is_ancestor(target.upstream_version, "HEAD"):
        raise ReleaseError(
            f"Upstream tag {target.upstream_version} is not an ancestor of HEAD. "
            "The changelog cannot compare against the upstream base."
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

    return target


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

    args = parser.parse_args()

    try:
        if args.command == "parse":
            release = parse_tag(args.tag)
            if args.github_output:
                write_github_output(release)
            else:
                print_summary(release)
        else:
            release = check_release(args.tag)
            print(
                f"OK: {release.tag} -> versionName={release.version_name}, "
                f"versionCode={release.version_code}"
            )
        return 0
    except ReleaseError as error:
        print(f"error: {error}", file=sys.stderr)
        return 1


if __name__ == "__main__":
    raise SystemExit(main())
