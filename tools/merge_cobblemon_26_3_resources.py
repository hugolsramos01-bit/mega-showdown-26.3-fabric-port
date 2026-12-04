#!/usr/bin/env python3
"""Rebase Cobblemon resource overlays on the local Cobblemon 26.3 source tree.

The transformation is intentionally conservative. Original Mega Showdown files
that are removed from the packaged resource tree are copied to build/ so the
operation is reversible and can be rerun. Novel species additions are staged as
pending review data, never silently bundled without a runtime loading test.

Usage (from the repository root):
  python tools/merge_cobblemon_26_3_resources.py \
      --cobblemon-root C:/dev/cobblemon-26.3-port --apply
"""

from __future__ import annotations

import argparse
import hashlib
import json
import re
import shutil
import sys
from collections import Counter
from pathlib import Path
from typing import Any


EXPECTED_ASSET_CHANGES = 124
EXPECTED_DATA_CHANGES = 65
MEGA_FEATURE_PATH = Path("data/cobblemon/species_features/mega_evolution.json")
SOUND_PATH = Path("assets/cobblemon/sounds.json")
LOCALE_DIR = Path("assets/cobblemon/lang")

# FormData fields in the Cobblemon 26.3 source. Unknown fields in an addition
# are not discarded into production JSON; the whole addition is held pending.
FORM_FIELDS = {
    "name", "baseStats", "maleRatio", "baseScale", "hitbox", "catchRate",
    "experienceGroup", "baseExperienceYield", "baseFriendship", "evYield",
    "primaryType", "secondaryType", "shoulderMountable", "shoulderEffects",
    "moves", "evolutions", "abilities", "drops", "pokedex", "preEvolution",
    "standingEyeHeight", "swimmingEyeHeight", "flyingEyeHeight", "labels",
    "dynamaxBlocked", "eggGroups", "height", "weight", "riding", "baseAI",
    "ai", "signatureMoves", "defaultWildMovesetBuilder", "requiredMove",
    "requiredItem", "requiredItems", "gigantamaxMove", "battleTheme",
    "lightingData", "aspects", "behaviour",
}

COBBLEMON_KEY_RE = re.compile(r"cobblemon\.[A-Za-z0-9_.-]+")


def sha256(path: Path) -> str:
    digest = hashlib.sha256()
    with path.open("rb") as stream:
        for chunk in iter(lambda: stream.read(1024 * 1024), b""):
            digest.update(chunk)
    return digest.hexdigest()


def json_read(path: Path) -> Any:
    return json.loads(path.read_text(encoding="utf-8-sig"))


