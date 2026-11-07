"""Private R1--R2 source-first adapter over immutable saved ontology inputs.

This module is deliberately not a production integration.  It reads a saved
Hydrator-after packet, keeps its selected bodies and material identities, and
creates a separately identified source-first request variant.  It never calls
a provider, scanner, JDT, customer build, or the old probe writers.
"""

from __future__ import annotations

import base64
import collections
import copy
import hashlib
import json
import re
import subprocess
from pathlib import Path
from typing import Any, Iterable


HERE = Path(__file__).resolve().parent
MODULE = HERE.parents[1]
BASELINE = HERE / "baseline-manifest.json"
SUPPLEMENT = MODULE / "docs/modules/evidence-ontology/source-first-supplement.md"
ATTEMPT = MODULE / ".workspace/ontology-framework-acceptance-20261016/attempt2"
FIXED_SOURCE_ROOT = MODULE / ".workspace/technical-analysis-cli-20260926/fixed-source-8c30ce7"
AJV_MODULE = MODULE / "tools/frontend-syntax-helper/node_modules/ajv"

INPUT_VERSION = "ontology-source-first-input-v2"
RESPONSE_VERSION = "ontology-response-v3"
PROFILE_VERSION = "ontology-profile-v3"
KNOWN_STDIN_CHARACTER_LIMIT = 1_048_576
# Frozen profile limit.  This private helper is not an alternate presentation
# path and deliberately has no environment/configuration override.
DEFAULT_VISIBLE_INPUT_BYTE_LIMIT = 10_000_000

STAGE_KINDS = [
    "DECLARATION", "INITIALIZE", "ASSIGNMENT", "ACCUMULATE", "OVERWRITE",
    "READ", "COMPARE", "WRITE", "RETURN", "DISPLAY", "PERSIST", "UNKNOWN",
]
ORDER_RELATIONS = ["SEQUENCE", "BRANCH_ALTERNATIVE", "ASYNC_SCHEDULES", "LOOP_CARRIED", "UNKNOWN"]
READING_ITEM_KINDS = ["PAGE_OPERATION", "SOURCE_SELECTION", "REQUEST_BRANCH", "BACKEND_OPERATION"]
READING_ITEM_DISPOSITIONS = ["MODELED_SPECIFIC", "GENERIC_SUPPORTED", "UNRESOLVED", "EXCLUDED"]
MISSING_CODES = {
    "PAGE_BODY_ABSENT",
    "SELECTION_BODY_ABSENT",
    "REQUEST_BODY_ABSENT",
    "BACKEND_BODY_ABSENT",
    "REQUIRED_BINDING_SOURCE_ABSENT",
    "SOURCE_IDENTITY_MISMATCH",
}


def _compact(value: Any) -> str:
    return json.dumps(value, ensure_ascii=False, separators=(",", ":"))


def _encode_lossless_grouped_rows(records: list[dict]) -> dict:
    """Encode finite SAVED_CALL_* rows using the audited lossless-table primitive.

    Thin-copied from the pure ``table_encode(records, constant=True)`` form in
    ``context-pruning-audit-20261016/root/lossless-stages.py`` without importing
    that artifact-writing module.  The leading cell retains original ordinal,
    so row order, duplicate rows, nulls, and key presence restore exactly.
    """
    grouped: dict[tuple[str, ...], list[tuple[int, dict]]] = {}
    for ordinal, record in enumerate(records):
        grouped.setdefault(tuple(sorted(record)), []).append((ordinal, record))
    encoded = {"format": "LOSSLESS_GROUPED_ROWS", "groups": []}
    for keys, rows in grouped.items():
        common = {
            key: rows[0][1][key]
            for key in keys
            if all(record[key] == rows[0][1][key] for _, record in rows)
        }
        columns = [key for key in keys if key not in common]
        encoded["groups"].append({
            "common": common,
            "columns": columns,
            "rows": [[ordinal] + [record[key] for key in columns] for ordinal, record in rows],
        })
    return encoded


def _digest_bytes(value: bytes) -> str:
    return hashlib.sha256(value).hexdigest()


def _utf8_bytes(value: Any) -> int:
    return len(_compact(value).encode("utf-8"))


def _unique(values: Iterable[str]) -> list[str]:
    return list(dict.fromkeys(value for value in values if value))


def _read_json(path: Path) -> dict:
    return json.loads(path.read_text(encoding="utf-8"))


def _utf16_slice(text: str, start: int, length: int) -> str:
    """Slice saved UTF-16 offsets without treating them as Python indices."""
    raw = text.encode("utf-16-le")
    start_bytes = start * 2
    end_bytes = start_bytes + length * 2
    if start < 0 or length < 0 or end_bytes > len(raw):
        raise ValueError("saved UTF-16 range is outside the frozen source")
    return raw[start_bytes:end_bytes].decode("utf-16-le")


def _language_for_path(path: str) -> str:
    suffix = Path(path).suffix.lower()
    if suffix == ".java":
        return "JAVA"
    if suffix in {".xml", ".sql"}:
        return "XML"
    if suffix in {".js", ".vue", ".ts"}:
        return "JAVASCRIPT"
    return "TEXT"


def _source_identity_key(path: str, kind: str, source_range: dict | None) -> tuple[str, str, int, int] | None:
    if not isinstance(source_range, dict):
        return None
    start = source_range.get("startOffsetUtf16")
    length = source_range.get("lengthUtf16")
    if not isinstance(start, int) or not isinstance(length, int):
        return None
    return (path, kind, start, length)


def _parse_source_unit_identity(value: str) -> tuple[str, str, int, int] | None:
    """Parse the persisted path:kind:utf16-start:utf16-length identity."""
    if not isinstance(value, str):
        return None
    parts = value.rsplit(":", 3)
    if len(parts) != 4 or not parts[2].isdigit() or not parts[3].isdigit():
        return None
    return (parts[0], parts[1], int(parts[2]), int(parts[3]))


def _parse_alias_json(value: Any) -> Any:
    if not isinstance(value, str):
        return value
    try:
        return json.loads(value)
    except json.JSONDecodeError:
        return value


def _prompt_blocks() -> dict[str, str]:
    text = SUPPLEMENT.read_text(encoding="utf-8")
    blocks: dict[str, str] = {}
    for name in ("common.zh.txt", "single-entry.zh.txt", "entry-pair.zh.txt", "output-contract.zh.txt"):
        match = re.search(r"### " + re.escape(name) + r"\n\n```text\n(.*?)\n```", text, re.S)
        if not match:
            raise AssertionError(f"missing frozen source-first prompt block {name}")
        blocks[name] = match.group(1)
    return blocks


def _instructions_for(task_kind: str) -> str:
    blocks = _prompt_blocks()
    middle = "single-entry.zh.txt" if task_kind == "SINGLE_ENTRY" else "entry-pair.zh.txt"
    return "\n\n".join((blocks["common.zh.txt"], blocks[middle], blocks["output-contract.zh.txt"]))


def _load_saved_entry(entry_id: str) -> tuple[dict, dict, dict, dict, dict]:
    """Return saved packet/evidence/map/schema and immutable baseline sample."""
    baseline = _read_json(BASELINE)
    sample = next((row for row in baseline["samples"] if row["entryId"] == entry_id), None)
    if sample is None:
        raise ValueError(f"unknown frozen baseline entry {entry_id}")
    outcome_path = MODULE / sample["outcomePath"]
    raw = outcome_path.read_bytes()
    if _digest_bytes(raw) != sample["outcomeSHA256"]:
        raise AssertionError(f"frozen baseline outcome digest drifted for {entry_id}")
    outcome = json.loads(raw.decode("utf-8"))
    if outcome.get("taskRef") != sample["taskRef"]:
        raise AssertionError(f"frozen baseline task identity drifted for {entry_id}")
    snapshot = outcome["preparedSnapshot"]
    encoded = snapshot["request"]["untrustedInputBase64"]
    decoded = json.loads(base64.b64decode(encoded))
    if decoded != snapshot["input"]:
        raise AssertionError(f"saved Hydrator-after packet drifted for {entry_id}")
    source_map = snapshot["sourceMap"]
    evidence = next(iter(source_map["originalEntries"].values()))["originalEvidence"]
    return copy.deepcopy(decoded), copy.deepcopy(evidence), copy.deepcopy(source_map), copy.deepcopy(snapshot["schema"]), sample


def _old_source_maps(packet: dict, source_map: dict) -> tuple[dict, dict, dict, dict, dict]:
    """Create only saved identity lookup maps; no fresh source analysis occurs."""
    materials = {row["materialRef"]: row for row in packet["materials"]}
    bodies = {row["bodyRef"]: row for row in packet["bodies"]}
    declarations = {row["materialRef"]: row for row in packet.get("declarations", []) if row.get("materialRef")}
    origins = {row["materialRef"]: row["original"] for row in source_map.get("materialOrigins", [])}
    physical: dict[tuple[str, str, int, int], str] = {}
    for material_ref, origin in origins.items():
        key = _source_identity_key(origin.get("path", ""), origin.get("sourceUnitKind", ""), origin.get("sourceUnitRange"))
        if key:
            physical[key] = material_ref
    aliases = {
        key: {row["alias"]: _parse_alias_json(row["original"]) for row in rows}
        for key, rows in source_map.get("aliases", {}).items()
    }
    for material in packet["materials"]:
        alias = material.get("sourceUnitRef")
        original = aliases.get("sourceUnits", {}).get(alias)
        if isinstance(original, str):
            key = _parse_source_unit_identity(original)
            if key:
                physical.setdefault(key, material["materialRef"])
    return materials, bodies, declarations, origins, physical


def _saved_aliases(source_map: dict) -> dict[str, dict[str, Any]]:
    """Decode only the frozen source-map aliases used by the saved packet."""
    return {
        key: {row["alias"]: _parse_alias_json(row["original"]) for row in rows}
        for key, rows in source_map.get("aliases", {}).items()
    }


def _task_alias(canonical_task_ref: str) -> str:
    """Return a stable, globally unique short alias from the frozen manifest."""
    manifest = _read_json(ATTEMPT / "ontology-full-manifest.json")
    for ordinal, row in enumerate(manifest.get("singletons", []), start=1):
        if row.get("taskRef") == canonical_task_ref:
            return "T" + str(ordinal)
    raise AssertionError("frozen singleton manifest has no canonical task ref")


def _method_signatures(evidence: dict, aliases: dict[str, dict[str, Any]]) -> dict[str, str]:
    """Keep saved method signatures distinct without reparsing Java source."""
    by_key = {row.get("methodKey"): row for row in evidence.get("java", {}).get("methods", [])}
    signatures: dict[str, str] = {}
    for short_ref, canonical_key in aliases.get("methods", {}).items():
        method = by_key.get(canonical_key)
        if not method:
            continue
        types = ", ".join(parameter.get("typeText", "?") for parameter in method.get("parameters", []))
        name = method.get("name", "")
        declaring = method.get("declaringType", "")
        returned = method.get("returnTypeText", "")
        signatures[short_ref] = (declaring + "." + name + "(" + types + ")" + (" : " + returned if returned else "")).strip(".")
    return signatures


def _logical_identity(
    material: dict,
    declaration: dict | None,
    origin: dict | None,
    method_signature: str | None,
) -> tuple[str, str]:
    """Render saved source identities without deriving a business label."""
    if declaration and material.get("language") == "XML":
        kind = declaration.get("kind", material.get("purpose", "XML_NODE"))
        namespace = declaration.get("namespace", "")
        element = (
            declaration.get("statementId")
            or declaration.get("elementId")
            or declaration.get("resultMapId")
            or declaration.get("elementName")
            or "XML_NODE"
        )
        return kind, (namespace + "#" + element).strip("#")
    if declaration:
        kind = "JAVA_" + declaration.get("kind", "DECLARATION")
        if method_signature:
            return kind, method_signature
        declaring = declaration.get("declaringType", "")
        name = declaration.get("name", "")
        return kind, (declaring + "." + name).strip(".")
    path = (origin or {}).get("path", "")
    if path:
        source_range = (origin or {}).get("sourceUnitRange", {})
        start_line = source_range.get("startLine")
        end_line = source_range.get("endLine")
        kind = material.get("purpose", (origin or {}).get("sourceUnitKind", "SOURCE_UNIT"))
        if isinstance(start_line, int) and isinstance(end_line, int):
            return kind, f"{Path(path).name}:{kind}:{start_line}-{end_line}"
        return kind, Path(path).name
    return material.get("purpose", "SOURCE_UNIT"), material.get("context", material["materialRef"])


def _read_frozen_source(root: Path, relative_path: str, source_sha256: str | None) -> tuple[str | None, str | None]:
    """Read exactly one saved file, verifying its saved whole-file SHA first."""
    candidate = root / relative_path
    if not candidate.is_file():
        return None, "PAGE_BODY_ABSENT"
    raw = candidate.read_bytes()
    actual = _digest_bytes(raw)
    if source_sha256 and actual != source_sha256:
        return None, "SOURCE_IDENTITY_MISMATCH"
    return raw.decode("utf-8"), None


def _source_unit_ref_to_material(
    unit_ref: str | None,
    physical: dict[tuple[str, str, int, int], str],
    aliases: dict,
    materials: dict,
) -> str | None:
    if not unit_ref:
        return None
    direct = next((row["materialRef"] for row in materials.values() if row.get("sourceUnitRef") == unit_ref), None)
    if direct:
        return direct
    alias_value = aliases.get("sourceUnits", {}).get(unit_ref)
    if isinstance(alias_value, str):
        key = _parse_source_unit_identity(alias_value)
        if key:
            return physical.get(key)
    key = _parse_source_unit_identity(unit_ref)
    return physical.get(key) if key else None


