"""Shared parsing and git helpers for fork release automation."""

from __future__ import annotations

import os
import re
import subprocess
from dataclasses import dataclass
from pathlib import Path

FORK_TAG_RE = re.compile(
    r"^v(?P<major>\d+)\.(?P<minor>\d+)\.(?P<patch>\d+)\.(?P<revision>\d+)"
    r"(?:-rc\.(?P<rc>\d+))?$"
)
UPSTREAM_TAG_RE = re.compile(r"^(?P<major>\d+)\.(?P<minor>\d+)\.(?P<patch>\d+)$")
REPOSITORY_RE = re.compile(r"^[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+$")
UPSTREAM_REPOSITORY_RE = REPOSITORY_RE
GITHUB_REMOTE_RE = re.compile(
    r"^(?:https?://github\.com/|ssh://git@github\.com/|git@github\.com:)"
    r"(?P<repo>[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+?)(?:\.git)?/?$"
)

MAX_VERSION_CODE = 2_100_000_000
STABLE_BUILD = 99


class ReleaseError(Exception):
    """A release input or repository state that must stop the workflow."""


@dataclass(frozen=True)
class ReleaseTag:
    tag: str
    major: int
    minor: int
    patch: int
    revision: int
    rc: int | None = None

    @property
    def is_rc(self) -> bool:
        return self.rc is not None

    @property
    def version_name(self) -> str:
        base = f"{self.major}.{self.minor}.{self.patch}.{self.revision}"
        return f"{base}-rc.{self.rc}" if self.is_rc else base

    @property
    def upstream_version(self) -> str:
        return f"{self.major}.{self.minor}.{self.patch}"

    @property
    def build(self) -> int:
        return self.rc if self.is_rc else STABLE_BUILD

    @property
    def version_code(self) -> int:
        return (
            self.major * 100_000_000
            + self.minor * 1_000_000
            + self.patch * 10_000
            + self.revision * 100
            + self.build
        )


def parse_tag(tag: str) -> ReleaseTag:
    match = FORK_TAG_RE.fullmatch(tag)
    if match is None:
        raise ReleaseError(
            f"Invalid tag '{tag}'. Expected vX.Y.Z.N or vX.Y.Z.N-rc.M."
        )

    values = {
        name: int(value)
        for name, value in match.groupdict().items()
        if value is not None
    }
    for name, value in match.groupdict().items():
        if value is not None and value != str(int(value)):
            raise ReleaseError(
                f"Invalid tag '{tag}': {name} must not have leading zeros."
            )
    release = ReleaseTag(tag=tag, **values)

    if not 1 <= release.revision <= 99:
        raise ReleaseError(f"Invalid tag '{tag}': N must be between 1 and 99.")
    if release.is_rc and not 1 <= release.rc <= 98:
        raise ReleaseError(f"Invalid tag '{tag}': M must be between 1 and 98.")
    if release.major > 20:
        raise ReleaseError(
            f"Invalid tag '{tag}': X must be 20 or lower to stay within Android's versionCode limit."
        )
    if release.minor > 99 or release.patch > 99:
        raise ReleaseError(
            f"Invalid tag '{tag}': Y and Z must be 99 or lower so the versionCode formula does not collide."
        )
    if release.version_code > MAX_VERSION_CODE:
        raise ReleaseError(
            f"Invalid tag '{tag}': versionCode {release.version_code} exceeds {MAX_VERSION_CODE}."
        )
    return release


def git(*args: str, cwd: Path | None = None, check: bool = True) -> str:
    result = subprocess.run(
        ["git", *args],
        cwd=cwd,
        text=True,
        stdout=subprocess.PIPE,
        stderr=subprocess.PIPE,
    )
    if check and result.returncode != 0:
        detail = result.stderr.strip() or result.stdout.strip()
        raise ReleaseError(f"git {' '.join(args)} failed: {detail}")
    return result.stdout.strip()


def all_fork_tags() -> list[ReleaseTag]:
    tags = git("tag", "--list").splitlines()
    result: list[ReleaseTag] = []
    for tag in tags:
        if FORK_TAG_RE.fullmatch(tag) is None:
            continue
        result.append(parse_tag(tag))
    return result


def previous_release(target: ReleaseTag, *, stable_only: bool) -> ReleaseTag | None:
    candidates = [
        release
        for release in all_fork_tags()
        if release.tag != target.tag and release.version_code < target.version_code
    ]
    if stable_only:
        candidates = [release for release in candidates if not release.is_rc]
    if not candidates:
        return None
    return max(candidates, key=lambda release: release.version_code)


def is_ancestor(ancestor: str, descendant: str) -> bool:
    result = subprocess.run(
        ["git", "merge-base", "--is-ancestor", ancestor, descendant],
        text=True,
        stdout=subprocess.PIPE,
        stderr=subprocess.PIPE,
    )
    if result.returncode not in (0, 1):
        detail = result.stderr.strip()
        raise ReleaseError(
            f"git merge-base --is-ancestor {ancestor} {descendant} failed: {detail}"
        )
    return result.returncode == 0


def resolve_github_repository(explicit: str | None = None) -> str:
    candidate = (explicit or os.environ.get("GITHUB_REPOSITORY") or "").strip()
    if not candidate:
        remote_url = git("remote", "get-url", "origin", check=False)
        match = GITHUB_REMOTE_RE.fullmatch(remote_url)
        if match is not None:
            candidate = match.group("repo")
    if not candidate or not REPOSITORY_RE.fullmatch(candidate):
        raise ReleaseError(
            f"Invalid or missing target repository '{candidate}'. Expected owner/repo."
        )
    return candidate


def latest_upstream_ancestor(ref: str = "HEAD") -> str:
    merged_tags = git("tag", "--merged", ref).splitlines()
    candidates: list[tuple[tuple[int, int, int], str]] = []
    for tag in merged_tags:
        match = UPSTREAM_TAG_RE.fullmatch(tag.strip())
        if match is None:
            continue
        version_tuple = (
            int(match.group("major")),
            int(match.group("minor")),
            int(match.group("patch")),
        )
        candidates.append((version_tuple, tag.strip()))
    if not candidates:
        raise ReleaseError(
            f"No upstream X.Y.Z base tag is an ancestor of {ref}. "
            "Fetch upstream tags before releasing."
        )
    return max(candidates, key=lambda item: item[0])[1]


def require_upstream_tag(target: ReleaseTag) -> None:
    if not git("tag", "--list", target.upstream_version):
        raise ReleaseError(
            f"Upstream tag {target.upstream_version} is missing. Fetch upstream tags before releasing."
        )