def json_write(path: Path, value: Any) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(value, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")


def all_relative_files(primary: Path, backup: Path) -> set[Path]:
    found: set[Path] = set()
    for root in (primary, backup):
        if root.exists():
            found.update(p.relative_to(root) for p in root.rglob("*") if p.is_file())
    return found


def inventory_changed_paths(source: Path, source_backup: Path, target: Path, subtree: Path) -> list[Path]:
    source_tree = source / subtree
    backup_tree = source_backup / subtree
    target_tree = target / subtree
    changed = []
    for rel in sorted(all_relative_files(source_tree, backup_tree)):
        target_path = target_tree / rel
        if not target_path.is_file():
            continue
        current = source_tree / rel
        saved = backup_tree / rel
        # A backup, when present, is the original pre-merge input. The current
        # file may already be the rebuilt Cobblemon 26.3 resource on reruns.
        old = saved if saved.is_file() else current
        if old.is_file() and sha256(old) != sha256(target_path):
            changed.append(subtree / rel)
    return changed


def original_path(resource_root: Path, backup_root: Path, rel: Path) -> Path:
    current = resource_root / rel
    saved = backup_root / rel
    # The backup is the canonical pre-transform input on subsequent runs.
    if saved.is_file():
        return saved
    if current.is_file():
        return current
    raise FileNotFoundError(f"No original source or backup for {rel.as_posix()}")


def backup_and_remove(resource_root: Path, backup_root: Path, rel: Path) -> None:
    current = resource_root / rel
    saved = backup_root / rel
    if current.is_file() and not saved.exists():
        saved.parent.mkdir(parents=True, exist_ok=True)
        shutil.copy2(current, saved)
    if current.is_file():
        current.unlink()


def species_index(data_root: Path) -> dict[str, dict[str, Any]]:
    index: dict[str, dict[str, Any]] = {}
    for path in (data_root / "data/cobblemon/species").rglob("*.json"):
        try:
            value = json_read(path)
        except Exception:
            continue
        if isinstance(value, dict) and isinstance(value.get("name"), str):
            index[value["name"].lower()] = value
    return index


def form_identity(form: dict[str, Any]) -> tuple[str, frozenset[str]]:
    name = str(form.get("name", "")).strip().casefold()
    aspects = frozenset(str(x) for x in form.get("aspects", []) if isinstance(x, str))
    return name, aspects


def stage_species_additions(
    resource_root: Path,
    source_backup: Path,
    pending_root: Path,
    target_data_root: Path,
) -> tuple[list[dict[str, Any]], list[str]]:
    additions_dir = Path("data/cobblemon/species_additions")
    current_dir = resource_root / additions_dir
    backup_dir = source_backup / additions_dir
    all_paths = sorted(set(
        [p.relative_to(resource_root) for p in current_dir.glob("*.json")]
        + [p.relative_to(source_backup) for p in backup_dir.glob("*.json")]
    ))
    target_species = species_index(target_data_root)
    entries: list[dict[str, Any]] = []
    pending_lines: list[str] = []

    for rel in all_paths:
        original = original_path(resource_root, source_backup, rel)
        try:
            document = json_read(original)
        except Exception as exc:
            reason = f"invalid JSON: {exc}"
            document = None
        if not isinstance(document, dict):
            backup_and_remove(resource_root, source_backup, rel)
            pending = pending_root / rel
            pending.parent.mkdir(parents=True, exist_ok=True)
            shutil.copy2(source_backup / rel, pending)
            entries.append({"file": rel.as_posix(), "status": "pending-invalid", "reason": reason})
            continue

        target_id = str(document.get("target", ""))
        species_name = target_id.split(":", 1)[-1].lower()
        base_species = target_species.get(species_name)
        base_forms = base_species.get("forms", []) if base_species else []
        base_by_aspect: dict[frozenset[str], list[str]] = {}
        for form in base_forms if isinstance(base_forms, list) else []:
            if isinstance(form, dict):
                name, aspects = form_identity(form)
                base_by_aspect.setdefault(aspects, []).append(name)

        forms = document.get("forms")
        if not isinstance(forms, list):
            backup_and_remove(resource_root, source_backup, rel)
            pending = pending_root / rel
            pending.parent.mkdir(parents=True, exist_ok=True)
            shutil.copy2(source_backup / rel, pending)
            reason = "legacy species-level patch has no forms; may overwrite modern 26.3 fields"
            entries.append({"file": rel.as_posix(), "status": "pending-base-patch", "reason": reason,
                            "target": target_id, "target_species_present": base_species is not None})
            continue

        duplicate_forms = []
        novel_forms = []
        malformed_forms = []
        for form in forms:
            if not isinstance(form, dict):
                malformed_forms.append({"value": form, "reason": "form entry is not a JSON object"})
                continue
            name, aspects = form_identity(form)
            if aspects in base_by_aspect or (not aspects and any(name == existing for names in base_by_aspect.values() for existing in names)):
                duplicate_forms.append({"name": name, "aspects": sorted(aspects),
                                        "target_form_names": base_by_aspect.get(aspects, [])})
                continue
            # A partial aspect overlap can cause ambiguous aspect resolution.
            overlaps = [(sorted(existing), names) for existing, names in base_by_aspect.items()
                        if aspects and existing and aspects.intersection(existing)]
            unknown = sorted(set(form) - FORM_FIELDS)
            if overlaps:
                malformed_forms.append({"name": name, "aspects": sorted(aspects),
                                        "reason": "partial aspect overlap with 26.3 form", "overlaps": overlaps})
            else:
                novel_forms.append({
                    "name": name,
                    "aspects": sorted(aspects),
                    "unknown_fields": unknown,
                    # FormData is decoded by Cobblemon's default Gson instance:
                    # extra JSON properties are silently ignored, not rejected.
                    # Keep this distinction explicit so review does not confuse
                    # a tolerated-but-lost property (e.g. battleOnly) with a
                    # runtime parse failure.
                    "schema_status": (
                        "contains unmapped fields (accepted but ignored by Gson)"
                        if unknown else "all keys match known FormData fields"
                    ),
                })

        backup_and_remove(resource_root, source_backup, rel)
        if novel_forms or malformed_forms or not base_species:
            pending = pending_root / rel
            pending.parent.mkdir(parents=True, exist_ok=True)
            pending_doc = dict(document)
            pending_doc["forms"] = [form for form in forms if isinstance(form, dict)
                                    and any(form_identity(form) == (item["name"], frozenset(item["aspects"]))
                                            for item in novel_forms)]
            # Preserve the raw original separately in the canonical backup. This
            # pending copy makes only novel forms visible for targeted review.
            json_write(pending, pending_doc)
            status = "pending-novel-or-ambiguous-form"
            reason = "new form has not passed the 26.3 runtime data-loading test; no forms from this file are packaged"
            entries.append({"file": rel.as_posix(), "status": status, "reason": reason,
                            "target": target_id, "target_species_present": base_species is not None,
                            "duplicates_removed": duplicate_forms, "pending_forms": novel_forms,
                            "ambiguous_forms": malformed_forms})
        else:
            entries.append({"file": rel.as_posix(), "status": "duplicates-removed", "target": target_id,
                            "duplicates_removed": duplicate_forms})

    return entries, pending_lines


def source_only_locale_keys(repo_root: Path, resource_root: Path, source_backup: Path, target_root: Path,
                            locale_rel: Path, live_collision_data: set[Path]) -> tuple[dict[str, str], list[str]]:
    """Return only untranslated source keys directly referenced by surviving source files."""
    source_locale = original_path(resource_root, source_backup, locale_rel)
    target_locale = target_root / locale_rel
    target_map = json_read(target_locale)
    source_map = json_read(source_locale)
    if not isinstance(target_map, dict) or not isinstance(source_map, dict):
        raise ValueError(f"Expected locale objects: {locale_rel.as_posix()}")

    needed: set[str] = set()
    scan_roots = [repo_root / "common/src/main/java", repo_root / "common/src/main/kotlin", resource_root]
    for scan_root in scan_roots:
        if not scan_root.exists():
            continue
        for path in scan_root.rglob("*"):
            if not path.is_file() or path.suffix.lower() not in {".java", ".kt", ".json"}:
                continue
            try:
                rel_from_resource = path.relative_to(resource_root)
            except ValueError:
                rel_from_resource = None
            if rel_from_resource == locale_rel or (rel_from_resource and rel_from_resource.parts[:3] == ("assets", "cobblemon", "lang")):
                continue
            if rel_from_resource and rel_from_resource in live_collision_data:
                continue
            if rel_from_resource and rel_from_resource.parts[:3] == ("data", "cobblemon", "species_additions"):
                continue
            try:
                text = path.read_text(encoding="utf-8-sig")
            except (UnicodeDecodeError, OSError):
                continue
            needed.update(COBBLEMON_KEY_RE.findall(text))
    additions = {key: value for key, value in source_map.items() if key in needed and key not in target_map}
    return additions, sorted(needed.intersection(source_map))


def validate_json_tree(resource_root: Path) -> list[str]:
    problems = []
    for path in resource_root.rglob("*.json"):
        try:
            json_read(path)
        except Exception as exc:
            problems.append(f"{path.relative_to(resource_root).as_posix()}: {exc}")
    return problems


def validate_sound_references(sound_map: dict[str, Any], resource_root: Path, target_root: Path) -> list[str]:
    problems = []
    for event, definition in sound_map.items():
        for entry in definition.get("sounds", []) if isinstance(definition, dict) else []:
            name = entry.get("name") if isinstance(entry, dict) else entry
            if not isinstance(name, str):
                continue
            namespace, _, path = name.partition(":")
            if not path:
                namespace, path = "minecraft", namespace
            rel = Path("assets") / namespace / "sounds" / (path + ".ogg")
            if not (resource_root / rel).is_file() and not (target_root / rel).is_file():
                problems.append(f"{event}: missing sound file {rel.as_posix()}")
    return problems


def validate_resolver_references(resource_root: Path, target_root: Path) -> list[str]:
    problems = []
    resolver_root = resource_root / "assets/cobblemon/bedrock/pokemon/resolvers"
    for resolver in resolver_root.rglob("*.json") if resolver_root.exists() else []:
        try:
            data = json_read(resolver)
        except Exception as exc:
            problems.append(f"{resolver.relative_to(resource_root).as_posix()}: invalid resolver JSON: {exc}")
            continue
        species_folder = resolver.parent.name

        def walk(node: Any, variation: str = "") -> None:
            if isinstance(node, dict):
                if isinstance(node.get("aspects"), list):
                    variation = ",".join(str(x) for x in node["aspects"])
                for key, value in node.items():
                    if key == "model" and isinstance(value, str):
                        namespace, _, path = value.partition(":")
                        if not path:
                            namespace, path = "cobblemon", namespace
                        model_name = path.rsplit("/", 1)[-1]
                        model_name = model_name if model_name.endswith(".geo") else model_name + ".geo"
                        rel = Path("assets") / namespace / "bedrock/pokemon/models" / species_folder / (model_name + ".json")
                        if not (resource_root / rel).is_file() and not (target_root / rel).is_file():
                            problems.append(f"{resolver.relative_to(resource_root).as_posix()} [{variation}]: missing model {value}")
                    elif key == "poser" and isinstance(value, str):
                        namespace, _, path = value.partition(":")
                        if not path:
                            namespace, path = "cobblemon", namespace
                        path = path if path.endswith(".json") else path + ".json"
                        rel = Path("assets") / namespace / "bedrock/pokemon/posers" / species_folder / path
                        if not (resource_root / rel).is_file() and not (target_root / rel).is_file():
                            problems.append(f"{resolver.relative_to(resource_root).as_posix()} [{variation}]: missing poser {value}")
                    elif key == "texture" and isinstance(value, str) and ":" in value:
                        namespace, path = value.split(":", 1)
                        path = path if path.endswith(".png") else path + ".png"
                        rel = Path("assets") / namespace / path
                        if not (resource_root / rel).is_file() and not (target_root / rel).is_file():
                            problems.append(f"{resolver.relative_to(resource_root).as_posix()} [{variation}]: missing texture {value}")
                    else:
                        walk(value, variation)
            elif isinstance(node, list):
                for child in node:
                    walk(child, variation)

        walk(data)
    return problems


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--cobblemon-root", type=Path, required=True,
                        help="Cobblemon 26.3 source checkout root (contains common/src/main/resources)")
    parser.add_argument("--apply", action="store_true", help="apply the resource transformation")
    args = parser.parse_args()
    repo_root = Path(__file__).resolve().parents[1]
    resource_root = repo_root / "common/src/main/resources"
    target_root = args.cobblemon_root / "common/src/main/resources"
    if not resource_root.is_dir() or not target_root.is_dir():
        parser.error("Both source repositories must contain common/src/main/resources")

    merge_root = repo_root / "build/mega-showdown-26.3-resource-merge"
    source_backup = merge_root / "original-source-resources"
    pending_root = merge_root / "pending-not-packaged"
    report_path = repo_root / "MEGA-SHOWDOWN-26.3-RESOURCE-MERGE-REPORT.md"

    asset_changes = inventory_changed_paths(resource_root, source_backup, target_root, Path("assets/cobblemon"))
    data_changes = inventory_changed_paths(resource_root, source_backup, target_root, Path("data/cobblemon"))
    if len(asset_changes) != EXPECTED_ASSET_CHANGES or len(data_changes) != EXPECTED_DATA_CHANGES:
        print(f"Refusing transformation: expected {EXPECTED_ASSET_CHANGES} changed assets and "
              f"{EXPECTED_DATA_CHANGES} changed data files; found {len(asset_changes)} and {len(data_changes)}.",
              file=sys.stderr)
        return 2

    report: list[str] = [
        "# Cobblemon 26.3 resource merge report",
        "",
        "Generated by `tools/merge_cobblemon_26_3_resources.py`. No client/server files were copied.",
        "",
        f"- Base source: `{target_root}`",
        f"- Packaged resource tree: `{resource_root}`",
        f"- Reversible original-file backup: `{source_backup}`",
        f"- Pending, deliberately unbundled data: `{pending_root}`",
        "",
        "## Summary",
        "",
        f"- Changed shared assets discovered: {len(asset_changes)} (expected {EXPECTED_ASSET_CHANGES}).",
        f"- Changed shared data resources discovered: {len(data_changes)} (expected {EXPECTED_DATA_CHANGES}).",
        "- Changed base asset files are removed from the Mega Showdown resource tree so Cobblemon 26.3 wins.",
        "- Mega assets under distinct paths remain bundled.",
        "- Unique or ambiguous species additions are staged outside the packaged tree pending runtime loading tests.",
        "",
        "## Asset path disposition",
        "",
        "Removed old collisions (original files are backed up):",
        "",
    ]

    special_asset_paths = {SOUND_PATH} | {LOCALE_DIR / f"{locale}.json" for locale in
                           ("de_de", "en_us", "es_es", "fr_fr", "ja_jp", "ko_kr", "pt_br")}
    simple_asset_removals = [p for p in asset_changes if p not in special_asset_paths]
    for rel in simple_asset_removals:
        report.append(f"- `{rel.as_posix()}`")

    locale_additions: dict[str, list[str]] = {}
    sound_added: list[str] = []
    sound_conflicts: list[str] = []
    data_removed: list[Path] = []
    pending_additions: list[dict[str, Any]] = []
    pending_feature_assignment: Path | None = None
    if not args.apply:
        report.extend(["", "## Dry run", "", "No files were changed. Rerun with `--apply` to apply."])
        print("Dry run only; no files changed.")
        print(f"Would remove {len(simple_asset_removals)} old asset files, merge sounds/locales, and exclude {len(data_changes)} data collisions.")
        return 0

    # Remove 116 binary/JSON/Bedrock asset collisions from the shipped source.
    for rel in simple_asset_removals:
        backup_and_remove(resource_root, source_backup, rel)

    # Sounds are additive by event key. The 26.3 definition wins any conflict.
    base_sounds = json_read(target_root / SOUND_PATH)
    source_sounds = json_read(original_path(resource_root, source_backup, SOUND_PATH))
    if not isinstance(base_sounds, dict) or not isinstance(source_sounds, dict):
        raise ValueError("sounds.json must contain JSON objects")
    if "private_voices/" in json.dumps(base_sounds) or "private_voices/" in json.dumps(source_sounds):
        raise ValueError("Refusing to merge a sound mapping containing private voice references")
    merged_sounds = dict(base_sounds)
    for key, value in source_sounds.items():
        if key in merged_sounds:
            if merged_sounds[key] != value:
                sound_conflicts.append(key)
            continue
        # Add only valid entries with at least one real OGG file. This includes
        # Mega and alternate-form cries used by the mod's Showdown forms.
        refs = value.get("sounds", []) if isinstance(value, dict) else []
        valid = True
        for entry in refs:
            name = entry.get("name") if isinstance(entry, dict) else entry
            if not isinstance(name, str):
                valid = False
                break
            namespace, _, sound_path = name.partition(":")
            if not sound_path:
                namespace, sound_path = "minecraft", namespace
            ogg = Path("assets") / namespace / "sounds" / (sound_path + ".ogg")
            original_ogg = resource_root / ogg
            target_ogg = target_root / ogg
            if not original_ogg.is_file() and not target_ogg.is_file():
                valid = False
                break
        if valid:
            merged_sounds[key] = value
            sound_added.append(key)
    backup_and_remove(resource_root, source_backup, SOUND_PATH)
    json_write(resource_root / SOUND_PATH, merged_sounds)

    # Rebuild locale files from 26.3, adding only absent keys directly referenced
    # by surviving Mega Showdown source. This intentionally excludes old base
    # translations and keys referenced only by held-out species additions.
    for locale in ("de_de", "en_us", "es_es", "fr_fr", "ja_jp", "ko_kr", "pt_br"):
        rel = LOCALE_DIR / f"{locale}.json"
        try:
            source_locale = json_read(original_path(resource_root, source_backup, rel))
            target_locale = json_read(target_root / rel)
            if not isinstance(source_locale, dict) or not isinstance(target_locale, dict):
                raise ValueError("locale root is not an object")
            # Needed keys are computed from post-transform source on disk. The
            # current locale itself is excluded from this scan by the helper.
            additions, referenced = source_only_locale_keys(
                repo_root, resource_root, source_backup, target_root, rel, set(data_changes))
            merged = dict(target_locale)
            merged.update(additions)
            backup_and_remove(resource_root, source_backup, rel)
            json_write(resource_root / rel, merged)
            locale_additions[locale] = sorted(additions)
        except Exception as exc:
            # An invalid old locale is omitted; the Cobblemon 26.3 file is the
            # safe fallback. Keep a copy of the broken source for review.
            backup_and_remove(resource_root, source_backup, rel)
            if (target_root / rel).is_file():
                shutil.copy2(target_root / rel, resource_root / rel)
            locale_additions[locale] = []
            report.append(f"\nLocale `{locale}`: old file was not merged ({exc}); used the valid 26.3 file.")

    # Data collisions are full old overrides; remove them all except the
    # Mega feature file, which is rebuilt from the exact 26.3 schema plus the
    # one supported additional choice needed by Mega-Z source data.
    for rel in data_changes:
        if rel == MEGA_FEATURE_PATH:
            continue
        backup_and_remove(resource_root, source_backup, rel)
        data_removed.append(rel)

    base_feature = json_read(target_root / MEGA_FEATURE_PATH)
    source_feature = json_read(original_path(resource_root, source_backup, MEGA_FEATURE_PATH))
    if not isinstance(base_feature, dict) or not isinstance(source_feature, dict):
        raise ValueError("mega_evolution feature files must be JSON objects")
    base_choices = base_feature.get("choices", [])
    source_choices = source_feature.get("choices", [])
    if not isinstance(base_choices, list) or not isinstance(source_choices, list):
        raise ValueError("mega_evolution choices must be arrays")
    # Keep the base order and append only source-only aspect choices.
    for choice in source_choices:
        if choice not in base_choices:
            base_choices.append(choice)
    backup_and_remove(resource_root, source_backup, MEGA_FEATURE_PATH)
    json_write(resource_root / MEGA_FEATURE_PATH, base_feature)

    # Reconcile the additive species data by species/aspect. Existing aspects
    # are dropped. Novel forms and legacy base patches are quarantined because
    # they have not been proven by the 26.3 runtime loader/GameTest.
    pending_additions, _ = stage_species_additions(
        resource_root, source_backup, pending_root, target_root)

    # A feature assignment for forms held pending would expose incomplete forms;
    # quarantine that unique list rather than leaving half-registered Megas.
    za_assignment_rel = Path("data/cobblemon/species_feature_assignments/za_mega_evolution.json")
    if (resource_root / za_assignment_rel).is_file():
        pending_feature_assignment = pending_root / za_assignment_rel
        pending_feature_assignment.parent.mkdir(parents=True, exist_ok=True)
        shutil.copy2(resource_root / za_assignment_rel, pending_feature_assignment)
        backup_and_remove(resource_root, source_backup, za_assignment_rel)

    # Record the asset removals after transforming, and preserve a full path list.
    report.extend(["", "## Sound manifest merge", "",
                   f"- Used Cobblemon 26.3 as the base ({len(base_sounds)} source keys before additions).",
                   f"- Added {len(sound_added)} source-only keys with existing OGG files.",
                   f"- Kept 26.3 definitions for {len(sound_conflicts)} differing duplicate keys: "
                   + (", ".join(f"`{x}`" for x in sound_conflicts) if sound_conflicts else "none"),
                   "- Source-only keys without audio files were omitted.", ""])
    for key in sound_added:
        report.append(f"- Added `{key}`")

    report.extend(["", "## Locale merge", "",
                   "Each packaged locale starts from its 26.3 file. Only source-only keys directly referenced by surviving Mega Showdown source were added.", ""])
    for locale, keys in locale_additions.items():
        report.append(f"- `{locale}`: {len(keys)} added key(s)" + (f" ({', '.join(f'`{key}`' for key in keys)})" if keys else "."))

    report.extend(["", "## Data collision disposition", "",
                   f"- Removed {len(data_removed)} of the {len(data_changes)} changed old data overrides; they are backed up outside the packaged tree.",
                   f"- Rebuilt `{MEGA_FEATURE_PATH.as_posix()}` from the 26.3 definition and merged choices: "
                   + ", ".join(f"`{x}`" for x in base_feature["choices"]),
                   "- No colliding full species JSON, old feature assignment, old dex entry, or old feature definition is packaged.", ""])
    for rel in data_removed:
        report.append(f"- Removed `{rel.as_posix()}`")

    report.extend(["", "## Species-addition reconciliation", "",
                   f"- Examined {len(pending_additions)} original `species_additions` files against the Cobblemon 26.3 species forms.",
                   "- Exact species/aspect duplicates were dropped.",
                   "- Legacy species-wide patches and novel/ambiguous forms remain under `build/mega-showdown-26.3-resource-merge/pending-not-packaged/` for review.",
                   "- Novel forms are not shipped until a runtime data-loading test can prove their schema and registry references.",
                   "- FormData uses Cobblemon's default Gson decoding: unmapped JSON properties are accepted but discarded, not treated as parse errors. For example, `battleOnly` appears in base species JSON but is not retained by FormData.", ""])
    counts = Counter(item["status"] for item in pending_additions)
    for status, count in sorted(counts.items()):
        report.append(f"- `{status}`: {count}")
    for item in pending_additions:
        report.append(f"- `{item['file']}` — `{item['status']}`; target `{item.get('target', 'unknown')}`.")
        for form in item.get("pending_forms", []):
            report.append(f"  - Pending form `{form['name']}` aspects `{', '.join(form['aspects']) or '(none)'}`; schema `{form['schema_status']}`; unmapped fields `{', '.join(form['unknown_fields']) or 'none'}`.")
        for form in item.get("duplicates_removed", []):
            report.append(f"  - Dropped duplicate form `{form['name']}` aspects `{', '.join(form['aspects']) or '(none)'}`.")
        for form in item.get("ambiguous_forms", []):
            report.append(f"  - Held ambiguous form `{form.get('name', 'unknown')}`: {form.get('reason')}.")
        if item.get("reason"):
            report.append(f"  - Reason: {item['reason']}.")

    # Runtime package checks.
    json_problems = validate_json_tree(resource_root)
    if json_problems:
        report.extend(["", "## JSON validation failures", ""] + [f"- {p}" for p in json_problems])
    else:
        report.extend(["", "## Validation", "", "- All packaged resource JSON files parse successfully."])
    sound_problems = validate_sound_references(merged_sounds, resource_root, target_root)
    report.append(f"- Sound references checked: {sum(len(v.get('sounds', [])) for v in merged_sounds.values() if isinstance(v, dict))}; missing files: {len(sound_problems)}.")
    for problem in sound_problems:
        report.append(f"  - {problem}")
    resolver_problems = validate_resolver_references(resource_root, target_root)
    report.append(f"- Resolver model/poser/texture references checked; missing references: {len(resolver_problems)}.")
    for problem in resolver_problems:
        report.append(f"  - {problem}")
    report.extend(["", "## Deferred validation", "",
                   "This report validates JSON syntax, sound-file presence, and resolver resource paths. It does not substitute for Cobblemon 26.3 runtime datapack loading, GameTests, or in-game render checks. No client or server files were copied.", ""])

    report_path.write_text("\n".join(report), encoding="utf-8")
    print(f"Applied resource merge. Report: {report_path}")
    print(f"Removed old asset collisions: {len(simple_asset_removals)}; data overrides removed: {len(data_removed)}; "
          f"species additions held outside package: {len(pending_additions)}")
    print(f"JSON parse issues: {len(json_problems)}; missing sound files: {len(sound_problems)}; "
          f"resolver ref issues: {len(resolver_problems)}")
    return 1 if json_problems or sound_problems or resolver_problems else 0


if __name__ == "__main__":
    raise SystemExit(main())