def project_input(saved_v1_packet: dict, evidence: dict, source_map: dict, frozen_root: Path | str) -> tuple[dict, dict]:
    """Project one immutable saved packet into the private input-v2 view.

    `frozen_root` is deliberately supplied by the caller.  A missing temporary
    root never falls back to this module's real frozen source tree.
    """
    packet = copy.deepcopy(saved_v1_packet)
    source_root = Path(frozen_root)
    materials, old_bodies, declarations, origins, physical = _old_source_maps(packet, source_map)
    aliases = _saved_aliases(source_map)
    method_signatures = _method_signatures(evidence, aliases)
    task = copy.deepcopy(packet["task"])
    canonical_task_ref = task["taskRef"]
    task["taskRef"] = _task_alias(canonical_task_ref)
    entry_ref = task["entryRefs"][0]

    # Preserve every original body and material identity.  New recovery
    # additions can share an exact old body but never rewrite an old bodyRef.
    bodies = copy.deepcopy(packet["bodies"])
    text_to_body: dict[tuple[str, str], str] = {}
    for material in packet["materials"]:
        body = old_bodies.get(material.get("bodyRef"))
        if body:
            text_to_body.setdefault((material.get("language", "TEXT"), body["exactText"]), body["bodyRef"])
    source_units: list[dict] = []
    recovered_materials: dict[tuple[str, str, str], str] = {}
    recovery_additions: list[dict] = []
    recovery_by_page: dict[tuple[str, str, str], tuple[str | None, str | None]] = {}

    candidates = list(evidence.get("frontend", {}).get("candidateRequestUses", []))
    request_uses = list(evidence.get("frontend", {}).get("requestUses", []))
    page_contexts = list(evidence.get("frontend", {}).get("pageContexts", []))
    old_materials_by_path: dict[str, list[str]] = collections.defaultdict(list)
    for ref, origin in origins.items():
        if origin.get("path"):
            old_materials_by_path[origin["path"]].append(ref)

    # Source pages already represented by saved full source units are not
    # automatically inflated to whole files.  A candidate page without any
    # selected source unit may be recovered as one bounded full-file fallback.
    page_paths_needing_recovery = []
    for row in candidates + request_uses:
        request = row.get("request", row)
        page_path = request.get("pagePath")
        if page_path and not old_materials_by_path.get(page_path):
            page_paths_needing_recovery.append((page_path, request.get("sourceSha256"), request.get("instanceKey"), request.get("requestId")))
    for page_path, expected_sha, instance_key, request_id in sorted(set(page_paths_needing_recovery)):
        text, error = _read_frozen_source(source_root, page_path, expected_sha)
        page_key = (page_path, instance_key or "", request_id or "")
        identity = "|".join(page_key)
        if error:
            recovery_by_page[page_key] = (None, error)
            continue
        assert text is not None
        language = _language_for_path(page_path)
        body_ref = text_to_body.get((language, text))
        if body_ref is None:
            body_ref = f"B_RECOVERED_{len(recovery_additions) + 1}"
            bodies.append({"bodyRef": body_ref, "language": language, "exactText": text})
            text_to_body[(language, text)] = body_ref
        material_ref = f"R_RECOVERED_{len(recovery_additions) + 1}"
        recovered_materials[page_key] = material_ref
        recovery_by_page[page_key] = (material_ref, None)
        source_units.append({
            "materialRef": material_ref,
            "entryRef": entry_ref,
            "kind": "RECOVERED_PAGE_SOURCE",
            "logicalIdentity": Path(page_path).name + "#" + (instance_key or "default"),
            "bodyRef": body_ref,
            "availability": "FULL_TEXT",
        })
        recovery_additions.append({
            "materialRef": material_ref,
            "sourceIdentity": identity,
            "path": page_path,
            "sourceSha256": expected_sha,
            "dependencyReason": "saved request page has no selected source unit",
            "selectionReason": "bounded full exact frozen page fallback",
            "sourceUtf8Bytes": len(text.encode("utf-8")),
            "requestIncrementUtf8Bytes": 0,
            "technicalGapBefore": "PAGE_BODY_ABSENT",
            "technicalGapAfter": "RESOLVED",
        })

    recovery_state = {
        row["materialRef"]: row.get("recoveryAssociation")
        for row in packet.get("hydrationReceipt", []) if row.get("recoveryAssociation")
    }
    for material in packet["materials"]:
        ref = material["materialRef"]
        body = old_bodies.get(material.get("bodyRef"))
        declaration = declarations.get(ref)
        kind, logical = _logical_identity(material, declaration, origins.get(ref), method_signatures.get(material.get("methodRef")))
        exact = body.get("exactText") if body else None
        availability = "MISSING" if exact is None else (
            "DECLARATION_ONLY" if declaration and not material.get("bodyPresent", False) else "FULL_TEXT"
        )
        source_unit = {
            "materialRef": ref,
            "entryRef": material["entryRef"],
            "kind": kind,
            "logicalIdentity": logical,
            "bodyRef": material.get("bodyRef") if exact is not None else None,
            "availability": availability,
        }
        if ref in recovery_state:
            source_unit["candidateState"] = recovery_state[ref]
        source_units.append(source_unit)

    uses: list[dict] = []
    use_by_ref: dict[str, dict] = {}
    owner_use_by_material: dict[str, str] = {}

    def add_use(row: dict) -> str:
        use_ref = row["useRef"]
        if use_ref in use_by_ref:
            return use_ref
        uses.append(row)
        use_by_ref[use_ref] = row
        return use_ref

    for material in packet["materials"]:
        owner_ref = material["ownerUseRef"]
        owner_use_by_material[material["materialRef"]] = owner_ref
        add_use({
            "useRef": owner_ref,
            "entryRef": material["entryRef"],
            "materialRef": material["materialRef"],
            "role": "MATERIAL_OWNER",
            "purpose": material.get("purpose", "SOURCE_UNIT"),
            "executionContext": material.get("executionContext", material["materialRef"]),
        })
    for (page_path, _instance_key, _request_id), material_ref in recovered_materials.items():
        owner = "U_RECOVERED_" + material_ref.rsplit("_", 1)[-1]
        owner_use_by_material[material_ref] = owner
        add_use({
            "useRef": owner,
            "entryRef": entry_ref,
            "materialRef": material_ref,
            "role": "RECOVERED_PAGE_SOURCE",
            "purpose": "RECOVERED_REQUIRED_PAGE",
            "executionContext": "RECOVERED:" + page_path,
        })

    # Keep every saved independent use.  Candidate request uses are not paired
    # to frontend evidence by list position: the actual request identities get
    # their own uses below, while these saved rows remain independently visible.
    saved_frontend_use_refs: dict[str, list[str]] = {}
    saved_frontend_materials: list[str] = []
    for old_use in packet.get("uses", []):
        if old_use.get("role") not in {"FRONTEND_CANDIDATE_REQUEST", "PERSISTENCE_BINDING", "PERSISTENCE_STATEMENT"}:
            continue
        refs = list(old_use.get("materialRefs", []))
        if not refs and old_use.get("declarationRef"):
            declaration = next((row for row in packet.get("declarations", []) if row.get("declarationRef") == old_use["declarationRef"]), None)
            if declaration:
                refs = [declaration["materialRef"]]
        made: list[str] = []
        for material_ref in refs:
            if material_ref not in owner_use_by_material:
                continue
            ref = "SAVED:" + old_use["useRef"] + ":" + material_ref
            made.append(add_use({
                "useRef": ref,
                "entryRef": old_use.get("entryRef", entry_ref),
                "materialRef": material_ref,
                "role": "SAVED_" + old_use.get("role", "SAVED_USE"),
                "purpose": old_use.get("purpose", old_use.get("role", "SAVED_USE")),
                "executionContext": old_use["useRef"] + ":" + use_by_ref[owner_use_by_material[material_ref]]["executionContext"],
            }))
        if old_use.get("role") == "FRONTEND_CANDIDATE_REQUEST":
            saved_frontend_use_refs[old_use["useRef"]] = made
            saved_frontend_materials.extend(refs)

    all_request_rows = candidates + request_uses

    def request_key(request: dict) -> tuple[str, str, str]:
        return (
            request.get("pagePath", ""),
            request.get("instanceKey", ""),
            request.get("requestId", ""),
        )

    def wrapper_material_refs(request: dict) -> list[str]:
        selected: list[str] = []
        for wrapper in request.get("wrapperPath", []):
            source_range = wrapper.get("sourceUnitRange", {})
            key = _source_identity_key(
                wrapper.get("sourcePath", ""), wrapper.get("sourceUnitKind", ""), source_range
            )
            material_ref = physical.get(key) if key else None
            if material_ref in owner_use_by_material:
                selected.append(material_ref)
        # The old selected request uses are the saved shared-wrapper selection.
        # This fallback only uses that fixed selection; it never resolves a URL.
        return _unique(selected) or _unique(saved_frontend_materials)

    actual_request_uses: dict[tuple[str, str, str], list[str]] = {}
    actual_request_wrapper_material: dict[tuple[str, str, str], str | None] = {}
    for row in all_request_rows:
        request = row.get("request", row)
        key = request_key(request)
        if key in actual_request_uses:
            continue
        refs: list[str] = []
        for material_ref in wrapper_material_refs(request):
            refs.append(add_use({
                "useRef": "REQUEST:" + "|".join(key) + ":" + material_ref,
                "entryRef": entry_ref,
                "materialRef": material_ref,
                "role": "FRONTEND_CANDIDATE_REQUEST",
                "purpose": "SAVED_REQUEST_WRAPPER",
                "executionContext": "REQUEST:" + "|".join(key),
            }))
        actual_request_uses[key] = refs
        actual_request_wrapper_material[key] = (
            use_by_ref[refs[0]]["materialRef"] if refs else None
        )

    # Saved page contexts create distinct static scopes even when their text is
    # shared.  This preserves page/instance use meaning without business labels.
    page_use_by_context_material: dict[tuple[str, str], str] = {}
    context_by_id = {page["contextId"]: page for page in page_contexts}
    for page in page_contexts:
        for source_unit in page.get("sourceUnits", []):
            material_ref = _source_unit_ref_to_material(source_unit.get("unitRef"), physical, aliases, materials)
            if not material_ref or material_ref not in owner_use_by_material:
                continue
            ref = "PAGE:" + page["contextId"] + ":" + material_ref
            page_use_by_context_material[(page["contextId"], material_ref)] = add_use({
                "useRef": ref,
                "entryRef": entry_ref,
                "materialRef": material_ref,
                "role": "PAGE_CONTEXT",
                "purpose": page["instanceKey"],
                "executionContext": page["contextId"] + ":" + use_by_ref[owner_use_by_material[material_ref]]["executionContext"],
            })

    context_links: list[dict] = []
    technical_gaps: list[dict] = []
    links_by_page: dict[str, list[str]] = collections.defaultdict(list)
    links_by_candidate: dict[int, list[str]] = collections.defaultdict(list)

    def add_link(
        kind: str,
        from_use: str,
        to_use: str | None,
        candidates_: list[str],
        bindings: list[dict],
        condition: str | None,
        resolution: str,
        supports: list[str],
        hint: str | None,
    ) -> str:
        if from_use not in use_by_ref or (to_use is not None and to_use not in use_by_ref):
            raise AssertionError("context link must use selected saved uses")
        candidate_refs = _unique(candidates_)
        if any(ref not in use_by_ref for ref in candidate_refs):
            raise AssertionError("candidate use is outside the request")
        support_refs = _unique(supports)
        if any(ref not in {row["materialRef"] for row in source_units} for ref in support_refs):
            raise AssertionError("support material is outside the request")
        ref = "K" + str(len(context_links) + 1)
        context_links.append({
            "linkRef": ref,
            "linkKind": kind,
            "fromUseRef": from_use,
            "toUseRef": to_use,
            "candidateUseRefs": candidate_refs,
            "argumentBindings": bindings,
            "conditionExpression": condition,
            "resolution": resolution,
            "supportMaterialRefs": support_refs,
            "targetHint": hint,
        })
        return ref

    # Direct saved observations are the requested page/selector connection
    # seam.  They preserve their literal binding/status rather than inferring a
    # business relationship from the event name.
    for page in page_contexts:
        page_id = page["contextId"]
        for observation in page.get("observations", []):
            start_material = _source_unit_ref_to_material(observation.get("fromUnitRef"), physical, aliases, materials)
            end_material = _source_unit_ref_to_material(observation.get("toUnitRef"), physical, aliases, materials)
            start = page_use_by_context_material.get((page_id, start_material)) if start_material else None
            end = page_use_by_context_material.get((page_id, end_material)) if end_material else None
            if not start:
                technical_gaps.append({
                    "code": "PAGE_LINK_START_MISSING",
                    "subjectRefs": [],
                    "shortDetail": observation.get("observationId", "saved page observation lacks selected source"),
                })
                continue
            bindings = [
                {"fromExpression": binding["expression"], "toExpression": binding["parameterName"]}
                for binding in observation.get("argumentBindings", [])
                if binding.get("expression") is not None and binding.get("parameterName") is not None
            ]
            candidates_ = []
            supports = [start_material] + ([end_material] if end_material else [])
            link_ref = add_link(
                observation.get("kind", "PAGE_OBSERVATION"), start, end, candidates_, bindings, None,
                observation.get("candidateState") or "UNRECORDED_CANDIDATE_STATE", supports,
                None if end else (observation.get("toUnitRef") or observation.get("eventName")),
            )
            links_by_page[page_id].append(link_ref)

    # Preserve each actual request by its saved pagePath/instanceKey/requestId
    # tuple.  The unresolved backend link deliberately remains unresolved.
    request_link_by_key: dict[tuple[str, str, str], str] = {}
    for row in all_request_rows:
        request = row.get("request", row)
        key = request_key(request)
        uses_for_request = actual_request_uses.get(key, [])
        if not uses_for_request or key in request_link_by_key:
            continue
        bindings = [
            {"fromExpression": binding["expression"], "toExpression": binding["parameterName"]}
            for binding in request.get("argumentBindings", [])
            if binding.get("expression") is not None and binding.get("parameterName") is not None
        ]
        resolution = row.get("resolution") or "UNRESOLVED_REQUEST"
        ref = add_link(
            "FRONTEND_CANDIDATE_REQUEST", uses_for_request[0], None, [], bindings, None,
            resolution,
            [use_by_ref[use_ref]["materialRef"] for use_ref in uses_for_request],
            request.get("resolvedPath") or request.get("rawUrlExpression"),
        )
        request_link_by_key[key] = ref
        if resolution not in {"LOCATED", "EXACT"}:
            technical_gaps.append({
                "code": resolution,
                "subjectRefs": [ref],
                "shortDetail": "saved request has no confirmed backend association",
            })

    # Replay the selected saved call projection, not a depth-limited traversal.
    # The full call index remains private; only selected connections and grouped
    # concrete exceptions are included in this model view.
    method_material = {row.get("methodRef"): row["materialRef"] for row in packet["materials"] if row.get("methodRef")}
    original_calls = {row.get("callKey"): row for row in evidence.get("java", {}).get("calls", [])}
    original_methods = {row.get("methodKey"): row for row in evidence.get("java", {}).get("methods", [])}
    call_sources: dict[str, str] = {}
    links_by_saved_call: dict[str, str] = {}
    calls_by_canonical: dict[str, str] = {}
    concrete_call_gaps: dict[tuple[str, str], list[dict]] = collections.defaultdict(list)
    for call in packet.get("calls", []):
        caller_material = method_material.get(call.get("callerMethodRef"))
        if not caller_material or caller_material not in owner_use_by_material:
            continue
        call_ref = call.get("callRef", "")
        call_sources[call_ref] = caller_material
        canonical_call = aliases.get("calls", {}).get(call_ref)
        if isinstance(canonical_call, str):
            calls_by_canonical[canonical_call] = call_ref
        original = original_calls.get(canonical_call, {})
        resolution = call.get("resolution")
        if resolution in {"LOCATED", "CANDIDATES"}:
            targets = [
                (target.get("targetMethodRef"), method_material.get(target.get("targetMethodRef")))
                for target in call.get("targets", [])
            ]
            targets = [(method_ref, material_ref) for method_ref, material_ref in targets if material_ref in owner_use_by_material]
            candidate_uses = [owner_use_by_material[material_ref] for _method_ref, material_ref in targets]
            for target_method_ref, target_material in targets:
                canonical_method = aliases.get("methods", {}).get(target_method_ref)
                target_method = original_methods.get(canonical_method, {})
                actuals = {row.get("ordinal"): row.get("expression") for row in original.get("actualArguments", [])}
                formals = {row.get("ordinal"): row.get("name") for row in target_method.get("parameters", [])}
                bindings: list[dict] = []
                for target in original.get("targets", []):
                    if target.get("methodKey") != canonical_method:
                        continue
                    for association in target.get("argumentAssociations", []):
                        formal = formals.get(association.get("formalOrdinal"))
                        for ordinal in association.get("actualOrdinals", []):
                            actual = actuals.get(ordinal)
                            if actual is not None and formal is not None:
                                bindings.append({"fromExpression": actual, "toExpression": formal})
                link_ref = add_link(
                    "JAVA_CALL",
                    owner_use_by_material[caller_material],
                    owner_use_by_material[target_material] if resolution == "LOCATED" else None,
                    [] if resolution == "LOCATED" else candidate_uses,
                    bindings,
                    None,
                    resolution,
                    [caller_material, target_material],
                    None if resolution == "LOCATED" else original.get("expression"),
                )
                links_by_saved_call[call_ref] = link_ref
            continue

        hints = [row.get("displayIdentity") for row in original.get("observations", []) if row.get("displayIdentity")]
        reasons = [row.get("code") for row in original.get("observations", []) if row.get("code")]
        concrete_call_gaps[(caller_material, resolution or "UNRECORDED_RESOLUTION")].append({
            "expression": original.get("expression"),
            "resolution": resolution,
            "candidateTargetHint": hints,
            "reason": reasons[0] if reasons else "saved call resolution has no selected target",
        })

    for (caller_material, resolution), rows in sorted(concrete_call_gaps.items()):
        technical_gaps.append({
            "code": "SAVED_CALL_" + resolution,
            "subjectRefs": [caller_material],
            "shortDetail": _compact(_encode_lossless_grouped_rows(rows)),
        })

    declaration_material = {row.get("declarationRef"): row.get("materialRef") for row in packet.get("declarations", [])}
    for old_use in packet.get("uses", []):
        if old_use.get("role") == "PERSISTENCE_BINDING":
            start_material = declaration_material.get(old_use.get("declarationRef"))
            start = owner_use_by_material.get(start_material)
            if not start:
                continue
            for statement_ref in old_use.get("statementDeclarationRefs", []):
                end_material = declaration_material.get(statement_ref)
                end = owner_use_by_material.get(end_material)
                if end:
                    add_link("MAPPER_STATEMENT", start, end, [], [], None, old_use.get("candidateNature", "CANDIDATE"), [start_material, end_material], None)
        elif old_use.get("role") == "PERSISTENCE_STATEMENT":
            selected = [ref for ref in old_use.get("materialRefs", []) if ref in owner_use_by_material]
            for dependency in selected[1:]:
                add_link(
                    "XML_DEPENDENCY", owner_use_by_material[selected[0]], owner_use_by_material[dependency], [], [], None,
                    "SAVED_DEPENDENCY", [selected[0], dependency], None,
                )

    # Carry forward every saved gap with the concrete selected material/link it
    # affects.  This is a mechanical map through the immutable source map.
    gap_subject_aliases = aliases.get("gapSubjects", {})
    material_refs = {row["materialRef"] for row in source_units}
    gap_details: dict[str, list[str]] = collections.defaultdict(list)
    for origin in source_map.get("technicalGapOrigins", []):
        detail = origin.get("detail")
        if isinstance(detail, str) and detail and detail not in gap_details[origin.get("code", "")]:
            gap_details[origin.get("code", "")].append(detail)
    for gap in packet.get("technicalGaps", []):
        subject_refs: list[str] = []
        for subject in gap.get("subjectRefs", []):
            canonical = gap_subject_aliases.get(subject)
            call_ref = calls_by_canonical.get(canonical) if isinstance(canonical, str) else None
            mapped = (
                links_by_saved_call.get(subject)
                or call_sources.get(subject)
                or (links_by_saved_call.get(call_ref) if call_ref else None)
                or (call_sources.get(call_ref) if call_ref else None)
                or _source_unit_ref_to_material(subject, physical, aliases, materials)
            )
            if mapped:
                subject_refs.append(mapped)
        code = gap.get("code", "SAVED_TECHNICAL_GAP")
        technical_gaps.append({
            "code": code,
            "subjectRefs": _unique(subject_refs),
            "shortDetail": "; ".join(gap_details.get(code, [])[:3]) or "saved source gap retained",
        })
    handler_fqn = packet.get("entries", [{}])[0].get("metadata", {}).get("handlerFqn", "")
    handler_type, _, handler_name = handler_fqn.partition("#")
    handler_type = handler_type.rsplit(".", 1)[-1]
    handler_material = next(
        (row["materialRef"] for row in packet.get("declarations", [])
         if row.get("declaringType") == handler_type and row.get("name") == handler_name),
        None,
    )
    # Build model reading items after all recovery/use/link identities are
    # known, so IDs are stable and their provenance remains private.
    item_drafts: list[dict] = []
    page_draft_for_context: dict[str, str] = {}
    page_draft_for_candidate: dict[int, str] = {}

    def conditions_for(page: dict, allowed_request_ids: set[str] | None = None) -> list[dict]:
        rows = []
        for condition in page.get("requestConditions", []):
            if allowed_request_ids and condition.get("requestId") not in allowed_request_ids:
                continue
            material_ref = _source_unit_ref_to_material(condition.get("unitRef"), physical, aliases, materials)
            use_ref = page_use_by_context_material.get((page["contextId"], material_ref)) if material_ref else None
            if use_ref is None:
                use_ref = page_use_by_context_material.get((page["contextId"], "R258"))
            rows.append({
                "expression": condition.get("expression", ""),
                "branch": condition.get("branch", ""),
                "useRef": use_ref,
            })
        return rows

    def existing_page_uses(page: dict) -> list[str]:
        return _unique(page_use_by_context_material.get((page["contextId"], _source_unit_ref_to_material(unit.get("unitRef"), physical, aliases, materials))) for unit in page.get("sourceUnits", []))

    for page in page_contexts:
        identity = "page-context:" + page["contextId"]
        page_draft_for_context[page["contextId"]] = identity
        refs = existing_page_uses(page)
        page_conditions = conditions_for(page)
        item_drafts.append({
            "identity": identity,
            "entryRef": entry_ref,
            "kind": "PAGE_OPERATION",
            "label": Path(page["pagePath"]).name + "#" + page["instanceKey"].rsplit("#", 1)[-1],
            "parent": None,
            "useRefs": refs,
            "contextLinkRefs": _unique(links_by_page.get(page["contextId"], [])),
            "recordedConditions": page_conditions,
            "missing": [] if refs else [("PAGE_BODY_ABSENT", page["contextId"])],
            "conditionMissing": [condition for condition in page_conditions if condition["useRef"] is None],
            "origin": {"pageContextId": page["contextId"], "instanceKey": page["instanceKey"]},
        })

    # Saved source selectors remain separate child reading items.  The parent
    # relation exists only within exactly the same saved page context.
    for page in page_contexts:
        parent = page_draft_for_context[page["contextId"]]
        for observation in page.get("observations", []):
            if observation.get("kind") != "DIRECT_CALL":
                continue
            from_material = _source_unit_ref_to_material(observation.get("fromUnitRef"), physical, aliases, materials)
            to_material = _source_unit_ref_to_material(observation.get("toUnitRef"), physical, aliases, materials)
            refs = _unique([
                page_use_by_context_material.get((page["contextId"], from_material)),
                page_use_by_context_material.get((page["contextId"], to_material)),
            ])
            item_drafts.append({
                "identity": "selector:" + observation.get("observationId", observation.get("fromUnitRef", "")),
                "entryRef": entry_ref,
                "kind": "SOURCE_SELECTION",
                "label": observation.get("observationId", observation.get("fromUnitRef", "saved selector")),
                "parent": parent,
                "useRefs": refs,
                "contextLinkRefs": _unique(links_by_page.get(page["contextId"], [])),
                "recordedConditions": [],
                "missing": [] if refs else [("SELECTION_BODY_ABSENT", observation.get("observationId", "saved selector"))],
                "origin": {"pageContextId": page["contextId"], "observationId": observation.get("observationId")},
            })

    # Saved request conditions retain their exact TRUE/FALSE carrier.  The
    # known selected R258 wrapper is used only when that saved page context
    # actually contains it; otherwise the condition remains null and becomes a
    # concrete affected gap after reading-item refs are allocated.
    aliases_page = aliases.get("pageContexts", {})
    evidence_by_context = {page["contextId"]: page for page in page_contexts}
    saved_page_rows: list[tuple[dict, str, dict | None]] = []
    condition_carrier_by_request: dict[str, str | None] = {}
    for saved_page in packet.get("pageContexts", []):
        original = aliases_page.get(saved_page["contextRef"])
        context_id = original.get("contextId") if isinstance(original, dict) else (_parse_alias_json(original) or "")
        page = evidence_by_context.get(context_id)
        saved_page_rows.append((saved_page, context_id, page))
        carrier = page_use_by_context_material.get((context_id, "R258"))
        for condition in saved_page.get("requestConditions", []):
            condition_carrier_by_request[condition.get("requestId", "")] = carrier

    # Candidate page and request identities are always the exact saved tuple,
    # never the parallel-array order of the older projection.
    page_draft_for_candidate: dict[tuple[str, str, str], str] = {}
    links_by_candidate: dict[tuple[str, str, str], list[str]] = collections.defaultdict(list)
    for row in all_request_rows:
        request = row.get("request", row)
        key = request_key(request)
        page_path, instance_key, request_id = key
        identity = "candidate-page:" + "|".join(key)
        page_draft_for_candidate[key] = identity
        page_materials = [ref for ref in old_materials_by_path.get(page_path, []) if ref in owner_use_by_material]
        recovered_ref, recovery_error = recovery_by_page.get(key, (None, None))
        if recovered_ref:
            page_materials.append(recovered_ref)
        page_uses: list[str] = []
        for material_ref in _unique(page_materials):
            # Retain the owner use as well as this request-instance use: a
            # shared source body is not a shared page operation.
            page_uses.append(owner_use_by_material[material_ref])
            page_uses.append(add_use({
                "useRef": "PAGE_REQUEST:" + "|".join(key) + ":" + material_ref,
                "entryRef": entry_ref,
                "materialRef": material_ref,
                "role": "PAGE_REQUEST_CONTEXT",
                "purpose": "SAVED_PAGE_REQUEST",
                "executionContext": "PAGE_REQUEST:" + "|".join(key),
            }))
        missing = [] if page_uses else [((recovery_error or "PAGE_BODY_ABSENT"), page_path or instance_key)]
        request_uses_for_key = actual_request_uses.get(key, [])
        request_link = request_link_by_key.get(key)
        if page_uses and request_uses_for_key:
            local_link = add_link(
                "SAVED_PAGE_REQUEST_CONTEXT",
                page_uses[-1],
                request_uses_for_key[0],
                [], [], None, "CANDIDATE",
                [use_by_ref[page_uses[-1]]["materialRef"], use_by_ref[request_uses_for_key[0]]["materialRef"]],
                None,
            )
            links_by_candidate[key].append(local_link)
        if request_link:
            links_by_candidate[key].append(request_link)
        item_drafts.append({
            "identity": identity,
            "entryRef": entry_ref,
            "kind": "PAGE_OPERATION",
            "label": Path(page_path).name + "#" + instance_key.rsplit("#", 1)[-1],
            "parent": None,
            "useRefs": page_uses,
            "contextLinkRefs": _unique(links_by_candidate[key]),
            "recordedConditions": [],
            "missing": missing,
            "origin": {"requestId": request_id, "pagePath": page_path, "instanceKey": instance_key},
        })
        recorded_conditions = [
            {
                "expression": condition.get("expression", ""),
                "branch": condition.get("branch", ""),
                "useRef": condition_carrier_by_request.get(request_id),
            }
            for saved_page, _context_id, _page in saved_page_rows
            for condition in saved_page.get("requestConditions", [])
            if condition.get("requestId") == request_id
        ]
        request_missing = [] if request_uses_for_key and not missing else [
            ((recovery_error or "REQUEST_BODY_ABSENT"), request_id or page_path or instance_key)
        ]
        item_drafts.append({
            "identity": "request:" + "|".join(key),
            "entryRef": entry_ref,
            "kind": "REQUEST_BRANCH",
            "label": request_id or Path(page_path).name,
            "parent": identity,
            "useRefs": request_uses_for_key,
            "contextLinkRefs": _unique(links_by_candidate[key]),
            "recordedConditions": recorded_conditions,
            "missing": request_missing,
            "conditionMissing": [condition for condition in recorded_conditions if condition["useRef"] is None],
            "origin": {"requestId": request_id, "pagePath": page_path, "instanceKey": instance_key},
        })

    # Conditions from saved page contexts are copied exactly.  If an alias
    # lacks a selected carrier, it stays explicit rather than being promoted.
    for saved_page, context_id, page in saved_page_rows:
        if not saved_page.get("requestConditions"):
            continue
        parent = page_draft_for_context.get(context_id)
        refs = existing_page_uses(page) if page else []
        recorded_conditions = [
            {
                "expression": row.get("expression", ""),
                "branch": row.get("branch", ""),
                "useRef": condition_carrier_by_request.get(row.get("requestId", "")),
            }
            for row in saved_page["requestConditions"]
        ]
        item_drafts.append({
            "identity": "saved-request-branch:" + saved_page["contextRef"],
            "entryRef": entry_ref,
            "kind": "REQUEST_BRANCH",
            "label": (Path(page["pagePath"]).name if page else saved_page["contextRef"]),
            "parent": parent,
            "useRefs": refs,
            "contextLinkRefs": _unique(links_by_page.get(context_id, [])),
            "recordedConditions": recorded_conditions,
            "missing": [] if refs else [("REQUEST_BODY_ABSENT", saved_page["contextRef"])],
            "conditionMissing": [condition for condition in recorded_conditions if condition["useRef"] is None],
            "origin": {"savedPageContextRef": saved_page["contextRef"], "pageContextId": context_id},
        })

    if handler_material and handler_material in owner_use_by_material:
        item_drafts.append({
            "identity": "backend:" + handler_fqn,
            "entryRef": entry_ref,
            "kind": "BACKEND_OPERATION",
            "label": handler_fqn or packet.get("entries", [{}])[0].get("metadata", {}).get("route", "backend entry"),
            "parent": None,
            "useRefs": [owner_use_by_material[handler_material]],
            "contextLinkRefs": [],
            "recordedConditions": [],
            "missing": [],
            "origin": {"entryHandler": handler_fqn},
        })
    else:
        item_drafts.append({
            "identity": "backend:missing",
            "entryRef": entry_ref,
            "kind": "BACKEND_OPERATION",
            "label": handler_fqn or "backend entry",
            "parent": None,
            "useRefs": [],
            "contextLinkRefs": [],
            "recordedConditions": [],
            "missing": [("BACKEND_BODY_ABSENT", handler_fqn or "saved entry")],
            "origin": {"entryHandler": handler_fqn},
        })

    # Deduplicate exact draft identities only; distinct saved selector calls and
    # page instances intentionally remain separate.
    deduped: dict[str, dict] = {}
    for draft in item_drafts:
        deduped.setdefault(draft["identity"], draft)
    order = {kind: index for index, kind in enumerate(READING_ITEM_KINDS)}
    ordered = sorted(deduped.values(), key=lambda row: (row["entryRef"], order[row["kind"]], row["identity"]))
    item_ref_by_identity = {row["identity"]: "I" + str(index + 1) for index, row in enumerate(ordered)}
    reading_items: list[dict] = []
    reading_origins: list[dict] = []
    for draft in ordered:
        reasons = [{"code": code, "sourceIdentity": source_identity} for code, source_identity in draft["missing"]]
        if any(reason["code"] not in MISSING_CODES for reason in reasons):
            raise AssertionError("reading item used an unrecognized missing-source code")
        ref = item_ref_by_identity[draft["identity"]]
        reading_items.append({
            "readingItemRef": ref,
            "entryRef": draft["entryRef"],
            "kind": draft["kind"],
            "label": draft["label"],
            "parentReadingItemRef": item_ref_by_identity.get(draft["parent"]),
            "useRefs": _unique(draft["useRefs"]),
            "contextLinkRefs": _unique(draft["contextLinkRefs"]),
            "recordedConditions": draft["recordedConditions"],
            "preparationStatus": "MISSING_REQUIRED_SOURCE" if reasons else "READY",
            "missingReasons": reasons,
        })
        reading_origins.append({"readingItemRef": ref, **draft["origin"]})
        if reasons:
            technical_gaps.append({
                "code": reasons[0]["code"],
                "subjectRefs": [ref],
                "shortDetail": "required saved source was not available for this reading item",
            })
        for condition in draft.get("conditionMissing", []):
            technical_gaps.append({
                "code": "REQUEST_CONDITION_SOURCE_ABSENT",
                "subjectRefs": [ref],
                "shortDetail": _compact({
                    "expression": condition.get("expression", ""),
                    "branch": condition.get("branch", ""),
                    "reason": "saved condition has no selected source carrier",
                }),
            })

    packet_v2 = {
        "schemaVersion": INPUT_VERSION,
        "task": task,
        "bodies": bodies,
        "sourceUnits": source_units,
        "uses": uses,
        "readingItems": reading_items,
        "contextLinks": context_links,
        "technicalGaps": technical_gaps,
    }

    # All model-visible typed use/context references are short opaque aliases.
    # Original values remain only in this private receipt; bodies and source
    # expressions are intentionally not rewritten.
    use_aliases = {row["useRef"]: "U" + str(index + 1) for index, row in enumerate(uses)}
    context_aliases: dict[str, str] = {}
    for row in uses:
        original = row["executionContext"]
        context_aliases.setdefault(original, "X" + str(len(context_aliases) + 1))
    for row in uses:
        row["useRef"] = use_aliases[row["useRef"]]
        row["executionContext"] = context_aliases[row["executionContext"]]
    for link in context_links:
        link["fromUseRef"] = use_aliases[link["fromUseRef"]]
        if link.get("toUseRef") is not None:
            link["toUseRef"] = use_aliases[link["toUseRef"]]
        link["candidateUseRefs"] = [use_aliases[ref] for ref in link.get("candidateUseRefs", [])]
    for item in reading_items:
        item["useRefs"] = [use_aliases[ref] for ref in item.get("useRefs", [])]
        for condition in item.get("recordedConditions", []):
            if condition.get("useRef") is not None:
                condition["useRef"] = use_aliases[condition["useRef"]]

    # Every original material/body remains representable by its original ref.
    projected_materials = {row["materialRef"]: row for row in source_units}
    for material in packet["materials"]:
        projected = projected_materials.get(material["materialRef"])
        if not projected or projected["bodyRef"] != material.get("bodyRef"):
            raise AssertionError("old material identity/body preservation failed")
    for recovery in recovery_additions:
        recovery["requestIncrementUtf8Bytes"] = 0  # calculated after final serialization by the receipt writer
    link_counts = collections.Counter(row["linkKind"] for row in context_links)
    receipt = {
        "schemaVersion": "ontology-source-map-v3-private-thin",
        "taskRef": task["taskRef"],
        "oldBasis": {
            "included": True,
            "canonicalTaskRef": canonical_task_ref,
            "visibleTaskRef": task["taskRef"],
            "oldMaterialCount": len(packet["materials"]),
            "oldBodyCount": len(packet["bodies"]),
            "oldBodyUtf8Bytes": sum(len(row["exactText"].encode("utf-8")) for row in packet["bodies"]),
            "originalSourceMapSha256": _digest_bytes(_compact(source_map).encode("utf-8")),
        },
        "readingItemOrigins": reading_origins,
        "recoveryAdditions": recovery_additions,
        "oldRefMapping": {
            "materialRefs": [row["materialRef"] for row in packet["materials"]],
            "bodyRefs": [row["bodyRef"] for row in packet["bodies"]],
            "useRefs": [{"visible": alias, "original": original} for original, alias in use_aliases.items()],
            "executionContexts": [{"visible": alias, "original": original} for original, alias in context_aliases.items()],
        },
        "retainedSelectedConnections": {
            "javaCallLinks": link_counts["JAVA_CALL"],
            "javaArgumentBindingLinks": sum(bool(row["argumentBindings"]) for row in context_links if row["linkKind"] == "JAVA_CALL"),
            "xmlDependencyLinks": link_counts["XML_DEPENDENCY"],
            "savedPageRequestLinks": link_counts["SAVED_PAGE_REQUEST_CONTEXT"],
            "mapperStatementLinks": link_counts["MAPPER_STATEMENT"],
            "originalCandidateStates": sorted({row.get("candidateState") for page in page_contexts for row in page.get("observations", []) if row.get("candidateState")}),
            "recordedConditions": sum(len(item["recordedConditions"]) for item in reading_items),
        },
        "independentUseLinkFidelity": {
            "savedFrontendUses": [
                {
                    "savedUseRef": old_ref,
                    "useRef": use_aliases[refs[0]] if refs else None,
                    "visibleUseRefs": [use_aliases[ref] for ref in refs],
                }
                for old_ref, refs in saved_frontend_use_refs.items()
            ],
            "pageRequestLinks": [
                {"linkRef": row["linkRef"], "fromUseRef": row["fromUseRef"], "toUseRef": row.get("toUseRef")}
                for row in context_links if row["linkKind"] == "SAVED_PAGE_REQUEST_CONTEXT"
            ],
        },
        "noModelAnswerOrHtmlInInput": True,
    }
    return packet_v2, receipt


