#!/usr/bin/env python3
"""Generate release notes matching the established Thermal Mods v1 format."""

import argparse
import re
from pathlib import Path

COMPONENTS = [
    ("CoFHCore", "CoFHCore"),
    ("Thermal Foundation", "Thermal.Foundation"),
    ("Thermal Expansion", "Thermal.Expansion"),
    ("Thermal Dynamics", "Thermal.Dynamics"),
]


def load_changes(path, release_tag):
    header_pattern = re.compile(r"^# Release (v[1-9][0-9]*)$")
    current_tag = None
    selected = False
    entries = []

    for raw_line in path.read_text(encoding="utf-8").splitlines():
        line = raw_line.strip()
        header = header_pattern.match(line)
        if header:
            if selected:
                break
            current_tag = header.group(1)
            selected = current_tag == release_tag
            continue
        if not selected or not line:
            continue

        try:
            description, commit = (part.strip() for part in line.rsplit("|", 1))
        except ValueError as exc:
            raise ValueError(
                f"Each change under {release_tag} must end with '| <commit>': {line}"
            ) from exc
        if not description or not re.fullmatch(r"[0-9a-fA-F]{7,40}", commit):
            raise ValueError(f"Invalid release change entry: {line}")
        entries.append((description, commit.lower()))

    if not selected:
        raise ValueError(f"No '# Release {release_tag}' section in {path}")
    if not entries:
        raise ValueError(f"The '# Release {release_tag}' section has no changes")
    return entries


def collect_assets(directory):
    assets = {}
    for side in ("client", "server"):
        for display_name, asset_prefix in COMPONENTS:
            matches = sorted(directory.glob(f"{asset_prefix}-*-{side}.jar"))
            if len(matches) != 1:
                raise ValueError(
                    f"Expected exactly one {display_name} {side} JAR, found {len(matches)}"
                )
            assets[(display_name, side)] = matches[0].name

    jars = sorted(directory.glob("*.jar"))
    if len(jars) != 8:
        raise ValueError(f"Expected eight release JARs, found {len(jars)}")
    return assets


def generate(tag, repo, entries, assets):
    lines = [
        "### Внесённые изменения",
        "",
        "| # | Описание изменения | Коммит |",
        "|---:|---|---|",
    ]
    for number, (description, commit) in enumerate(entries, 1):
        short_commit = commit[:7]
        commit_url = f"https://github.com/{repo}/commit/{commit}"
        lines.append(
            f"| {number} | {description} | [`{short_commit}`]({commit_url}) |"
        )

    lines.extend(
        [
            "",
            "---",
            "",
            "### Установка",
            "",
            "1. Установите Minecraft 1.7.10 и совместимый Forge (сборка проверена с Forge 10.13.4.1614).",
            "2. На клиенте поместите в папку `mods` клиентские JAR:",
        ]
    )
    release_base = f"https://github.com/{repo}/releases/download/{tag}"
    for display_name, _ in COMPONENTS:
        filename = assets[(display_name, "client")]
        lines.append(f"   - [{filename}]({release_base}/{filename})")

    lines.extend(
        [
            "3. На сервере используйте соответствующие серверные JAR вместо клиентских:",
        ]
    )
    for display_name, _ in COMPONENTS:
        filename = assets[(display_name, "server")]
        lines.append(f"   - [{filename}]({release_base}/{filename})")

    lines.extend(
        [
            "4. Установите [<ins>EventHelper</ins>](https://github.com/Max-Haswell/EventHelper/releases) на сервер. Клиентская сборка EventHelper не требует.",
            "5. Удалите старые версии этих четырёх модов перед установкой, чтобы избежать дубликатов.",
            "",
        ]
    )
    return "\n".join(lines)


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--tag", required=True)
    parser.add_argument("--repo", required=True)
    parser.add_argument("--changes", required=True, type=Path)
    parser.add_argument("--assets", required=True, type=Path)
    parser.add_argument("--output", required=True, type=Path)
    args = parser.parse_args()

    if not re.fullmatch(r"v[1-9][0-9]*", args.tag):
        parser.error("--tag must be a release tag such as v2")
    entries = load_changes(args.changes, args.tag)
    assets = collect_assets(args.assets)
    args.output.parent.mkdir(parents=True, exist_ok=True)
    args.output.write_text(generate(args.tag, args.repo, entries, assets), encoding="utf-8")


if __name__ == "__main__":
    main()