def _required_object(schema: dict, name: str) -> dict:
    if not isinstance(schema, dict) or schema.get("type") != "object":
        raise ValueError(f"{name} must be an object schema")
    return schema


def _drop_property(schema: dict, name: str) -> None:
    _required_object(schema, name)
    if name not in schema.get("properties", {}) or name not in schema.get("required", []):
        raise ValueError(f"expected saved schema property missing: {name}")
    del schema["properties"][name]
    schema["required"].remove(name)


def _walk(value: Any, visit) -> None:
    if isinstance(value, dict):
        visit(value)
        for child in value.values():
            _walk(child, visit)
    elif isinstance(value, list):
        for child in value:
            _walk(child, visit)


_ONTOLOGY_CATEGORIES = (
    "objectTypes", "identityCandidates", "properties", "relations", "actions",
    "rules", "processes", "dimensions", "measures", "metrics",
)
_PRIOR_ROOT_IDS = (
    ("evidenceSelections", "selectionRef"),
    ("facts", "factRef"),
    ("conditions", "localId"),
    ("sourceBindings", "localId"),
    ("valueStages", "localId"),
    ("businessCandidates", "candidateRef"),
    ("typeAssessments", "candidateRef"),
    ("quantityComparisons", "localId"),
    ("readingItemResults", "readingItemRef"),
    ("valueSummaries", "quantityRef"),
    ("correspondences", "localId"),
    ("unknowns", "localId"),
    ("conflicts", "localId"),
    ("orderingClaims", "localId"),
)
_PAIR_VALIDATION_KEYS = {
    "contractComplete", "semanticReviewState", "layers", "limitations",
}
_PAIR_MAP_DOMAINS = (
    "materialRefs", "useRefs", "executionContexts", "readingItemRefs",
)


def _validation_projection(value: Any, *, frozen: bool) -> dict:
    if not isinstance(value, dict) or not _PAIR_VALIDATION_KEYS.issubset(value):
        raise ValueError("pair prior validation lacks the required four fields")
    if frozen and set(value) != _PAIR_VALIDATION_KEYS:
        raise ValueError("frozen pair validation is not the exact four-field projection")
    if value.get("contractComplete") is not True:
        raise ValueError("pair prior validation is not contract-complete")
    if not isinstance(value.get("semanticReviewState"), str) or not value["semanticReviewState"]:
        raise ValueError("pair prior validation has no semantic review state")
    if not isinstance(value.get("layers"), list) or not isinstance(value.get("limitations"), list):
        raise ValueError("pair prior validation layers/limitations have the wrong shape")
    for layer in value["layers"]:
        if not isinstance(layer, dict) or set(layer) != {"layer", "status", "issues"}:
            raise ValueError("pair prior validation layer is not the existing closed shape")
        if not isinstance(layer.get("layer"), str) or not isinstance(layer.get("status"), str) or not isinstance(layer.get("issues"), list):
            raise ValueError("pair prior validation layer fields have the wrong shape")
    return {key: copy.deepcopy(value[key]) for key in _PAIR_VALIDATION_KEYS}


def _complete_v3_prior(result: Any, side: str) -> dict:
    if not isinstance(result, dict):
        raise ValueError(f"{side} prior is not an object")
    # The pinned v3 response shape is identified by its frozen v3 Schema and
    # has no response-level marker.  A supplied v1/v2 marker is nevertheless
    # an explicit incompatible wire and must fail closed.
    if result.get("schemaVersion") not in (None, RESPONSE_VERSION):
        raise ValueError(f"{side} prior is not {RESPONSE_VERSION}")
    if not isinstance(result.get("taskRef"), str) or not result["taskRef"]:
        raise ValueError(f"{side} prior has no taskRef")
    for category, _key in _PRIOR_ROOT_IDS:
        if not isinstance(result.get(category), list):
            raise ValueError(f"{side} prior lacks complete {category}")
    ontology = result.get("ontology")
    if not isinstance(ontology, dict) or any(not isinstance(ontology.get(category), list) for category in _ONTOLOGY_CATEGORIES):
        raise ValueError(f"{side} prior lacks complete ontology categories")
    if not isinstance(result.get("scopeAssessment"), dict):
        raise ValueError(f"{side} prior lacks scopeAssessment")
    return result


def _strict_prior(prior_results: Any) -> dict[str, dict]:
    """Normalize the ordered pair wire, retaining a schema-only legacy map.

    The legacy `{LEFT: response, RIGHT: response}` shape is accepted only as
    the explicit `make_schema(..., prior_results=...)` unit argument.  It is
    never a dispatchable `firstRoundResults` transport.
    """
    normalized: dict[str, dict] = {}
    if isinstance(prior_results, list):
        if len(prior_results) != 2:
            raise ValueError("ENTRY_PAIR requires exactly two ordered complete v3 priors")
        for expected, row in zip(("left", "right"), prior_results):
            if not isinstance(row, dict) or set(row) != {"side", "response", "validation"}:
                raise ValueError("ordered pair prior has an invalid transport shape")
            if row.get("side") != expected:
                raise ValueError("pair priors must be ordered left then right")
            _validation_projection(row.get("validation"), frozen=True)
            normalized[expected.upper()] = _complete_v3_prior(row.get("response"), expected.upper())
    elif isinstance(prior_results, dict) and set(prior_results) == {"LEFT", "RIGHT"}:
        # Kept only for the historical schema-only fixture.  build_request
        # refuses this shape because it has no exact frozen validation wire.
        for side in ("LEFT", "RIGHT"):
            normalized[side] = _complete_v3_prior(prior_results[side], side)
    else:
        raise ValueError("ENTRY_PAIR requires exactly LEFT and RIGHT complete v3 priors")
    if normalized["LEFT"]["taskRef"] == normalized["RIGHT"]["taskRef"]:
        raise ValueError("pair priors must retain distinct task identities")
    return normalized


def _typed_ref_schema(task_ref: str, categories: list[str], local_ids: dict[str, list[str]] | None = None) -> dict:
    properties: dict[str, Any] = {
        "taskRef": {"const": task_ref},
        "category": {"enum": categories},
        "localId": {"$ref": "#/$defs/id"},
    }
    if local_ids:
        choices = []
        for category, ids in local_ids.items():
            choices.append({
                "type": "object",
                "additionalProperties": False,
                "properties": {"taskRef": {"const": task_ref}, "category": {"const": category}, "localId": {"$ref": "#/$defs/id"}},
                "required": ["taskRef", "category", "localId"],
            })
        # Required distinct category tags make these branches disjoint. Exact
        # local-ID membership remains in the same program Validator.
        return {"anyOf": choices}
    return {"type": "object", "additionalProperties": False, "properties": properties, "required": ["taskRef", "category", "localId"]}


def _prior_catalog(priors: dict[str, dict]) -> list[dict]:
    """Return the closed five-field prior directory from actual v3 results."""
    raw: list[tuple[str, str, str, str]] = []
    for side in ("LEFT", "RIGHT"):
        result = priors[side]
        task_ref = result["taskRef"]
        for category in _ONTOLOGY_CATEGORIES:
            for row in result["ontology"][category]:
                local_id = row.get("localId") if isinstance(row, dict) else None
                if not isinstance(local_id, str) or not local_id:
                    raise ValueError(f"{side} {category} has no localId")
                raw.append((task_ref, category, local_id, side.lower()))
        for category, key in _PRIOR_ROOT_IDS:
            for row in result[category]:
                local_id = row.get(key) if isinstance(row, dict) else None
                if not isinstance(local_id, str) or not local_id:
                    raise ValueError(f"{side} {category} has no {key}")
                raw.append((task_ref, category, local_id, side.lower()))
    raw.sort(key=lambda row: row[:3])
    if len({row[:3] for row in raw}) != len(raw):
        raise ValueError("prior catalog has duplicate task/category/localId targets")
    return [
        {"ref": f"P{index}", "taskRef": task_ref, "category": category, "localId": local_id, "side": side}
        for index, (task_ref, category, local_id, side) in enumerate(raw, 1)
    ]


def _pair_input_ids(packet: dict, domain: str) -> list[str]:
    if domain == "materialRefs":
        return [row["materialRef"] for row in packet["sourceUnits"]]
    if domain == "useRefs":
        return [row["useRef"] for row in packet["uses"]]
    if domain == "executionContexts":
        return _unique([row["executionContext"] for row in packet["uses"]])
    if domain == "readingItemRefs":
        return [row["readingItemRef"] for row in packet["readingItems"]]
    raise ValueError(f"unknown pair input-map domain {domain}")


def _pair_input_packet(packet: Any, side: str) -> dict:
    if not isinstance(packet, dict) or packet.get("schemaVersion") != INPUT_VERSION:
        raise ValueError(f"{side} original packet is not {INPUT_VERSION}")
    task = packet.get("task")
    if not isinstance(task, dict) or task.get("taskKind") != "SINGLE_ENTRY":
        raise ValueError(f"{side} original packet is not a single-entry packet")
    if not isinstance(task.get("taskRef"), str) or not task["taskRef"]:
        raise ValueError(f"{side} original packet has no taskRef")
    if not isinstance(task.get("entryRefs"), list) or not task["entryRefs"]:
        raise ValueError(f"{side} original packet has no entry refs")
    for name in ("bodies", "sourceUnits", "uses", "readingItems", "contextLinks", "technicalGaps"):
        if not isinstance(packet.get(name), list):
            raise ValueError(f"{side} original packet has no {name} array")
    for domain in _PAIR_MAP_DOMAINS:
        values = _pair_input_ids(packet, domain)
        if not values or any(not isinstance(value, str) or not value for value in values) or len(values) != len(set(values)):
            raise ValueError(f"{side} original packet has duplicate or missing {domain}")
    body_refs = [row.get("bodyRef") for row in packet["bodies"] if isinstance(row, dict)]
    if len(body_refs) != len(packet["bodies"]) or len(body_refs) != len(set(body_refs)):
        raise ValueError(f"{side} original packet has invalid body refs")
    body_ids = set(body_refs)
    material_ids = set(_pair_input_ids(packet, "materialRefs"))
    use_ids = set(_pair_input_ids(packet, "useRefs"))
    link_ids = [row.get("linkRef") for row in packet["contextLinks"] if isinstance(row, dict)]
    if len(link_ids) != len(packet["contextLinks"]) or len(link_ids) != len(set(link_ids)):
        raise ValueError(f"{side} original packet has invalid context-link refs")
    link_set = set(link_ids)
    for unit in packet["sourceUnits"]:
        if not isinstance(unit, dict) or "bodyRef" not in unit or not isinstance(unit.get("entryRef"), str):
            raise ValueError(f"{side} original source unit is incomplete")
        if unit["bodyRef"] is None and unit.get("availability") == "MISSING":
            continue
        if unit["bodyRef"] not in body_ids:
            raise ValueError(f"{side} original source unit is incomplete")
    for use in packet["uses"]:
        if not isinstance(use, dict) or use.get("materialRef") not in material_ids or not isinstance(use.get("entryRef"), str):
            raise ValueError(f"{side} original use is incomplete")
    for item in packet["readingItems"]:
        if not isinstance(item, dict) or item.get("preparationStatus") != "READY":
            raise ValueError(f"{side} original reading item is not READY")
        if not isinstance(item.get("entryRef"), str):
            raise ValueError(f"{side} original reading item has no entry")
        if any(ref not in use_ids for ref in item.get("useRefs", [])):
            raise ValueError(f"{side} original reading item has an unknown use")
        if any(ref not in link_set for ref in item.get("contextLinkRefs", [])):
            raise ValueError(f"{side} original reading item has an unknown context link")
        parent = item.get("parentReadingItemRef")
        if parent is not None and parent not in _pair_input_ids(packet, "readingItemRefs"):
            raise ValueError(f"{side} original reading item has an unknown parent")
        for condition in item.get("recordedConditions", []):
            if isinstance(condition, dict) and condition.get("useRef") is not None and condition["useRef"] not in use_ids:
                raise ValueError(f"{side} original recorded condition has an unknown use")
    for link in packet["contextLinks"]:
        if not isinstance(link, dict):
            raise ValueError(f"{side} original context link is not an object")
        for field in ("fromUseRef", "toUseRef"):
            if link.get(field) is not None and link[field] not in use_ids:
                raise ValueError(f"{side} original context link has an unknown {field}")
        if any(ref not in use_ids for ref in link.get("candidateUseRefs", [])):
            raise ValueError(f"{side} original context link has an unknown candidate use")
        if any(ref not in material_ids for ref in link.get("supportMaterialRefs", [])):
            raise ValueError(f"{side} original context link has an unknown support material")
    return packet


def _pair_snapshot(snapshot: Any, side: str) -> tuple[dict, dict, dict]:
    if not isinstance(snapshot, dict) or not {"packet", "schema", "response", "validation"}.issubset(snapshot):
        raise ValueError(f"{side} snapshot lacks packet/schema/response/validation")
    packet = _pair_input_packet(snapshot["packet"], side)
    schema = snapshot["schema"]
    if not isinstance(schema, dict) or schema.get("$id") != "urn:sourceanalysis:ontology-response-v3":
        raise ValueError(f"{side} snapshot has no v3 Schema")
    response = _complete_v3_prior(snapshot["response"], side)
    if response["taskRef"] != packet["task"]["taskRef"]:
        raise ValueError(f"{side} snapshot task identities differ")
    validation = _validation_projection(snapshot["validation"], frozen=False)
    verdict = validate_result(packet, response, schema)
    if not verdict.get("valid"):
        raise ValueError(f"{side} snapshot response fails its original packet/schema validation")
    return packet, response, validation


def _next_ref(prefix: str, counters: dict[str, int]) -> str:
    counters[prefix] = counters.get(prefix, 0) + 1
    return f"{prefix}{counters[prefix]}"


def _map_required(mapping: dict[str, str], value: Any, label: str) -> str:
    if not isinstance(value, str) or value not in mapping:
        raise ValueError(f"pair remap lacks {label}: {value!r}")
    return mapping[value]


def _remap_recorded_conditions(rows: Any, use_map: dict[str, str]) -> list:
    if not isinstance(rows, list):
        raise ValueError("recordedConditions must be an array")
    copied = copy.deepcopy(rows)
    for condition in copied:
        if isinstance(condition, dict) and condition.get("useRef") is not None:
            condition["useRef"] = _map_required(use_map, condition["useRef"], "recorded-condition useRef")
    return copied


def _compose_pair_packet(task_ref: str, packets: dict[str, dict], priors: dict[str, dict], validations: dict[str, dict]) -> dict:
    if not isinstance(task_ref, str) or not task_ref:
        raise ValueError("pair taskRef must be nonempty")
    for side in ("LEFT", "RIGHT"):
        _pair_input_packet(packets.get(side), side)
        if packets[side]["task"]["taskRef"] != priors[side]["taskRef"]:
            raise ValueError(f"{side} original packet/prior task identity differs")

    counters: dict[str, int] = {}
    body_by_content: dict[tuple[str, str], str] = {}
    bodies: list[dict] = []
    source_units: list[dict] = []
    uses: list[dict] = []
    reading_items: list[dict] = []
    context_links: list[dict] = []
    technical_gaps: list[dict] = []
    task_sides: dict[str, dict] = {}

    for side in ("LEFT", "RIGHT"):
        packet = packets[side]
        entry_ids = _unique(
            list(packet["task"]["entryRefs"])
            + [row["entryRef"] for row in packet["sourceUnits"]]
            + [row["entryRef"] for row in packet["uses"]]
            + [row["entryRef"] for row in packet["readingItems"]]
        )
        entry_map = {value: _next_ref("E", counters) for value in entry_ids}
        material_map = {row["materialRef"]: _next_ref("M", counters) for row in packet["sourceUnits"]}
        use_map = {row["useRef"]: _next_ref("U", counters) for row in packet["uses"]}
        context_map = {value: _next_ref("X", counters) for value in _pair_input_ids(packet, "executionContexts")}
        reading_map = {row["readingItemRef"]: _next_ref("I", counters) for row in packet["readingItems"]}
        link_map = {row["linkRef"]: _next_ref("K", counters) for row in packet["contextLinks"]}

        body_map: dict[str, str] = {}
        for body in packet["bodies"]:
            if not isinstance(body.get("exactText"), str) or not isinstance(body.get("language"), str):
                raise ValueError(f"{side} body lacks exact text/language")
            key = (body["exactText"], body["language"])
            body_ref = body_by_content.get(key)
            if body_ref is None:
                body_ref = _next_ref("B", counters)
                body_by_content[key] = body_ref
                bodies.append({"bodyRef": body_ref, "exactText": body["exactText"], "language": body["language"]})
            body_map[body["bodyRef"]] = body_ref

        for original in packet["sourceUnits"]:
            row = copy.deepcopy(original)
            row["materialRef"] = _map_required(material_map, original["materialRef"], "source materialRef")
            row["entryRef"] = _map_required(entry_map, original["entryRef"], "source entryRef")
            row["bodyRef"] = None if original["bodyRef"] is None else _map_required(body_map, original["bodyRef"], "source bodyRef")
            source_units.append(row)
        for original in packet["uses"]:
            row = copy.deepcopy(original)
            row["useRef"] = _map_required(use_map, original["useRef"], "useRef")
            row["entryRef"] = _map_required(entry_map, original["entryRef"], "use entryRef")
            row["materialRef"] = _map_required(material_map, original["materialRef"], "use materialRef")
            row["executionContext"] = _map_required(context_map, original["executionContext"], "executionContext")
            uses.append(row)
        for original in packet["readingItems"]:
            row = copy.deepcopy(original)
            row["readingItemRef"] = _map_required(reading_map, original["readingItemRef"], "readingItemRef")
            row["entryRef"] = _map_required(entry_map, original["entryRef"], "reading entryRef")
            parent = original.get("parentReadingItemRef")
            row["parentReadingItemRef"] = None if parent is None else _map_required(reading_map, parent, "reading parent")
            row["useRefs"] = [_map_required(use_map, value, "reading useRef") for value in original.get("useRefs", [])]
            row["contextLinkRefs"] = [_map_required(link_map, value, "reading contextLinkRef") for value in original.get("contextLinkRefs", [])]
            row["recordedConditions"] = _remap_recorded_conditions(original.get("recordedConditions"), use_map)
            reading_items.append(row)
        for original in packet["contextLinks"]:
            row = copy.deepcopy(original)
            row["linkRef"] = _map_required(link_map, original["linkRef"], "context linkRef")
            for field in ("fromUseRef", "toUseRef"):
                if original.get(field) is not None:
                    row[field] = _map_required(use_map, original[field], field)
            row["candidateUseRefs"] = [_map_required(use_map, value, "candidateUseRef") for value in original.get("candidateUseRefs", [])]
            row["supportMaterialRefs"] = [_map_required(material_map, value, "supportMaterialRef") for value in original.get("supportMaterialRefs", [])]
            context_links.append(row)
        current_ref_map = {**material_map, **use_map, **context_map, **reading_map, **link_map}
        for original in packet["technicalGaps"]:
            row = copy.deepcopy(original)
            if isinstance(original.get("subjectRefs"), list):
                row["subjectRefs"] = [current_ref_map.get(value, value) for value in original["subjectRefs"]]
            technical_gaps.append(row)

        task_sides[side] = {
            "taskRef": packet["task"]["taskRef"],
            "entryRefs": [_map_required(entry_map, value, "task entryRef") for value in packet["task"]["entryRefs"]],
            "inputRefMap": {
                "materialRefs": [{"from": old, "to": material_map[old]} for old in _pair_input_ids(packet, "materialRefs")],
                "useRefs": [{"from": old, "to": use_map[old]} for old in _pair_input_ids(packet, "useRefs")],
                "executionContexts": [{"from": old, "to": context_map[old]} for old in _pair_input_ids(packet, "executionContexts")],
                "readingItemRefs": [{"from": old, "to": reading_map[old]} for old in _pair_input_ids(packet, "readingItemRefs")],
            },
        }

    return {
        "schemaVersion": INPUT_VERSION,
        "task": {
            "taskRef": task_ref,
            "taskKind": "ENTRY_PAIR",
            "entryRefs": task_sides["LEFT"]["entryRefs"] + task_sides["RIGHT"]["entryRefs"],
            "taskSides": task_sides,
        },
        "bodies": bodies,
        "sourceUnits": source_units,
        "uses": uses,
        "readingItems": reading_items,
        "contextLinks": context_links,
        "technicalGaps": technical_gaps,
        "firstRoundResults": [
            {"side": "left", "response": copy.deepcopy(priors["LEFT"]), "validation": copy.deepcopy(validations["LEFT"])},
            {"side": "right", "response": copy.deepcopy(priors["RIGHT"]), "validation": copy.deepcopy(validations["RIGHT"])},
        ],
        "priorReferenceCatalog": _prior_catalog(priors),
    }


def assemble_pair(task_ref: str, left: dict, right: dict) -> tuple[dict, dict]:
    """Assemble one private pair packet without making a model request."""
    left_packet, left_response, left_validation = _pair_snapshot(left, "LEFT")
    right_packet, right_response, right_validation = _pair_snapshot(right, "RIGHT")
    priors = {"LEFT": left_response, "RIGHT": right_response}
    if left_packet["task"]["taskRef"] == right_packet["task"]["taskRef"]:
        raise ValueError("pair snapshots must have distinct task identities")
    packet = _compose_pair_packet(
        task_ref,
        {"LEFT": left_packet, "RIGHT": right_packet},
        priors,
        {"LEFT": left_validation, "RIGHT": right_validation},
    )
    return packet, {
        "priorInputs": {"LEFT": copy.deepcopy(left_packet), "RIGHT": copy.deepcopy(right_packet)},
        "priorSchemas": {"LEFT": copy.deepcopy(left["schema"]), "RIGHT": copy.deepcopy(right["schema"])},
    }


def make_schema(saved_v1_schema: dict, packet_v2: dict, prior_results: dict[str, dict] | None = None) -> dict:
    """Adapt the saved v1 shape to the single strict private v3 Schema."""
    if packet_v2.get("schemaVersion") != INPUT_VERSION:
        raise ValueError(f"expected {INPUT_VERSION}")
    task = packet_v2.get("task", {})
    task_ref = task.get("taskRef")
    if not isinstance(task_ref, str) or not task_ref:
        raise ValueError("packet taskRef must be nonempty")
    material_refs = [row["materialRef"] for row in packet_v2.get("sourceUnits", [])]
    use_refs = [row["useRef"] for row in packet_v2.get("uses", [])]
    reading_refs = [row["readingItemRef"] for row in packet_v2.get("readingItems", [])]
    if not material_refs or not use_refs or not reading_refs or len(reading_refs) != len(set(reading_refs)):
        raise ValueError("packet source/use/reading-item refs must be complete and unique")

    priors: dict[str, dict] | None = None
    if task.get("taskKind") == "ENTRY_PAIR":
        priors = _strict_prior(prior_results or packet_v2.get("firstRoundResults"))
        task_sides = task.get("taskSides", {})
        if not isinstance(task_sides, dict) or set(task_sides) != {"LEFT", "RIGHT"}:
            raise ValueError("ENTRY_PAIR taskSides must contain exactly LEFT and RIGHT")
        for side, result in priors.items():
            expected = task_sides.get(side, {}).get("taskRef")
            if expected != result["taskRef"]:
                raise ValueError(f"{side} prior task identity differs from taskSides")
    elif prior_results is not None:
        # Reject failed/old priors even when a caller accidentally passes them
        # on a single-entry schema construction path.
        _strict_prior(prior_results)

    schema = copy.deepcopy(saved_v1_schema)
    if schema.get("$id") != "urn:sourceanalysis:ontology-response-v1":
        raise ValueError("expected immutable saved ontology-response-v1 schema")
    root = _required_object(schema, "root")
    defs = schema["$defs"]
    schema["$id"] = "urn:sourceanalysis:ontology-response-v3"
    schema["title"] = "Ontology response v3 (private source-first thin adapter)"
    root["properties"]["taskRef"] = {"const": task_ref}

    _drop_property(root, "locationReviews")
    evidence_selection = root["properties"]["evidenceSelections"]["items"]
    _drop_property(evidence_selection, "locationRef")
    binding = root["properties"]["sourceBindings"]["items"]
    _drop_property(binding, "declarationRef")
    stage = root["properties"]["valueStages"]["items"]
    _drop_property(stage, "effectLocationRefs")
    stage["properties"]["observationKind"] = {"enum": STAGE_KINDS}
    stage["properties"]["executionContext"] = {"$ref": "#/$defs/id"}
    candidate = defs["businessCandidate"]
    _drop_property(candidate, "locationRefs")
    candidate["properties"]["readingItemRefs"] = {"type": "array", "minItems": 1, "items": {"$ref": "#/$defs/providedReadingItems"}}
    candidate["required"].append("readingItemRefs")
    measure = defs["measure"]
    _drop_property(measure, "observationExitRefs")
    measure["properties"]["observationExitFactRefs"] = {"type": "array", "items": {"$ref": "#/$defs/id"}}
    measure["required"].append("observationExitFactRefs")

    object_type = defs["objectType"]
    object_type["properties"]["modelingKind"]["enum"] = ["ENTITY", "SUBTYPE", "ROLE", "GENERAL"]
    assessment = defs["typeAssessment"]
    assessment["properties"]["modelingDecision"]["enum"] = ["ENTITY", "SUBTYPE", "ROLE", "ATTRIBUTE", "SAME_AS_EXISTING", "NOT_ENTITY", "UNKNOWN", "GENERAL"]

    ordering = defs["orderingClaim"]
    for old_name in ("fromLocationRef", "toLocationRef", "guard", "executionContext", "basisRefs"):
        _drop_property(ordering, old_name)
    ordering["properties"].update({
        "localId": {"$ref": "#/$defs/id"},
        # This definition is installed after the genuine prior catalog is
        # derived.  A pair may name a real prior measure/rule only through an
        # amendment; it must never be widened from a caller-supplied catalog.
        "subjectRef": {"$ref": "#/$defs/orderingSubjectRef"},
        "fromFactRef": {"$ref": "#/$defs/id"},
        "toFactRef": {"$ref": "#/$defs/id"},
        "guardConditionRef": {"anyOf": [{"$ref": "#/$defs/id"}, {"type": "null"}]},
        "basisFactRefs": {"$ref": "#/$defs/idList"},
        "relation": {"enum": ORDER_RELATIONS},
    })
    ordering["required"].extend(["localId", "subjectRef", "fromFactRef", "toFactRef", "guardConditionRef", "basisFactRefs"])
    root["properties"]["orderingClaims"] = {"type": "array", "items": {"$ref": "#/$defs/orderingClaim"}}
    root["required"].append("orderingClaims")

    reading_result = {
        "type": "object", "additionalProperties": False,
        "properties": {
            "readingItemRef": {"$ref": "#/$defs/providedReadingItems"},
            "disposition": {"enum": READING_ITEM_DISPOSITIONS},
            "currentCandidateRefs": {"$ref": "#/$defs/idList"},
            "sourceCandidateRefs": {"$ref": "#/$defs/idList"},
            "otherCandidateRefs": {"$ref": "#/$defs/idList"},
            "relationRefs": {"$ref": "#/$defs/idList"},
            "factRefs": {"$ref": "#/$defs/idList"},
            "reason": {"type": "string", "minLength": 1},
            "gaps": {"$ref": "#/$defs/stringList"},
        },
        "required": ["readingItemRef", "disposition", "currentCandidateRefs", "sourceCandidateRefs", "otherCandidateRefs", "relationRefs", "factRefs", "reason", "gaps"],
    }
    root["properties"]["readingItemResults"] = {"type": "array", "minItems": len(reading_refs), "maxItems": len(reading_refs), "items": reading_result}
    root["required"].append("readingItemResults")
    defs["providedReferenceCatalog1"] = {"$ref": "#/$defs/id"}
    defs["providedReferenceCatalog2"] = {"$ref": "#/$defs/id"}
    defs["providedReadingItems"] = {"$ref": "#/$defs/id"}
    defs.pop("providedReferenceCatalog3", None)
    defs.pop("providedReferenceCatalog4", None)

    current_categories = [
        "objectTypes", "identityCandidates", "properties", "relations", "actions", "rules", "processes", "dimensions", "measures", "metrics",
        "evidenceSelections", "facts", "conditions", "sourceBindings", "valueStages", "businessCandidates", "typeAssessments", "quantityComparisons", "readingItemResults", "valueSummaries", "correspondences", "unknowns", "conflicts", "orderingClaims",
    ]
    defs["currentTaskScopedRef"] = _typed_ref_schema(task_ref, current_categories)
    if priors:
        catalog = _prior_catalog(priors)
        by_task: dict[str, dict[str, list[str]]] = collections.defaultdict(lambda: collections.defaultdict(list))
        for row in catalog:
            by_task[row["taskRef"]][row["category"]].append(row["localId"])
        # Prior local IDs stay lexical in the service Schema.  Enumerating all
        # genuine v3 categories keeps typed paths (including an empty
        # orderingClaims set) explicit without allowing a catalog to widen
        # actual membership; the program Validator closes it to `catalog`.
        prior_categories = list(_ONTOLOGY_CATEGORIES) + [category for category, _key in _PRIOR_ROOT_IDS]
        prior_choices = [
            _typed_ref_schema(prior_task, prior_categories, {category: [] for category in prior_categories})
            for prior_task in by_task
        ]
        defs["priorTaskScopedRef"] = {"anyOf": prior_choices} if prior_choices else {"type": "null"}
        defs["taskScopedRef"] = {"anyOf": [{"$ref": "#/$defs/currentTaskScopedRef"}, {"$ref": "#/$defs/priorTaskScopedRef"}]}
        prior_subject_choices = []
        for prior_task, categories in by_task.items():
            subject_categories = {
                category: ids for category, ids in categories.items()
                if category in {"measures", "rules"}
            }
            if subject_categories:
                prior_subject_choices.append(_typed_ref_schema(prior_task, list(subject_categories), subject_categories))
        current_subject = _typed_ref_schema(task_ref, ["measures", "rules"])
        defs["orderingSubjectRef"] = {
            "anyOf": [current_subject, *prior_subject_choices]
        }
        # v1 intentionally made these arrays unreachable.  A genuine ordered
        # pair has actual prior objects, so install the proven formal pair
        # shape with lexical IDs; the Validator closes exact membership.
        correspondence = root["properties"]["correspondences"]
        correspondence.pop("maxItems", None)
        correspondence_item = correspondence["items"]
        correspondence_item["properties"].update({
            "leftTaskRef": {"const": priors["LEFT"]["taskRef"]},
            "rightTaskRef": {"const": priors["RIGHT"]["taskRef"]},
            "leftObjectRef": {"anyOf": [{"$ref": "#/$defs/id"}, {"type": "null"}]},
            "rightObjectRef": {"anyOf": [{"$ref": "#/$defs/id"}, {"type": "null"}]},
            "priorEntityRefs": {
                "type": "object", "additionalProperties": False,
                "properties": {
                    "left": {"type": "array", "items": {"$ref": "#/$defs/id"}},
                    "right": {"type": "array", "items": {"$ref": "#/$defs/id"}},
                },
                "required": ["left", "right"],
            },
        })
        root["properties"]["amendments"].pop("maxItems", None)
    else:
        # The saved single-entry amendments/correspondences arrays both have
        # maxItems=0, so this placeholder cannot occur in an accepted response.
        defs["priorTaskScopedRef"] = {"type": "null"}
        defs["taskScopedRef"] = {"$ref": "#/$defs/currentTaskScopedRef"}
        defs["orderingSubjectRef"] = _typed_ref_schema(task_ref, ["measures", "rules"])

    # Update every old typed-reference category/task const, then scrub all
    # retired model namespaces and $ref sibling descriptions.
    old_task_ref = saved_v1_schema["properties"]["taskRef"]["const"]

    def update_node(node: dict) -> None:
        if node.get("const") == old_task_ref:
            node["const"] = task_ref
        if isinstance(node.get("enum"), list):
            node["enum"] = ["orderingClaims" if value == "locationReviews" else value for value in node["enum"]]
        values = node.get("enum", [node["const"]] if "const" in node else [])
        if values and "type" not in node:
            kinds = {_primitive_schema_type(value) for value in values}
            if len(kinds) == 1 and None not in kinds:
                node["type"] = next(iter(kinds))
        if "$ref" in node and "description" in node:
            del node["description"]

    operand = defs["operand"]
    if "oneOf" in operand:
        choices = operand["oneOf"]
        tags = [choice.get("properties", {}).get("kind", {}).get("enum") for choice in choices]
        if len(choices) != 4 or {tuple(tag or []) for tag in tags} != {("CONSTANT",), ("BINDING",), ("MEASURE",), ("EXPRESSION",)} or any("kind" not in choice.get("required", []) for choice in choices):
            raise ValueError("operand union is not the proven disjoint tagged union")
        operand["anyOf"] = operand.pop("oneOf")
    _walk(schema, update_node)
    # Front-load the existing exact-coverage contract without repeating large
    # source/use catalogues or exceeding the service's global enum budget.
    enum_sizes = []
    def count_enum(node: dict) -> None:
        if isinstance(node.get("enum"), list):
            enum_sizes.append(len(node["enum"]))
    _walk(schema, count_enum)
    if sum(enum_sizes) + len(reading_refs) <= 1000:
        defs["providedReadingItems"] = {"type": "string", "enum": reading_refs}
    raw = _compact(schema)
    retired = ("locationReviews", "locationRef", "locationRefs", "declarationRef", "declarationRefs", "sourceLocations", "declarations", "valueReadingTasks", "seedRef", "effectLocationRefs", "observationExitRefs", "providedReferenceCatalog3", "providedReferenceCatalog4", "SEQUENCE_WITHIN_GUARD")
    leftovers = [name for name in retired if name in raw]
    if leftovers:
        raise AssertionError("retired v1 names remain in v3 schema: " + ", ".join(leftovers))
    return schema


def _primitive_schema_type(value: Any) -> str | None:
    if value is None:
        return "null"
    if isinstance(value, bool):
        return "boolean"
    if isinstance(value, str):
        return "string"
    if isinstance(value, int):
        return "integer"
    if isinstance(value, float):
        return "number"
    return None


def _provider_schema_errors(schema: dict) -> list[str]:
    """Check the finite documented service restrictions before this probe.

    This supplements mature AJV validation; it does not implement JSON Schema.
    Identifier membership, ownership and coverage remain program checks.
    """
    errors: list[str] = []
    enum_count = 0
    property_count = 0

    def inspect(node: dict) -> None:
        nonlocal enum_count, property_count
        for keyword in ("not", "allOf", "oneOf", "if", "then", "else", "dependentRequired", "dependentSchemas"):
            if keyword in node:
                errors.append("unsupported Schema keyword: " + keyword)
        values = node.get("enum", [node["const"]] if "const" in node else [])
        if isinstance(node.get("enum"), list):
            enum_count += len(node["enum"])
        if values:
            kinds = {_primitive_schema_type(value) for value in values}
            if len(kinds) == 1 and None not in kinds and node.get("type") != next(iter(kinds)):
                errors.append("primitive constraint missing explicit type")
        if node.get("type") == "object":
            properties = node.get("properties", {})
            property_count += len(properties)
            if node.get("additionalProperties") is not False or set(properties) != set(node.get("required", [])):
                errors.append("object must be closed with all properties required")
            if "items" in node:
                errors.append("object contains array-only items keyword")

    _walk(schema, inspect)
    if enum_count > 1000:
        errors.append("total enum values exceed 1000")
    if property_count > 5000:
        errors.append("total object properties exceed 5000")
    return errors


_AJV_SCRIPT = r"""
const fs = require('fs');
const Ajv = require(process.argv[1]);
const payload = JSON.parse(fs.readFileSync(0, 'utf8'));
function rewrite(value) {
  if (Array.isArray(value)) return value.map(rewrite);
  if (value && typeof value === 'object') {
    const out = {};
    for (const [key, child] of Object.entries(value)) {
      const nextKey = key === '$defs' ? 'definitions' : key;
      out[nextKey] = rewrite(child);
    }
    if (typeof out.$ref === 'string') out.$ref = out.$ref.replace('#/$defs/', '#/definitions/');
    return out;
  }
  return value;
}
const schema = rewrite(payload.schema);
delete schema.$schema;
const ajv = new Ajv({allErrors: true, schemaId: 'auto', meta: false, validateSchema: false});
let result;
try {
  const validate = ajv.compile(schema);
  result = {valid: Boolean(validate(payload.result)), errors: validate.errors || []};
} catch (error) {
  result = {valid: false, errors: [{keyword: 'ajvCompile', message: String(error && error.message || error)}]};
}
process.stdout.write(JSON.stringify(result));
"""


def _ajv_validate(schema: dict, result: dict) -> list[dict]:
    if not AJV_MODULE.is_dir():
        return [{"code": "AJV_UNAVAILABLE", "detail": str(AJV_MODULE)}]
    process = subprocess.run(
        ["node", "-e", _AJV_SCRIPT, str(AJV_MODULE)],
        input=_compact({"schema": schema, "result": result}), text=True,
        stdout=subprocess.PIPE, stderr=subprocess.PIPE, check=False,
    )
    if process.returncode != 0:
        return [{"code": "AJV_EXECUTION_FAILED", "detail": process.stderr[-1000:]}]
    try:
        verdict = json.loads(process.stdout)
    except json.JSONDecodeError:
        return [{"code": "AJV_INVALID_OUTPUT", "detail": process.stdout[-1000:]}]
    if verdict.get("valid"):
        return []
    return [{"code": "SCHEMA", "detail": error} for error in verdict.get("errors", [])]


def _index(rows: list, key: str, category: str, errors: list[dict]) -> dict[str, dict]:
    values: dict[str, dict] = {}
    for row in rows if isinstance(rows, list) else []:
        value = row.get(key) if isinstance(row, dict) else None
        if not isinstance(value, str) or not value:
            errors.append({"code": "MISSING_ID", "category": category, "detail": value})
        elif value in values:
            errors.append({"code": "DUPLICATE_ID", "category": category, "detail": value})
        else:
            values[value] = row
    return values


def _typed_exists(ref: Any, task_ref: str, domains: dict[str, dict]) -> bool:
    return isinstance(ref, dict) and ref.get("taskRef") == task_ref and ref.get("localId") in domains.get(ref.get("category"), {})


def _validate_result(packet_v2: dict, result: dict, schema_v3: dict, prior_results: dict[str, dict] | None = None) -> dict:
    """Run canonical-schema validation plus strict source-first closure checks."""
    errors: list[dict] = _ajv_validate(schema_v3, result)

    def fail(code: str, detail: Any, ref: str | None = None) -> None:
        item = {"code": code, "detail": detail}
        if ref:
            item["ref"] = ref
        errors.append(item)

    task_ref = packet_v2.get("task", {}).get("taskRef")
    if result.get("taskRef") != task_ref:
        fail("TASK_REF", {"expected": task_ref, "actual": result.get("taskRef")})
    expected_items = [row["readingItemRef"] for row in packet_v2.get("readingItems", [])]
    actual_items = [row.get("readingItemRef") for row in result.get("readingItemResults", []) if isinstance(row, dict)]
    actual_counts = collections.Counter(actual_items)
    for ref in expected_items:
        if actual_counts[ref] == 0:
            fail("MISSING_READING_ITEM_RESULT", ref, ref)
        elif actual_counts[ref] > 1:
            fail("DUPLICATE_READING_ITEM_RESULT", ref, ref)
    for ref, count in actual_counts.items():
        if ref not in expected_items:
            fail("EXTRA_READING_ITEM_RESULT", ref, str(ref))
        elif count > 1:
            fail("DUPLICATE_READING_ITEM_RESULT", ref, str(ref))

    units = _index(packet_v2.get("sourceUnits", []), "materialRef", "sourceUnits", errors)
    uses = _index(packet_v2.get("uses", []), "useRef", "uses", errors)
    bodies = _index(packet_v2.get("bodies", []), "bodyRef", "bodies", errors)
    domains: dict[str, dict] = {
        "evidenceSelections": _index(result.get("evidenceSelections", []), "selectionRef", "evidenceSelections", errors),
        "facts": _index(result.get("facts", []), "factRef", "facts", errors),
        "conditions": _index(result.get("conditions", []), "localId", "conditions", errors),
        "sourceBindings": _index(result.get("sourceBindings", []), "localId", "sourceBindings", errors),
        "valueStages": _index(result.get("valueStages", []), "localId", "valueStages", errors),
        "businessCandidates": _index(result.get("businessCandidates", []), "candidateRef", "businessCandidates", errors),
        "typeAssessments": _index(result.get("typeAssessments", []), "candidateRef", "typeAssessments", errors),
        "quantityComparisons": _index(result.get("quantityComparisons", []), "localId", "quantityComparisons", errors),
        "readingItemResults": _index(result.get("readingItemResults", []), "readingItemRef", "readingItemResults", errors),
        "valueSummaries": _index(result.get("valueSummaries", []), "quantityRef", "valueSummaries", errors),
        "orderingClaims": _index(result.get("orderingClaims", []), "localId", "orderingClaims", errors),
        "correspondences": _index(result.get("correspondences", []), "localId", "correspondences", errors),
        "unknowns": _index(result.get("unknowns", []), "localId", "unknowns", errors),
        "conflicts": _index(result.get("conflicts", []), "localId", "conflicts", errors),
    }
    ontology = result.get("ontology", {})
    for category in ("objectTypes", "identityCandidates", "properties", "relations", "actions", "rules", "processes", "dimensions", "measures", "metrics"):
        domains[category] = _index(ontology.get(category, []) if isinstance(ontology, dict) else [], "localId", category, errors)

    prior_catalog: set[tuple[str, str, str]] = set()
    amended_prior_subjects: set[tuple[str, str, str]] = set()
    pair_priors: dict[str, dict] | None = None
    pair_catalog_rows: list[dict] = []
    if packet_v2.get("task", {}).get("taskKind") == "ENTRY_PAIR":
        try:
            pair_priors = _strict_prior(prior_results or packet_v2.get("firstRoundResults"))
            pair_catalog_rows = _prior_catalog(pair_priors)
            if packet_v2.get("priorReferenceCatalog") != pair_catalog_rows:
                fail("PAIR_CATALOG", "priorReferenceCatalog is not the exact actual-prior directory")
            prior_catalog = {
                (row["taskRef"], row["category"], row["localId"])
                for row in pair_catalog_rows
            }
        except (TypeError, ValueError) as exc:
            fail("PAIR_PRIOR", str(exc))

    def current_typed_ref(ref: Any) -> bool:
        return _typed_exists(ref, task_ref, domains)

    def known_typed_ref(ref: Any) -> bool:
        if current_typed_ref(ref):
            return True
        key = (
            ref.get("taskRef"), ref.get("category"), ref.get("localId")
        ) if isinstance(ref, dict) else None
        return key in prior_catalog

    def prior_side_for_task(prior_task_ref: str) -> str | None:
        if pair_priors is None:
            return None
        for side, response in pair_priors.items():
            if response.get("taskRef") == prior_task_ref:
                return side
        return None

    def mapped_current_reading_item(side: str, original_ref: str) -> str | None:
        task_sides = packet_v2.get("task", {}).get("taskSides", {})
        input_map = task_sides.get(side, {}).get("inputRefMap", {}) if isinstance(task_sides, dict) else {}
        rows = input_map.get("readingItemRefs", []) if isinstance(input_map, dict) else []
        matches = [row.get("to") for row in rows if isinstance(row, dict) and row.get("from") == original_ref]
        return matches[0] if len(matches) == 1 and isinstance(matches[0], str) else None

    for amendment in result.get("amendments", []):
        if not isinstance(amendment, dict):
            continue
        target = amendment.get("targetTaskScopedRef")
        target_key = (
            target.get("taskRef"), target.get("category"), target.get("localId")
        ) if isinstance(target, dict) else None
        if target_key not in prior_catalog:
            fail("AMENDMENT_PRIOR_TARGET", target, None)
            continue
        replacement = amendment.get("replacementRecordRef")
        if replacement is not None:
            if not current_typed_ref(replacement):
                fail("AMENDMENT_REPLACEMENT", replacement, None)
            elif replacement.get("category") != target_key[1]:
                fail("AMENDMENT_REPLACEMENT_CATEGORY", replacement, None)
            elif target_key[1] == "readingItemResults":
                side = prior_side_for_task(target_key[0])
                expected_current = mapped_current_reading_item(side, target_key[2]) if side else None
                if replacement.get("localId") != expected_current:
                    fail("AMENDMENT_READING_ITEM_SIDE", replacement, None)
        for fact_ref in amendment.get("factRefs", []):
            if fact_ref not in domains["facts"]:
                fail("AMENDMENT_FACT", fact_ref, None)
        for action in amendment.get("dependentRefActions", []):
            dependent = action.get("dependentRef") if isinstance(action, dict) else None
            prior_key = (
                dependent.get("taskRef"), dependent.get("category"), dependent.get("localId")
            ) if isinstance(dependent, dict) else None
            if not current_typed_ref(dependent) and prior_key not in prior_catalog:
                fail("AMENDMENT_DEPENDENT", dependent, None)
        if target_key[1] in {"measures", "rules"}:
            amended_prior_subjects.add(target_key)

    for correspondence in result.get("correspondences", []):
        if not isinstance(correspondence, dict):
            continue
        for side in ("left", "right"):
            task = correspondence.get(side + "TaskRef")
            expected_side = side.upper()
            expected_task = pair_priors.get(expected_side, {}).get("taskRef") if pair_priors else None
            if task != expected_task:
                fail("CORRESPONDENCE_TASK_SIDE", {"side": side, "taskRef": task}, None)
                continue
            object_ref = correspondence.get(side + "ObjectRef")
            if object_ref is not None and (task, "objectTypes", object_ref) not in prior_catalog:
                fail("CORRESPONDENCE_OBJECT_SIDE", {"side": side, "objectRef": object_ref}, None)
            prior_entities = correspondence.get("priorEntityRefs", {})
            values = prior_entities.get(side) if isinstance(prior_entities, dict) else None
            if not isinstance(values, list):
                fail("CORRESPONDENCE_ENTITY_SHAPE", side, None)
            else:
                for entity_ref in values:
                    if (task, "objectTypes", entity_ref) not in prior_catalog:
                        fail("CORRESPONDENCE_ENTITY_SIDE", {"side": side, "objectRef": entity_ref}, None)

    for selection in result.get("evidenceSelections", []):
        if not isinstance(selection, dict):
            continue
        ref = selection.get("selectionRef", "selection")
        unit = units.get(selection.get("materialRef"))
        use = uses.get(selection.get("useRef"))
        if not unit:
            fail("SELECTION_MATERIAL", selection.get("materialRef"), ref)
            continue
        if not use or use.get("materialRef") != selection.get("materialRef"):
            fail("SELECTION_MATERIAL_USE", {"material": selection.get("materialRef"), "use": selection.get("useRef")}, ref)
            continue
        body = bodies.get(unit.get("bodyRef"))
        source = body.get("exactText") if body else None
        quote = selection.get("quote")
        context = selection.get("context")
        if not isinstance(source, str) or not isinstance(quote, str) or not quote or quote not in source:
            fail("QUOTE_NOT_CONTINUOUS", quote, ref)
            continue
        positions = [index for index in range(len(source)) if source.startswith(quote, index)]
        if len(positions) != 1:
            if not isinstance(context, str) or quote not in context or context.count(quote) != 1:
                fail("QUOTE_NOT_UNIQUELY_LOCATED", quote, ref)
            else:
                context_positions = [index for index in range(len(source)) if source.startswith(context, index)]
                if len(context_positions) != 1:
                    fail("QUOTE_CONTEXT_NOT_UNIQUE", context, ref)

    for fact in result.get("facts", []):
        if isinstance(fact, dict) and fact.get("evidenceSelectionRef") not in domains["evidenceSelections"]:
            fail("FACT_EVIDENCE", fact.get("evidenceSelectionRef"), fact.get("factRef"))

    for binding in result.get("sourceBindings", []):
        if not isinstance(binding, dict):
            continue
        use = uses.get(binding.get("useRef"))
        if not use or use.get("materialRef") != binding.get("materialRef"):
            fail("BINDING_MATERIAL_USE", binding.get("useRef"), binding.get("localId"))
        for fact_ref in binding.get("factRefs", []):
            if fact_ref not in domains["facts"]:
                fail("BINDING_FACT", fact_ref, binding.get("localId"))

    for stage in result.get("valueStages", []):
        if not isinstance(stage, dict):
            continue
        use = uses.get(stage.get("useRef"))
        if not use or use.get("executionContext") != stage.get("executionContext"):
            fail("STAGE_EXECUTION_CONTEXT", stage.get("executionContext"), stage.get("localId"))
        if stage.get("bindingRef") not in domains["sourceBindings"]:
            fail("STAGE_BINDING", stage.get("bindingRef"), stage.get("localId"))
        for fact_ref in stage.get("factRefs", []):
            fact = domains["facts"].get(fact_ref)
            selection = domains["evidenceSelections"].get(fact.get("evidenceSelectionRef")) if fact else None
            if not fact or not selection or selection.get("useRef") != stage.get("useRef"):
                fail("STAGE_FACT_USE", fact_ref, stage.get("localId"))

    assessments: dict[str, list[dict]] = collections.defaultdict(list)
    for assessment in result.get("typeAssessments", []):
        if isinstance(assessment, dict):
            assessments[assessment.get("candidateRef")].append(assessment)
    for candidate_ref, candidate in domains["businessCandidates"].items():
        for use_ref in candidate.get("useRefs", []):
            if use_ref not in uses:
                fail("CANDIDATE_USE_REFERENCE", use_ref, candidate_ref)
        for condition_ref in candidate.get("typeConditions", []):
            if condition_ref not in domains["conditions"]:
                fail("CANDIDATE_CONDITION_REFERENCE", condition_ref, candidate_ref)
        for fact_ref in candidate.get("factRefs", []):
            if fact_ref not in domains["facts"]:
                fail("CANDIDATE_FACT_REFERENCE", fact_ref, candidate_ref)
        item_refs = candidate.get("readingItemRefs") if isinstance(candidate, dict) else None
        if not isinstance(item_refs, list) or not item_refs:
            fail("CANDIDATE_READING_ITEM_REFS", item_refs, candidate_ref)
        elif any(ref not in expected_items for ref in item_refs):
            fail("CANDIDATE_READING_ITEM_SCOPE", item_refs, candidate_ref)
        rows = assessments.get(candidate_ref, [])
        if len(rows) != 1:
            fail("CANDIDATE_ASSESSMENT_COUNT", len(rows), candidate_ref)
            continue
        assessment = rows[0]
        for condition_ref in assessment.get("conditionRefs", []):
            if condition_ref not in domains["conditions"]:
                fail("ASSESSMENT_CONDITION_REFERENCE", condition_ref, candidate_ref)
        for fact_ref in assessment.get("factRefs", []):
            if fact_ref not in domains["facts"]:
                fail("ASSESSMENT_FACT_REFERENCE", fact_ref, candidate_ref)
        if assessment.get("candidateDisposition") in {"RETAINED", "CORRECTED"}:
            definition = assessment.get("definitionRef")
            if not _typed_exists(definition, task_ref, domains):
                fail("CANDIDATE_DEFINITION", definition, candidate_ref)
            elif definition.get("category") == "objectTypes":
                target = domains["objectTypes"][definition["localId"]]
                if candidate_ref not in target.get("candidateRefs", []):
                    fail("OBJECT_TYPE_CANDIDATE_CLOSURE", definition, candidate_ref)

    for item_result in result.get("readingItemResults", []):
        if not isinstance(item_result, dict):
            continue
        item_ref = item_result.get("readingItemRef")
        role_fields = (("currentCandidateRefs", "CURRENT"), ("sourceCandidateRefs", "SOURCE"), ("otherCandidateRefs", None))
        for field, expected_role in role_fields:
            for candidate_ref in item_result.get(field, []):
                candidate = domains["businessCandidates"].get(candidate_ref)
                if not candidate:
                    fail("READING_ITEM_CANDIDATE", candidate_ref, str(item_ref))
                    continue
                actual_role = candidate.get("observationRole")
                if expected_role and actual_role != expected_role:
                    fail("CANDIDATE_ROLE", {"expected": expected_role, "actual": actual_role}, candidate_ref)
                if expected_role is None and actual_role not in {"OTHER", "UNKNOWN"}:
                    fail("CANDIDATE_ROLE", {"expected": "OTHER_OR_UNKNOWN", "actual": actual_role}, candidate_ref)
                if item_ref not in candidate.get("readingItemRefs", []):
                    fail("CANDIDATE_ROLE_REVERSE_READING_ITEM_REFS", item_ref, candidate_ref)
                assessment_rows = assessments.get(candidate_ref, [])
                if item_result.get("disposition") == "MODELED_SPECIFIC":
                    if len(assessment_rows) != 1 or assessment_rows[0].get("modelingDecision") == "GENERAL":
                        fail("MODELED_SPECIFIC_GENERAL", candidate_ref, candidate_ref)
                    definition = assessment_rows[0].get("definitionRef") if assessment_rows else None
                    if not _typed_exists(definition, task_ref, domains) or definition.get("category") != "objectTypes":
                        fail("MODELED_SPECIFIC_DEFINITION", definition, candidate_ref)
                    elif domains["objectTypes"][definition["localId"]].get("modelingKind") == "GENERAL":
                        fail("MODELED_SPECIFIC_GENERAL", definition, candidate_ref)
        if item_result.get("disposition") == "MODELED_SPECIFIC" and not any(item_result.get(field) for field in ("currentCandidateRefs", "sourceCandidateRefs", "otherCandidateRefs")):
            fail("MODELED_SPECIFIC_WITHOUT_CANDIDATE", item_ref, str(item_ref))
        for fact_ref in item_result.get("factRefs", []):
            if fact_ref not in domains["facts"]:
                fail("READING_ITEM_FACT", fact_ref, str(item_ref))
        for relation_ref in item_result.get("relationRefs", []):
            if relation_ref not in domains["relations"]:
                fail("READING_ITEM_RELATION", relation_ref, str(item_ref))

    for relation in ontology.get("relations", []) if isinstance(ontology, dict) else []:
        if not isinstance(relation, dict):
            continue
        if relation.get("sourceObjectRef") not in domains["objectTypes"]:
            fail("RELATION_SOURCE_OBJECT", relation.get("sourceObjectRef"), relation.get("localId"))
        if relation.get("targetObjectRef") not in domains["objectTypes"]:
            fail("RELATION_TARGET_OBJECT", relation.get("targetObjectRef"), relation.get("localId"))
        cardinality = relation.get("cardinality")
        if isinstance(cardinality, dict):
            for basis_ref in cardinality.get("basisRefs", []):
                if basis_ref not in domains["facts"]:
                    fail("RELATION_CARDINALITY_FACT", basis_ref, relation.get("localId"))
        for candidate_key, object_key in (("sourceCandidateRef", "sourceObjectRef"), ("targetCandidateRef", "targetObjectRef")):
            candidate_ref = relation.get(candidate_key)
            if candidate_ref is None:
                continue
            candidate_assessments = assessments.get(candidate_ref, [])
            if len(candidate_assessments) != 1:
                fail("RELATION_CANDIDATE_ASSESSMENT", candidate_ref, relation.get("localId"))


    summaries: dict[str, list[dict]] = collections.defaultdict(list)
    for summary in result.get("valueSummaries", []):
        if isinstance(summary, dict):
            summaries[summary.get("quantityRef")].append(summary)
    for measure_ref, measure in domains["measures"].items():
        rows = summaries.get(measure_ref, [])
        if len(rows) != 1:
            fail("MEASURE_SUMMARY_COUNT", len(rows), measure_ref)
            continue
        summary = rows[0]
        if summary.get("staticStatus") == "COMPLETE_WITHIN_PROVIDED_SCOPE" and not measure.get("observationExitFactRefs"):
            fail("COMPLETE_MEASURE_WITHOUT_EXIT", measure_ref, measure_ref)
        for reference_field, domain in (("objectRefs", "objectTypes"), ("sourceBindingRefs", "sourceBindings"), ("selfBindingRefs", "sourceBindings"), ("directInputBindings", "sourceBindings"), ("stageRefs", "valueStages"), ("observationExitFactRefs", "facts")):
            for reference in measure.get(reference_field, []):
                if reference not in domains[domain]:
                    fail("MEASURE_REFERENCE", {"field": reference_field, "value": reference}, measure_ref)

    # `idList` is deliberately schema-generic.  The following closure is the
    # semantic category check for every v3 reference-bearing field, using no
    # control-flow reconstruction or business-name heuristics.
    def rows(value: Any) -> list[dict]:
        return value if isinstance(value, list) else []

    def refs(value: Any, category: str, target: str) -> None:
        for reference in rows(value):
            if reference not in domains.get(category, {}):
                fail("REFERENCE_CLOSURE", {"target": target, "category": category, "ref": reference}, target)

    def use_refs(value: Any, target: str) -> None:
        for reference in rows(value):
            if reference not in uses:
                fail("USE_REFERENCE", reference, target)

    def common(value: dict, target: str) -> None:
        use_refs(value.get("useRefs"), target + ".useRefs")
        refs(value.get("conditionRefs"), "conditions", target + ".conditionRefs")
        refs(value.get("factRefs"), "facts", target + ".factRefs")

    def expression(value: Any, target: str, depth: int = 0) -> None:
        if not isinstance(value, dict) or depth > 40:
            fail("EXPRESSION_ARITY", "bounded expression object", target)
            return
        operator = value.get("operator")
        operands = rows(value.get("operands"))
        size = len(operands)
        arity = {
            "ADD": size >= 2,
            "MULTIPLY": size >= 2,
            "AND": size >= 2,
            "OR": size >= 2,
            "SUBTRACT": size == 2,
            "DIVIDE": size == 2,
            "EQ": size == 2,
            "NE": size == 2,
            "GT": size == 2,
            "GTE": size == 2,
            "LT": size == 2,
            "LTE": size == 2,
            "ABS": size == 1,
            "NEGATE": size == 1,
            "NOT": size == 1,
            "SUM": size == 1,
            "ROUND": 1 <= size <= 2,
            "CONVERT": 1 <= size <= 2,
            "COALESCE": size >= 1,
            "MIN": size >= 1,
            "MAX": size >= 1,
            "REJECT": size <= 1,
            "THROW": size <= 1,
            "UNKNOWN_OPERATOR": isinstance(value.get("gap"), str) and bool(value.get("gap")),
        }.get(operator, False)
        if not arity:
            fail("EXPRESSION_ARITY", {"operator": operator, "operandCount": size}, target)
        refs(value.get("conditionRefs"), "conditions", target + ".conditionRefs")
        result_binding = value.get("resultBindingRef")
        if result_binding is not None and result_binding not in domains["sourceBindings"]:
            fail("EXPRESSION_BINDING", result_binding, target)
        for operand in operands:
            if not isinstance(operand, dict):
                fail("EXPRESSION_OPERAND", operand, target)
            elif operand.get("kind") == "BINDING":
                if operand.get("bindingRef") not in domains["sourceBindings"]:
                    fail("EXPRESSION_BINDING", operand.get("bindingRef"), target)
            elif operand.get("kind") == "MEASURE":
                if operand.get("measureRef") not in domains["measures"]:
                    fail("EXPRESSION_MEASURE", operand.get("measureRef"), target)
            elif operand.get("kind") == "EXPRESSION":
                expression(operand.get("expression"), target, depth + 1)

    for category in ("objectTypes", "identityCandidates", "properties", "relations", "actions", "rules", "processes", "dimensions", "measures", "metrics"):
        for local_id, record in domains[category].items():
            common(record, category + "." + local_id)

    for local_id, record in domains["objectTypes"].items():
        parent = record.get("baseObjectRef")
        if parent not in (None, "") and parent not in domains["objectTypes"]:
            fail("OBJECT_BASE_REFERENCE", parent, local_id)
        refs(record.get("candidateRefs"), "businessCandidates", "objectTypes.candidateRefs")
        for discriminator in rows(record.get("typeDiscriminators")):
            if isinstance(discriminator, dict):
                expression(discriminator.get("expression"), "objectTypes.discriminator")
                refs(discriminator.get("factRefs"), "facts", "objectTypes.discriminator.factRefs")
    for local_id, record in domains["identityCandidates"].items():
        if record.get("objectRef") not in domains["objectTypes"]:
            fail("IDENTITY_OBJECT_REFERENCE", record.get("objectRef"), local_id)
    for local_id, record in domains["properties"].items():
        if record.get("ownerObjectRef") not in domains["objectTypes"]:
            fail("PROPERTY_OWNER_REFERENCE", record.get("ownerObjectRef"), local_id)
        refs(record.get("readConditionRefs"), "conditions", "properties.readConditionRefs")
        refs(record.get("writeConditionRefs"), "conditions", "properties.writeConditionRefs")
    for local_id, record in domains["actions"].items():
        refs(record.get("participantObjectRefs"), "objectTypes", "actions.participantObjectRefs")
        refs(record.get("inputRefs"), "sourceBindings", "actions.inputRefs")
        refs(record.get("outputRefs"), "sourceBindings", "actions.outputRefs")
        refs(record.get("preconditionRefs"), "conditions", "actions.preconditionRefs")
        refs(record.get("ruleRefs"), "rules", "actions.ruleRefs")
    for local_id, record in domains["rules"].items():
        refs(record.get("actionRefs"), "actions", "rules.actionRefs")
        refs(record.get("objectRefs"), "objectTypes", "rules.objectRefs")
        refs(record.get("configurationRefs"), "sourceBindings", "rules.configurationRefs")
        refs(record.get("loopConditionRefs"), "conditions", "rules.loopConditionRefs")
        expression(record.get("predicate"), "rules." + local_id)
    for local_id, record in domains["processes"].items():
        refs(record.get("entryConditionRefs"), "conditions", "processes.entryConditionRefs")
        refs(record.get("exitConditionRefs"), "conditions", "processes.exitConditionRefs")
        refs(record.get("actionRefs"), "actions", "processes.actionRefs")
        process_stages: set[str] = set()
        for stage_record in rows(record.get("stages")):
            if not isinstance(stage_record, dict):
                fail("PROCESS_STAGE", stage_record, local_id)
                continue
            stage_id = stage_record.get("localId")
            if stage_id in process_stages:
                fail("PROCESS_STAGE_DUPLICATE", stage_id, local_id)
            process_stages.add(stage_id)
            use_refs(stage_record.get("useRefs"), "process.stage.useRefs")
            refs(stage_record.get("actionRefs"), "actions", "process.stage.actionRefs")
            refs(stage_record.get("conditionRefs"), "conditions", "process.stage.conditionRefs")
            refs(stage_record.get("factRefs"), "facts", "process.stage.factRefs")
        for transition in rows(record.get("transitions")):
            if not isinstance(transition, dict):
                fail("PROCESS_TRANSITION", transition, local_id)
                continue
            for endpoint in (transition.get("fromStageRef"), transition.get("toStageRef")):
                if endpoint is not None and endpoint not in process_stages:
                    code = "PROCESS_VALUE_STAGE_SCOPE" if endpoint in domains["valueStages"] else "PROCESS_STAGE_REFERENCE"
                    fail(code, endpoint, local_id)
            refs(transition.get("conditionRefs"), "conditions", "process.transition.conditionRefs")
    for local_id, record in domains["dimensions"].items():
        if record.get("observedObjectRef") not in domains["objectTypes"]:
            fail("DIMENSION_OBJECT_REFERENCE", record.get("observedObjectRef"), local_id)
        refs(record.get("propertyRefs"), "properties", "dimensions.propertyRefs")
        refs(record.get("relationRefs"), "relations", "dimensions.relationRefs")
    for local_id, record in domains["measures"].items():
        expression(record.get("expression"), "measures." + local_id)
        refs(record.get("objectRefs"), "objectTypes", "measures.objectRefs")
        refs(record.get("sourceBindingRefs"), "sourceBindings", "measures.sourceBindingRefs")
        refs(record.get("selfBindingRefs"), "sourceBindings", "measures.selfBindingRefs")
        refs(record.get("directInputBindings"), "sourceBindings", "measures.directInputBindings")
        refs(record.get("stageRefs"), "valueStages", "measures.stageRefs")
        refs(record.get("filterConditionRefs"), "conditions", "measures.filterConditionRefs")
        refs(record.get("joinRelationRefs"), "relations", "measures.joinRelationRefs")
        refs(record.get("observationExitFactRefs"), "facts", "measures.observationExitFactRefs")
    for local_id, record in domains["metrics"].items():
        expression(record.get("expression"), "metrics." + local_id)
        refs(record.get("operandRefs"), "measures", "metrics.operandRefs")
        refs(record.get("measureRefs"), "measures", "metrics.measureRefs")
        refs(record.get("dimensionRefs"), "dimensions", "metrics.dimensionRefs")
        refs(record.get("filterConditionRefs"), "conditions", "metrics.filterConditionRefs")
        refs(record.get("comparisonRefs"), "quantityComparisons", "metrics.comparisonRefs")
    for local_id, record in domains["conditions"].items():
        use_refs(record.get("useRefs"), "conditions.useRefs")
        refs(record.get("factRefs"), "facts", "conditions.factRefs")
        refs(record.get("childConditionRefs"), "conditions", "conditions.childConditionRefs")
        expression(record.get("expression"), "conditions." + local_id)
    for local_id, record in domains["quantityComparisons"].items():
        if record.get("leftQuantityRef") not in domains["measures"]:
            fail("COMPARISON_LEFT_MEASURE", record.get("leftQuantityRef"), local_id)
        if record.get("rightQuantityRef") not in domains["measures"]:
            fail("COMPARISON_RIGHT_MEASURE", record.get("rightQuantityRef"), local_id)
        refs(record.get("conditionRefs"), "conditions", "quantityComparisons.conditionRefs")
        refs(record.get("factRefs"), "facts", "quantityComparisons.factRefs")
        for decision in (record.get("difference"), record.get("ratio")):
            if isinstance(decision, dict) and decision.get("metricRef") is not None and decision.get("metricRef") not in domains["metrics"]:
                fail("COMPARISON_METRIC", decision.get("metricRef"), local_id)
    for local_id, record in domains["valueStages"].items():
        refs(record.get("applicableConditionRefs"), "conditions", "valueStages.applicableConditionRefs")
    for quantity_ref, summary in domains["valueSummaries"].items():
        if quantity_ref not in domains["measures"]:
            fail("VALUE_SUMMARY_MEASURE", quantity_ref, quantity_ref)
        refs(summary.get("sourceFactRefs"), "facts", "valueSummaries.sourceFactRefs")
        refs(summary.get("stageRefs"), "valueStages", "valueSummaries.stageRefs")
        if summary.get("staticStatus") == "PARTIAL" and not rows(summary.get("staticGaps")):
            fail("PARTIAL_MEASURE_WITHOUT_STATIC_GAP", quantity_ref, quantity_ref)

    for local_id, record in domains["unknowns"].items():
        subject = record.get("subjectRef")
        if subject is not None and not known_typed_ref(subject):
            fail("UNKNOWN_SUBJECT_REFERENCE", subject, local_id)
        refs(record.get("factRefs"), "facts", "unknowns.factRefs")
    for local_id, record in domains["conflicts"].items():
        for subject in record.get("subjectRefs", []):
            if not known_typed_ref(subject):
                fail("CONFLICT_SUBJECT_REFERENCE", subject, local_id)
        refs(record.get("factRefs"), "facts", "conflicts.factRefs")

    for candidate_ref, candidate in domains["businessCandidates"].items():
        for item_ref in candidate.get("readingItemRefs", []) if isinstance(candidate, dict) else []:
            item_result = domains["readingItemResults"].get(item_ref)
            role_field = {
                "CURRENT": "currentCandidateRefs",
                "SOURCE": "sourceCandidateRefs",
                "OTHER": "otherCandidateRefs",
                "UNKNOWN": "otherCandidateRefs",
            }.get(candidate.get("observationRole"))
            if not item_result or not role_field or candidate_ref not in item_result.get(role_field, []):
                fail("CANDIDATE_READING_ITEM_REFS_REVERSE", {"candidate": candidate_ref, "readingItemRefs": [item_ref]}, candidate_ref)
    merge_edges: dict[str, str] = {}
    for candidate_ref, assessment_rows in assessments.items():
        if len(assessment_rows) != 1:
            continue
        assessment = assessment_rows[0]
        if assessment.get("candidateDisposition") == "MERGED":
            target = assessment.get("mergeIntoCandidateRef")
            if target not in domains["businessCandidates"] or target == candidate_ref:
                fail("MERGED_CANDIDATE_PATH", target, candidate_ref)
            else:
                merge_edges[candidate_ref] = target
    for start in merge_edges:
        seen: set[str] = set()
        cursor = start
        while cursor in merge_edges:
            if cursor in seen:
                fail("MERGED_CANDIDATE_CYCLE", cursor, start)
                break
            seen.add(cursor)
            cursor = merge_edges[cursor]

    # Ownership is bidirectional. A parent/support definition may be empty,
    # but cannot also claim a candidate whose final assessment chose a child
    # or an unrelated definition. Resolve existing merge links, never names.
    def candidate_definition(candidate_ref: str) -> Any:
        seen: set[str] = set()
        while candidate_ref not in seen:
            seen.add(candidate_ref)
            assessment_rows = assessments.get(candidate_ref, [])
            if len(assessment_rows) != 1:
                return None
            assessment = assessment_rows[0]
            if assessment.get("candidateDisposition") == "MERGED":
                candidate_ref = merge_edges.get(candidate_ref)
                if candidate_ref is None:
                    return None
                continue
            if assessment.get("candidateDisposition") in {"RETAINED", "CORRECTED"}:
                return assessment.get("definitionRef")
            return None
        return None

    for object_ref, definition in domains["objectTypes"].items():
        expected = {"taskRef": task_ref, "category": "objectTypes", "localId": object_ref}
        for candidate_ref in definition.get("candidateRefs", []):
            actual = candidate_definition(candidate_ref)
            if actual != expected:
                fail("OBJECT_TYPE_CANDIDATE_BACKLINK", {"candidateRef": candidate_ref, "expectedDefinition": expected, "actualDefinition": actual}, object_ref)

    # Compare the whole typed endpoint after resolving the same merge chain
    # used for definition backlinks. Local IDs may coincide across categories.
    for relation in rows(ontology.get("relations")):
        for candidate_key, object_key in (("sourceCandidateRef", "sourceObjectRef"), ("targetCandidateRef", "targetObjectRef")):
            candidate_ref = relation.get(candidate_key)
            if candidate_ref is not None and len(assessments.get(candidate_ref, [])) == 1:
                expected = {"taskRef": task_ref, "category": "objectTypes", "localId": relation.get(object_key)}
                if candidate_definition(candidate_ref) != expected:
                    fail("RELATION_ENDPOINT_CLOSURE", candidate_ref, relation.get("localId"))

    for item_result in rows(result.get("readingItemResults")):
        if item_result.get("disposition") in {"MODELED_SPECIFIC", "GENERIC_SUPPORTED"} and not item_result.get("factRefs"):
            fail("SUPPORTED_READING_ITEM_WITHOUT_FACT", item_result.get("readingItemRef"), item_result.get("readingItemRef"))

    def fact_context(fact_ref: str) -> str | None:
        fact = domains["facts"].get(fact_ref)
        selection = domains["evidenceSelections"].get(fact.get("evidenceSelectionRef")) if fact else None
        use = uses.get(selection.get("useRef")) if selection else None
        return use.get("executionContext") if use else None

    ordering_edges: dict[str, set[str]] = collections.defaultdict(set)
    ordering_kinds: dict[tuple[str, str], set[str]] = collections.defaultdict(set)
    for local_id, claim in domains["orderingClaims"].items():
        subject = claim.get("subjectRef")
        subject_key = (
            subject.get("taskRef"), subject.get("category"), subject.get("localId")
        ) if isinstance(subject, dict) else None
        subject_is_current = current_typed_ref(subject) and subject.get("category") in {"measures", "rules"}
        subject_is_amended_prior = subject_key in amended_prior_subjects
        if not subject_is_current and not subject_is_amended_prior:
            fail("ORDERING_SUBJECT", subject, local_id)
        from_fact, to_fact = claim.get("fromFactRef"), claim.get("toFactRef")
        if from_fact not in domains["facts"] or to_fact not in domains["facts"]:
            fail("ORDERING_FACT", {"from": from_fact, "to": to_fact}, local_id)
        refs(claim.get("basisFactRefs"), "facts", "ordering.basisFactRefs")
        if not rows(claim.get("basisFactRefs")):
            fail("ORDERING_BASIS", "empty", local_id)
        guard = claim.get("guardConditionRef")
        if guard is not None and guard not in domains["conditions"]:
            fail("ORDERING_GUARD", guard, local_id)
        if from_fact == to_fact:
            fail("ORDERING_SELF_CYCLE", from_fact, local_id)
        first_context, second_context = fact_context(from_fact), fact_context(to_fact)
        if first_context and second_context and first_context != second_context:
            fail("ORDERING_CONTEXT", {"from": first_context, "to": second_context}, local_id)
        relation = claim.get("relation")
        pair = (from_fact, to_fact)
        ordering_kinds[pair].add(relation)
        if relation == "LOOP_CARRIED" and claim.get("iterationBoundary") is None:
            fail("ORDERING_LOOP_BOUNDARY", local_id, local_id)
        if relation == "SEQUENCE" and from_fact in domains["facts"] and to_fact in domains["facts"]:
            ordering_edges[from_fact].add(to_fact)
    for pair, kinds in ordering_kinds.items():
        if "SEQUENCE" in kinds and "BRANCH_ALTERNATIVE" in kinds:
            fail("ORDERING_FALSE_CYCLE", pair, "ordering")
    marks: dict[str, int] = {}
    def visit(node: str) -> None:
        if marks.get(node) == 1:
            fail("ORDERING_CYCLE", node, "ordering")
            return
        if marks.get(node) == 2:
            return
        marks[node] = 1
        for successor in ordering_edges.get(node, set()):
            visit(successor)
        marks[node] = 2
    for node in ordering_edges:
        visit(node)

    if packet_v2.get("task", {}).get("taskKind") == "ENTRY_PAIR":
        try:
            _strict_prior(prior_results or packet_v2.get("firstRoundResults"))
        except (TypeError, ValueError) as exc:
            fail("PAIR_PRIOR", str(exc))
    return {"valid": not errors, "errors": errors}


def validate_result(packet_v2: dict, result: dict, schema_v3: dict, prior_results: dict[str, dict] | None = None) -> dict:
    """Return structured rejection diagnostics even for malformed JSON shapes."""
    try:
        return _validate_result(packet_v2, result, schema_v3, prior_results)
    except (AttributeError, KeyError, TypeError, ValueError) as exc:
        return {"valid": False, "errors": [{"code": "VALIDATOR_EXCEPTION", "detail": str(exc)}]}


def _pair_dispatch_ready(packet: dict, schema: dict, prior_inputs: Any, prior_schemas: Any) -> bool:
    """Recompose the visible pair from private originals before dispatch."""
    try:
        if not isinstance(prior_inputs, dict) or set(prior_inputs) != {"LEFT", "RIGHT"}:
            return False
        if not isinstance(prior_schemas, dict) or set(prior_schemas) != {"LEFT", "RIGHT"}:
            return False
        if not isinstance(packet.get("firstRoundResults"), list):
            return False
        priors = _strict_prior(packet["firstRoundResults"])
        validations = {
            "LEFT": _validation_projection(packet["firstRoundResults"][0]["validation"], frozen=True),
            "RIGHT": _validation_projection(packet["firstRoundResults"][1]["validation"], frozen=True),
        }
        originals = {
            "LEFT": _pair_input_packet(prior_inputs["LEFT"], "LEFT"),
            "RIGHT": _pair_input_packet(prior_inputs["RIGHT"], "RIGHT"),
        }
        task_ref = packet.get("task", {}).get("taskRef")
        expected = _compose_pair_packet(task_ref, originals, priors, validations)
        if packet != expected:
            return False
        if not isinstance(schema, dict) or schema.get("$id") != "urn:sourceanalysis:ontology-response-v3":
            return False
        root = schema.get("$defs", {}).get("root", schema)
        if root.get("properties", {}).get("taskRef", {}).get("const") != task_ref:
            return False
        for side in ("LEFT", "RIGHT"):
            original_schema = prior_schemas[side]
            if not isinstance(original_schema, dict) or original_schema.get("$id") != "urn:sourceanalysis:ontology-response-v3":
                return False
            verdict = validate_result(originals[side], priors[side], original_schema)
            if not verdict.get("valid"):
                return False
        return True
    except (AttributeError, KeyError, TypeError, ValueError):
        return False


def build_request(packet: dict, schema: dict, instructions: str, prior_inputs: dict[str, dict] | None = None, prior_schemas: dict[str, dict] | None = None) -> dict:
    """Build metrics for a request without sending or truncating any content."""
    if not isinstance(instructions, str) or not instructions:
        raise ValueError("instructions must be nonempty exact prompt text")
    missing = [
        item.get("readingItemRef") for item in packet.get("readingItems", [])
        if item.get("preparationStatus") != "READY"
    ]
    request_text = instructions + "\n\n" + _compact(packet)
    request_bytes = len(request_text.encode("utf-8"))
    schema_bytes = len(_compact(schema).encode("utf-8"))
    total = request_bytes + schema_bytes
    pair_ready = True
    if packet.get("task", {}).get("taskKind") == "ENTRY_PAIR":
        pair_ready = _pair_dispatch_ready(packet, schema, prior_inputs, prior_schemas)
    ready = not missing and pair_ready and not _provider_schema_errors(schema) and len(request_text) <= KNOWN_STDIN_CHARACTER_LIMIT and total <= DEFAULT_VISIBLE_INPUT_BYTE_LIMIT
    return {
        "requestText": request_text,
        "requestBytes": request_bytes,
        "requestCharacters": len(request_text),
        "schemaCompactBytes": schema_bytes,
        "totalInputBytes": total,
        "ready": ready,
        "missingReadingItemRefs": missing,
    }


def _write_compact(path: Path, value: Any) -> None:
    path.write_text(_compact(value) + "\n", encoding="utf-8")


def prepare(entry_id: str, output_dir: Path | str) -> None:
    """Freeze six immutable private artifacts for one R0 baseline entry."""
    destination = Path(output_dir)
    if destination.exists():
        if not destination.is_dir() or any(destination.iterdir()):
            raise FileExistsError(f"private output directory is not fresh: {destination}")
    else:
        destination.mkdir(parents=True)
    packet, evidence, source_map, saved_schema, sample = _load_saved_entry(entry_id)
    input_v2, private_map = project_input(packet, evidence, source_map, FIXED_SOURCE_ROOT)
    schema_v3 = make_schema(saved_schema, input_v2)
    instructions = _instructions_for(input_v2["task"]["taskKind"])
    request = build_request(input_v2, schema_v3, instructions)

    # Attribute recovered source by a removal-based serialized-request delta.
    # Each recovery group is added exactly once in fixed addition order; shared
    # JSON-envelope and Schema changes are recorded separately rather than
    # cloning the whole packet once per file.
    recovery_refs = {row["materialRef"] for row in private_map["recoveryAdditions"]}
    measured_sections = ("task", "bodies", "sourceUnits", "uses", "readingItems", "contextLinks", "technicalGaps")

    def packet_without_unselected_recoveries(allowed: set[str]) -> dict:
        variant = copy.deepcopy(input_v2)
        available_materials = {
            row["materialRef"] for row in variant["sourceUnits"]
            if row["materialRef"] not in recovery_refs or row["materialRef"] in allowed
        }
        variant["sourceUnits"] = [row for row in variant["sourceUnits"] if row["materialRef"] in available_materials]
        body_refs = {row.get("bodyRef") for row in variant["sourceUnits"] if row.get("bodyRef")}
        variant["bodies"] = [row for row in variant["bodies"] if row["bodyRef"] in body_refs]
        variant["uses"] = [row for row in variant["uses"] if row["materialRef"] in available_materials]
        available_uses = {row["useRef"] for row in variant["uses"]}
        variant["contextLinks"] = [
            row for row in variant["contextLinks"]
            if row["fromUseRef"] in available_uses
            and (row.get("toUseRef") is None or row["toUseRef"] in available_uses)
            and set(row.get("candidateUseRefs", [])).issubset(available_uses)
            and set(row.get("supportMaterialRefs", [])).issubset(available_materials)
        ]
        available_links = {row["linkRef"] for row in variant["contextLinks"]}
        items = [
            row for row in variant["readingItems"]
            if set(row.get("useRefs", [])).issubset(available_uses)
            and set(row.get("contextLinkRefs", [])).issubset(available_links)
        ]
        # A child whose recovered parent was removed is itself a recovery-owned
        # organization record and must not remain in the baseline packet.
        changed = True
        while changed:
            item_refs = {row["readingItemRef"] for row in items}
            retained = [
                row for row in items
                if row.get("parentReadingItemRef") is None or row["parentReadingItemRef"] in item_refs
            ]
            changed = len(retained) != len(items)
            items = retained
        variant["readingItems"] = items
        valid_items = {row["readingItemRef"] for row in items}
        variant["technicalGaps"] = [
            row for row in variant["technicalGaps"]
            if not any(ref.startswith("I") and ref not in valid_items for ref in row.get("subjectRefs", []))
        ]
        return variant

    def measure_variant(allowed: set[str]) -> tuple[dict, dict, dict, dict[str, int]]:
        variant = packet_without_unselected_recoveries(allowed)
        variant_schema = make_schema(saved_schema, variant)
        variant_request = build_request(variant, variant_schema, instructions)
        section_sizes = {name: _utf8_bytes(variant.get(name)) for name in measured_sections}
        return variant, variant_schema, variant_request, section_sizes

    _base_packet, _base_schema, base_request, base_sections = measure_variant(set())
    selected_recoveries: set[str] = set()
    previous_request = base_request
    previous_sections = base_sections
    for recovery in private_map["recoveryAdditions"]:
        selected_recoveries.add(recovery["materialRef"])
        _variant, variant_schema, variant_request, variant_sections = measure_variant(selected_recoveries)
        section_deltas = {name: variant_sections[name] - previous_sections[name] for name in measured_sections}
        packet_delta = _utf8_bytes(_variant) - _utf8_bytes(packet_without_unselected_recoveries(selected_recoveries - {recovery["materialRef"]}))
        schema_delta = variant_request["schemaCompactBytes"] - previous_request["schemaCompactBytes"]
        recovery["componentDeltaUtf8Bytes"] = section_deltas
        recovery["sharedOrganizationIncrementUtf8Bytes"] = packet_delta - sum(section_deltas.values())
        recovery["schemaIncrementUtf8Bytes"] = schema_delta
        recovery["requestIncrementUtf8Bytes"] = variant_request["totalInputBytes"] - previous_request["totalInputBytes"]
        previous_request = variant_request
        previous_sections = variant_sections
    if previous_request["totalInputBytes"] != request["totalInputBytes"]:
        raise AssertionError("recovery accounting did not reconcile to final request")
    old_body_refs = {row["bodyRef"] for row in packet["bodies"]}
    old_body_text = {row["bodyRef"]: row["exactText"] for row in packet["bodies"]}
    projected_body_text = {row["bodyRef"]: row["exactText"] for row in input_v2["bodies"]}
    fidelity = {
        "schemaVersion": "source-first-fidelity-v2-private-thin",
        "entryId": entry_id,
        "taskRef": input_v2["task"]["taskRef"],
        "oldBasisIncluded": {
            "allBodiesPreserved": all(projected_body_text.get(ref) == text for ref, text in old_body_text.items()),
            "allMaterialIdentitiesPreserved": all(any(unit["materialRef"] == material["materialRef"] and unit.get("bodyRef") == material.get("bodyRef") for unit in input_v2["sourceUnits"]) for material in packet["materials"]),
            "oldBodyCount": len(old_body_refs),
            "oldMaterialCount": len(packet["materials"]),
        },
        "recoveryAdditions": private_map["recoveryAdditions"],
        "sizes": {
            "originalSourceTextBytes": sum(len(row["exactText"].encode("utf-8")) for row in packet["bodies"]),
            "organizationInputBytes": _utf8_bytes(input_v2),
            "sectionSizesUtf8Bytes": {name: _utf8_bytes(input_v2.get(name)) for name in measured_sections},
            "baselineInputBytes": base_request["totalInputBytes"],
            "recoveryDeltaBytes": request["totalInputBytes"] - base_request["totalInputBytes"],
            "promptBytes": len(instructions.encode("utf-8")),
            "schemaBytes": request["schemaCompactBytes"],
            "requestTextBytes": request["requestBytes"],
            "finalInputBytes": request["totalInputBytes"],
            "finalInputMB": request["totalInputBytes"] / 1_000_000,
            "requestCharacters": request["requestCharacters"],
            "configuredOutputReserveBytes": packet.get("outputReserveBytes", 1_000_000),
        },
        "readiness": {"ready": request["ready"], "missingReadingItemRefs": request["missingReadingItemRefs"]},
        "noModelResultOrHtmlInInput": True,
    }
    manifest = {
        "schemaVersion": "source-first-private-input-manifest-v2",
        "entryId": entry_id,
        "taskRef": input_v2["task"]["taskRef"],
        "profile": PROFILE_VERSION,
        "inputSchema": INPUT_VERSION,
        "responseSchema": RESPONSE_VERSION,
        "promptProfile": "source-first-v2",
        "baselineOutcomePath": sample["outcomePath"],
        "baselineOutcomeSha256": sample["outcomeSHA256"],
        "packetSha256": _digest_bytes(_compact(input_v2).encode("utf-8")),
        "schemaSha256": _digest_bytes(_compact(schema_v3).encode("utf-8")),
        "instructionsSha256": _digest_bytes(instructions.encode("utf-8")),
        "sourceMapSha256": _digest_bytes(_compact(private_map).encode("utf-8")),
        "readiness": {"ready": request["ready"], "missingReadingItemRefs": request["missingReadingItemRefs"]},
        "modelInvocation": "NOT_RUN",
    }
    _write_compact(destination / "reading-packet.json", input_v2)
    _write_compact(destination / "response-schema.json", schema_v3)
    (destination / "instructions.txt").write_text(instructions, encoding="utf-8")
    _write_compact(destination / "source-map.json", private_map)
    _write_compact(destination / "fidelity.json", fidelity)
    _write_compact(destination / "input-manifest.json", manifest)

