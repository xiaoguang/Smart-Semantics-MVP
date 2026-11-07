"""Private SINGLE_ENTRY response-v4 adapter over the frozen v1/v3 helpers.

This is intentionally a narrow contract exercise.  It neither prepares source
material nor calls a Provider.  The raw response stays authoritative; the
projection below is a deterministic, program-owned index over that response.
"""

from __future__ import annotations

import collections
import copy
import hashlib
import importlib.util
import json
import re
from pathlib import Path
from typing import Any


HERE = Path(__file__).resolve().parent
SOURCE_ROOT = HERE.parents[2]
BASE_ADAPTER = HERE.parent / "adapter.py"
INPUT_VERSION = "ontology-source-first-input-v2"
RESPONSE_VERSION = "ontology-response-v4"
PROJECTION_VERSION = "ontology-response-projection-v1"

ONTOLOGY_CATEGORIES = (
    "identityCandidates",
    "properties",
    "relations",
    "actions",
    "rules",
    "processes",
    "dimensions",
    "measures",
    "metrics",
)
DEFINITION_NAMES = {
    "identityCandidates": "identityCandidate",
    "properties": "property",
    "relations": "relation",
    "actions": "action",
    "rules": "rule",
    "processes": "process",
    "dimensions": "dimension",
    "measures": "measure",
    "metrics": "metric",
}
ROOT_FIELDS = (
    "taskRef",
    "readingItemResults",
    "businessCandidates",
    "ontology",
    "evidenceSelections",
    "facts",
    "conditions",
    "sourceBindings",
    "valueStages",
    "quantityComparisons",
    "valueSummaries",
    "orderingClaims",
    "correspondences",
    "amendments",
    "unknowns",
    "conflicts",
    "scopeAssessment",
)
POLICY_DIGEST = hashlib.sha256(
    b"source-first-response-v4/private-projection-v1/explicit-declarations-only"
).hexdigest()
PAIR_RAW_BINDINGS: dict[str, str] = {}


def _load_base():
    spec = importlib.util.spec_from_file_location("source_first_v3_read_only", BASE_ADAPTER)
    if spec is None or spec.loader is None:
        raise RuntimeError("cannot load frozen v3 adapter")
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    return module


BASE = _load_base()


def _compact(value: Any, *, sort_keys: bool = False) -> str:
    return json.dumps(value, ensure_ascii=False, separators=(",", ":"), sort_keys=sort_keys)


def _pair_binding_key(task_ref: Any, prior_inputs: dict[str, dict], prior_schemas: dict[str, dict]) -> str:
    value = {
        "taskRef": task_ref,
        "priorInputs": prior_inputs,
        "priorSchemas": prior_schemas,
    }
    return hashlib.sha256(_compact(value, sort_keys=True).encode("utf-8")).hexdigest()


def _pair_raw_digest(prior_results: Any) -> str:
    return hashlib.sha256(_compact(prior_results, sort_keys=True).encode("utf-8")).hexdigest()


def _closed(properties: dict[str, dict]) -> dict:
    return {
        "type": "object",
        "additionalProperties": False,
        "properties": properties,
        "required": list(properties),
    }


def _required_object(value: Any, label: str) -> dict:
    if not isinstance(value, dict) or value.get("type") != "object":
        raise ValueError(label + " must be an object schema")
    return value


def _drop_property(value: dict, name: str) -> None:
    properties = value.get("properties")
    required = value.get("required")
    if not isinstance(properties, dict) or not isinstance(required, list) or name not in properties or name not in required:
        raise ValueError("saved Schema lacks expected field " + name)
    del properties[name]
    required.remove(name)


def _typed_ref_schema(task_ref: str, category: str) -> dict:
    return _closed(
        {
            "taskRef": {"type": "string", "const": task_ref},
            "category": {"type": "string", "const": category},
            "localId": {"$ref": "#/$defs/id"},
        }
    )


def _typed_ref_categories_schema(task_ref: str, categories: list[str]) -> dict:
    return _closed(
        {
            "taskRef": {"type": "string", "const": task_ref},
            "category": {"type": "string", "enum": categories},
            "localId": {"$ref": "#/$defs/id"},
        }
    )


def _input_ids(
    packet: dict, *, allowed_task_kinds: tuple[str, ...] = ("SINGLE_ENTRY",)
) -> tuple[str, list[str], list[str], list[str]]:
    if not isinstance(packet, dict) or packet.get("schemaVersion") != INPUT_VERSION:
        raise ValueError("expected immutable " + INPUT_VERSION)
    task = packet.get("task")
    if not isinstance(task, dict) or task.get("taskKind") not in allowed_task_kinds:
        raise ValueError("packet taskKind is not accepted by this response-v4 path")
    task_ref = task.get("taskRef")
    if not isinstance(task_ref, str) or not task_ref:
        raise ValueError("packet taskRef must be nonempty")

    def values(array_name: str, key: str) -> list[str]:
        rows = packet.get(array_name)
        if not isinstance(rows, list) or not rows:
            raise ValueError("packet lacks nonempty " + array_name)
        answer = [row.get(key) if isinstance(row, dict) else None for row in rows]
        if any(not isinstance(value, str) or not value for value in answer) or len(answer) != len(set(answer)):
            raise ValueError("packet has duplicate or missing " + array_name + " " + key)
        return answer

    materials = values("sourceUnits", "materialRef")
    uses = values("uses", "useRef")
    readings = values("readingItems", "readingItemRef")
    body_rows = packet.get("bodies")
    if not isinstance(body_rows, list) or not body_rows:
        raise ValueError("packet lacks nonempty bodies")
    body_ids = [row.get("bodyRef") if isinstance(row, dict) else None for row in body_rows]
    if any(not isinstance(value, str) or not value for value in body_ids) or len(body_ids) != len(set(body_ids)):
        raise ValueError("packet has duplicate or missing bodyRef")
    material_set, use_set, body_set = set(materials), set(uses), set(body_ids)
    required_uses = {
        ref for item in packet["readingItems"]
        for ref in _list(item.get("useRefs"))
    }
    required_materials = {
        row.get("materialRef") for row in packet["uses"]
        if row.get("useRef") in required_uses
    }
    for row in packet["sourceUnits"]:
        optional_missing = (
            isinstance(row, dict)
            and row.get("availability") == "MISSING"
            and row.get("bodyRef") is None
            and row.get("materialRef") not in required_materials
        )
        if not optional_missing and (
            not isinstance(row, dict) or row.get("bodyRef") not in body_set
        ):
            raise ValueError("source unit has no supplied body")
    for row in packet["uses"]:
        if not isinstance(row, dict) or row.get("materialRef") not in material_set:
            raise ValueError("use has no supplied material")
    for row in packet["readingItems"]:
        if not isinstance(row, dict) or row.get("preparationStatus") != "READY":
            raise ValueError("reading item is not READY")
        item_uses = row.get("useRefs")
        if not isinstance(item_uses, list) or any(ref not in use_set for ref in item_uses):
            raise ValueError("reading item has an unknown use")
    return task_ref, materials, uses, readings


def _common_candidate_properties() -> dict[str, dict]:
    return {
        "candidateRef": {"$ref": "#/$defs/id"},
        "observedName": {"type": "string", "minLength": 1},
        "observationRole": {"type": "string", "enum": ["CURRENT", "SOURCE", "OTHER", "UNKNOWN"]},
        "readingItemRefs": {"type": "array", "minItems": 1, "items": {"$ref": "#/$defs/providedReadingItems"}},
        "useRefs": {"$ref": "#/$defs/idList"},
        "typeConditions": {"$ref": "#/$defs/idList"},
        "availableIdentity": {"$ref": "#/$defs/stringList"},
        "behavior": {"$ref": "#/$defs/stringList"},
        "factRefs": {"$ref": "#/$defs/idList"},
        "limitations": {"$ref": "#/$defs/stringList"},
        "decision": {"type": "string"},
        "reason": {"type": "string", "minLength": 1},
        "behaviorDifferences": {"$ref": "#/$defs/stringList"},
        "decisionConditionRefs": {"$ref": "#/$defs/idList"},
        "decisionFactRefs": {"$ref": "#/$defs/idList"},
    }


def _candidate_branch(decision: str, extra: dict[str, dict]) -> dict:
    properties = _common_candidate_properties()
    properties["decision"] = {"type": "string", "const": decision}
    properties.update(extra)
    return _closed(properties)


def _strip_type_assessment_references(value: Any) -> None:
    if isinstance(value, dict):
        value.pop("typeAssessments", None)
        required = value.get("required")
        if isinstance(required, list):
            value["required"] = [item for item in required if item != "typeAssessments"]
        enum = value.get("enum")
        if isinstance(enum, list):
            value["enum"] = [item for item in enum if item != "typeAssessments"]
        for child in value.values():
            _strip_type_assessment_references(child)
    elif isinstance(value, list):
        for child in value:
            _strip_type_assessment_references(child)


PAIR_VALIDATION_FIELDS = (
    "contractComplete",
    "semanticReviewState",
    "layers",
    "limitations",
)
PAIR_MAP_DOMAINS = (
    "materialRefs",
    "useRefs",
    "executionContexts",
    "readingItemRefs",
)
PAIR_CATALOG_ROOT = (
    ("evidenceSelections", "selectionRef"),
    ("facts", "factRef"),
    ("conditions", "localId"),
    ("sourceBindings", "localId"),
    ("valueStages", "localId"),
    ("quantityComparisons", "localId"),
    ("readingItemResults", None),
    ("valueSummaries", "quantityRef"),
    ("orderingClaims", "localId"),
    ("correspondences", "localId"),
    ("unknowns", "localId"),
    ("conflicts", "localId"),
)


def _unique(values: list[str]) -> list[str]:
    return list(dict.fromkeys(value for value in values if isinstance(value, str) and value))


def _pair_validation(value: Any) -> dict:
    if not isinstance(value, dict) or set(value) != set(PAIR_VALIDATION_FIELDS):
        raise ValueError("pair prior validation must be the exact four-field record")
    if value.get("contractComplete") is not True:
        raise ValueError("pair prior validation is not contract-complete")
    if not isinstance(value.get("semanticReviewState"), str) or not value["semanticReviewState"]:
        raise ValueError("pair prior validation has no semantic review state")
    if not isinstance(value.get("layers"), list) or not isinstance(value.get("limitations"), list):
        raise ValueError("pair prior validation has invalid layers or limitations")
    for layer in value["layers"]:
        if not isinstance(layer, dict) or set(layer) != {"layer", "status", "issues"}:
            raise ValueError("pair prior validation layer is not the closed validation shape")
        if not isinstance(layer.get("layer"), str) or not isinstance(layer.get("status"), str) or not isinstance(layer.get("issues"), list):
            raise ValueError("pair prior validation layer fields are invalid")
    return {field: copy.deepcopy(value[field]) for field in PAIR_VALIDATION_FIELDS}


def _complete_v4_prior(result: Any, side: str) -> dict:
    if not isinstance(result, dict):
        raise ValueError(side + " prior is not an object")
    if result.get("schemaVersion") not in (None, RESPONSE_VERSION):
        raise ValueError(side + " prior is not " + RESPONSE_VERSION)
    if set(result) != set(ROOT_FIELDS):
        raise ValueError(side + " prior does not retain the complete response-v4 root")
    if not isinstance(result.get("taskRef"), str) or not result["taskRef"]:
        raise ValueError(side + " prior has no taskRef")
    if not isinstance(result.get("readingItemResults"), dict):
        raise ValueError(side + " prior lacks keyed readingItemResults")
    for category, _key in PAIR_CATALOG_ROOT:
        if category != "readingItemResults" and not isinstance(result.get(category), list):
            raise ValueError(side + " prior lacks complete " + category)
    if not isinstance(result.get("businessCandidates"), list):
        raise ValueError(side + " prior lacks businessCandidates")
    ontology = result.get("ontology")
    if not isinstance(ontology, dict) or set(ontology) != set(ONTOLOGY_CATEGORIES):
        raise ValueError(side + " prior lacks the complete v4 ontology")
    if any(not isinstance(ontology.get(category), list) for category in ONTOLOGY_CATEGORIES):
        raise ValueError(side + " prior ontology categories are incomplete")
    if not isinstance(result.get("scopeAssessment"), dict):
        raise ValueError(side + " prior lacks scopeAssessment")
    return result


def _strict_v4_priors(value: Any) -> dict[str, dict]:
    if not isinstance(value, list) or len(value) != 2:
        raise ValueError("ENTRY_PAIR requires exactly two ordered complete v4 priors")
    normalized: dict[str, dict] = {}
    for expected, row in zip(("left", "right"), value):
        if not isinstance(row, dict) or set(row) != {"side", "response", "validation"}:
            raise ValueError("ordered pair prior has an invalid transport shape")
        if row.get("side") != expected:
            raise ValueError("pair priors must be ordered left then right")
        side = expected.upper()
        _pair_validation(row.get("validation"))
        normalized[side] = _complete_v4_prior(row.get("response"), side)
    if normalized["LEFT"]["taskRef"] == normalized["RIGHT"]["taskRef"]:
        raise ValueError("pair priors must retain distinct task identities")
    return normalized


def _prior_reference_catalog(priors: dict[str, dict]) -> list[dict]:
    """Return only real, model-authored v4 records in stable typed order."""
    rows: list[tuple[str, str, str, str]] = []
    for side in ("LEFT", "RIGHT"):
        response = priors[side]
        task_ref = response["taskRef"]
        for category, key in PAIR_CATALOG_ROOT:
            values = response[category]
            if category == "readingItemResults":
                values = [{"localId": local_id} for local_id in values]
                key = "localId"
            for value in values:
                local_id = value.get(key) if isinstance(value, dict) and key is not None else None
                if not isinstance(local_id, str) or not local_id:
                    raise ValueError(side + " prior " + category + " has no real local identifier")
                rows.append((task_ref, category, local_id, side.lower()))
        for candidate in response["businessCandidates"]:
            candidate_ref = candidate.get("candidateRef") if isinstance(candidate, dict) else None
            if not isinstance(candidate_ref, str) or not candidate_ref:
                raise ValueError(side + " prior business candidate has no candidateRef")
            rows.append((task_ref, "businessCandidates", candidate_ref, side.lower()))
            if candidate.get("decision") == "DEFINE_OBJECT":
                definition = candidate.get("definition")
                local_id = definition.get("localId") if isinstance(definition, dict) else None
                if not isinstance(local_id, str) or not local_id:
                    raise ValueError(side + " prior object definition has no localId")
                rows.append((task_ref, "objectTypes", local_id, side.lower()))
        for category in ONTOLOGY_CATEGORIES:
            for value in response["ontology"][category]:
                local_id = value.get("localId") if isinstance(value, dict) else None
                if not isinstance(local_id, str) or not local_id:
                    raise ValueError(side + " prior " + category + " has no localId")
                rows.append((task_ref, category, local_id, side.lower()))
    rows.sort(key=lambda row: row[:3])
    if len({row[:3] for row in rows}) != len(rows):
        raise ValueError("prior catalog has duplicate task/category/localId records")
    return [
        {"ref": "P" + str(index), "taskRef": task, "category": category, "localId": local_id, "side": side}
        for index, (task, category, local_id, side) in enumerate(rows, start=1)
    ]


def _pair_original_ids(packet: dict, domain: str) -> list[str]:
    if domain == "materialRefs":
        return [row["materialRef"] for row in packet["sourceUnits"]]
    if domain == "useRefs":
        return [row["useRef"] for row in packet["uses"]]
    if domain == "executionContexts":
        return _unique([row["executionContext"] for row in packet["uses"]])
    if domain == "readingItemRefs":
        return [row["readingItemRef"] for row in packet["readingItems"]]
    raise ValueError("unknown pair input-map domain " + domain)


def _pair_input_packet(packet: Any, side: str) -> dict:
    if not isinstance(packet, dict):
        raise ValueError(side + " original packet is not an object")
    _input_ids(packet)
    task = packet["task"]
    if not isinstance(task.get("entryRefs"), list) or not task["entryRefs"]:
        raise ValueError(side + " original packet has no entry refs")
    for name in ("bodies", "sourceUnits", "uses", "readingItems", "contextLinks", "technicalGaps"):
        if not isinstance(packet.get(name), list):
            raise ValueError(side + " original packet has no " + name + " array")
    for domain in PAIR_MAP_DOMAINS:
        values = _pair_original_ids(packet, domain)
        if not values or len(values) != len(set(values)):
            raise ValueError(side + " original packet has duplicate or missing " + domain)
    body_ids = [row.get("bodyRef") for row in packet["bodies"] if isinstance(row, dict)]
    if len(body_ids) != len(packet["bodies"]) or any(not isinstance(value, str) or not value for value in body_ids) or len(body_ids) != len(set(body_ids)):
        raise ValueError(side + " original packet has invalid body refs")
    material_ids = set(_pair_original_ids(packet, "materialRefs"))
    use_ids = set(_pair_original_ids(packet, "useRefs"))
    link_ids = [row.get("linkRef") for row in packet["contextLinks"] if isinstance(row, dict)]
    if len(link_ids) != len(packet["contextLinks"]) or len(link_ids) != len(set(link_ids)):
        raise ValueError(side + " original packet has invalid context-link refs")
    link_set = set(link_ids)
    for unit in packet["sourceUnits"]:
        if not isinstance(unit, dict) or not isinstance(unit.get("entryRef"), str) or "bodyRef" not in unit:
            raise ValueError(side + " original source unit is incomplete")
        if unit.get("bodyRef") is None and unit.get("availability") == "MISSING":
            continue
        if unit.get("bodyRef") not in body_ids:
            raise ValueError(side + " original source unit has no body")
    for use in packet["uses"]:
        if not isinstance(use, dict) or use.get("materialRef") not in material_ids or not isinstance(use.get("entryRef"), str):
            raise ValueError(side + " original use is incomplete")
    reading_ids = set(_pair_original_ids(packet, "readingItemRefs"))
    for item in packet["readingItems"]:
        if not isinstance(item, dict) or item.get("preparationStatus") != "READY" or not isinstance(item.get("entryRef"), str):
            raise ValueError(side + " original reading item is not ready")
        if any(ref not in use_ids for ref in item.get("useRefs", [])):
            raise ValueError(side + " original reading item has an unknown use")
        if any(ref not in link_set for ref in item.get("contextLinkRefs", [])):
            raise ValueError(side + " original reading item has an unknown context link")
        parent = item.get("parentReadingItemRef")
        if parent is not None and parent not in reading_ids:
            raise ValueError(side + " original reading item has an unknown parent")
        for condition in item.get("recordedConditions", []):
            if isinstance(condition, dict) and condition.get("useRef") is not None and condition["useRef"] not in use_ids:
                raise ValueError(side + " original recorded condition has an unknown use")
    for link in packet["contextLinks"]:
        if not isinstance(link, dict):
            raise ValueError(side + " original context link is not an object")
        if any(link.get(field) is not None and link[field] not in use_ids for field in ("fromUseRef", "toUseRef")):
            raise ValueError(side + " original context link has an unknown use")
        if any(ref not in use_ids for ref in link.get("candidateUseRefs", [])):
            raise ValueError(side + " original context link has an unknown candidate use")
        if any(ref not in material_ids for ref in link.get("supportMaterialRefs", [])):
            raise ValueError(side + " original context link has an unknown support material")
    return packet


def _next_pair_ref(prefix: str, counters: dict[str, int]) -> str:
    counters[prefix] = counters.get(prefix, 0) + 1
    return prefix + str(counters[prefix])


def _mapped(mapping: dict[str, str], value: Any, label: str) -> str:
    if not isinstance(value, str) or value not in mapping:
        raise ValueError("pair remap lacks " + label + ": " + repr(value))
    return mapping[value]


def _remap_conditions(rows: Any, use_map: dict[str, str]) -> list:
    if not isinstance(rows, list):
        raise ValueError("recordedConditions must be an array")
    copied = copy.deepcopy(rows)
    for row in copied:
        if isinstance(row, dict) and row.get("useRef") is not None:
            row["useRef"] = _mapped(use_map, row["useRef"], "recorded condition useRef")
    return copied


def _compose_pair_packet(
    task_ref: str, packets: dict[str, dict], priors: dict[str, dict], validations: dict[str, dict]
) -> dict:
    if not isinstance(task_ref, str) or not task_ref:
        raise ValueError("pair taskRef must be nonempty")
    for side in ("LEFT", "RIGHT"):
        _pair_input_packet(packets.get(side), side)
        if packets[side]["task"]["taskRef"] != priors[side]["taskRef"]:
            raise ValueError(side + " original packet/prior task identity differs")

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
        entry_map = {value: _next_pair_ref("E", counters) for value in entry_ids}
        material_map = {row["materialRef"]: _next_pair_ref("M", counters) for row in packet["sourceUnits"]}
        use_map = {row["useRef"]: _next_pair_ref("U", counters) for row in packet["uses"]}
        context_map = {
            value: _next_pair_ref("X", counters)
            for value in _pair_original_ids(packet, "executionContexts")
        }
        reading_map = {
            row["readingItemRef"]: _next_pair_ref("I", counters)
            for row in packet["readingItems"]
        }
        link_map = {row["linkRef"]: _next_pair_ref("K", counters) for row in packet["contextLinks"]}

        body_map: dict[str, str] = {}
        for body in packet["bodies"]:
            if not isinstance(body.get("exactText"), str) or not isinstance(body.get("language"), str):
                raise ValueError(side + " body lacks exact text/language")
            content_key = (body["exactText"], body["language"])
            body_ref = body_by_content.get(content_key)
            if body_ref is None:
                body_ref = _next_pair_ref("B", counters)
                body_by_content[content_key] = body_ref
                bodies.append({"bodyRef": body_ref, "exactText": body["exactText"], "language": body["language"]})
            body_map[body["bodyRef"]] = body_ref

        for original in packet["sourceUnits"]:
            row = copy.deepcopy(original)
            row["materialRef"] = _mapped(material_map, original["materialRef"], "source materialRef")
            row["entryRef"] = _mapped(entry_map, original["entryRef"], "source entryRef")
            row["bodyRef"] = None if original["bodyRef"] is None else _mapped(body_map, original["bodyRef"], "source bodyRef")
            source_units.append(row)
        for original in packet["uses"]:
            row = copy.deepcopy(original)
            row["useRef"] = _mapped(use_map, original["useRef"], "useRef")
            row["entryRef"] = _mapped(entry_map, original["entryRef"], "use entryRef")
            row["materialRef"] = _mapped(material_map, original["materialRef"], "use materialRef")
            row["executionContext"] = _mapped(context_map, original["executionContext"], "executionContext")
            uses.append(row)
        for original in packet["readingItems"]:
            row = copy.deepcopy(original)
            row["readingItemRef"] = _mapped(reading_map, original["readingItemRef"], "readingItemRef")
            row["entryRef"] = _mapped(entry_map, original["entryRef"], "reading entryRef")
            parent = original.get("parentReadingItemRef")
            row["parentReadingItemRef"] = None if parent is None else _mapped(reading_map, parent, "reading parent")
            row["useRefs"] = [_mapped(use_map, value, "reading useRef") for value in original.get("useRefs", [])]
            row["contextLinkRefs"] = [_mapped(link_map, value, "reading contextLinkRef") for value in original.get("contextLinkRefs", [])]
            row["recordedConditions"] = _remap_conditions(original.get("recordedConditions"), use_map)
            reading_items.append(row)
        for original in packet["contextLinks"]:
            row = copy.deepcopy(original)
            row["linkRef"] = _mapped(link_map, original["linkRef"], "context linkRef")
            for field in ("fromUseRef", "toUseRef"):
                if original.get(field) is not None:
                    row[field] = _mapped(use_map, original[field], field)
            row["candidateUseRefs"] = [_mapped(use_map, value, "candidate useRef") for value in original.get("candidateUseRefs", [])]
            row["supportMaterialRefs"] = [_mapped(material_map, value, "support materialRef") for value in original.get("supportMaterialRefs", [])]
            context_links.append(row)
        current_ref_map = {**material_map, **use_map, **context_map, **reading_map, **link_map}
        for original in packet["technicalGaps"]:
            row = copy.deepcopy(original)
            if isinstance(original.get("subjectRefs"), list):
                row["subjectRefs"] = [current_ref_map.get(value, value) for value in original["subjectRefs"]]
            technical_gaps.append(row)

        task_sides[side] = {
            "taskRef": packet["task"]["taskRef"],
            "entryRefs": [_mapped(entry_map, value, "task entryRef") for value in packet["task"]["entryRefs"]],
            "inputRefMap": {
                "materialRefs": [{"from": value, "to": material_map[value]} for value in _pair_original_ids(packet, "materialRefs")],
                "useRefs": [{"from": value, "to": use_map[value]} for value in _pair_original_ids(packet, "useRefs")],
                "executionContexts": [{"from": value, "to": context_map[value]} for value in _pair_original_ids(packet, "executionContexts")],
                "readingItemRefs": [{"from": value, "to": reading_map[value]} for value in _pair_original_ids(packet, "readingItemRefs")],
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
        "priorReferenceCatalog": _prior_reference_catalog(priors),
    }


def _pair_snapshot(snapshot: Any, side: str) -> tuple[dict, dict, dict, dict]:
    if not isinstance(snapshot, dict) or set(snapshot) != {"packet", "schema", "response", "validation"}:
        raise ValueError(side + " snapshot must contain exactly packet/schema/response/validation")
    packet = _pair_input_packet(snapshot["packet"], side)
    schema = snapshot["schema"]
    if not isinstance(schema, dict) or schema.get("$id") != "urn:sourceanalysis:ontology-response-v4":
        raise ValueError(side + " snapshot has no response-v4 Schema")
    response = _complete_v4_prior(snapshot["response"], side)
    if response["taskRef"] != packet["task"]["taskRef"]:
        raise ValueError(side + " snapshot task identities differ")
    validation = _pair_validation(snapshot["validation"])
    verdict = validate_result(packet, response, schema)
    if not verdict.get("valid"):
        raise ValueError(side + " snapshot response fails its actual original input/schema")
    return packet, schema, response, validation


def assemble_pair(task_ref: str, left_snapshot: dict, right_snapshot: dict) -> tuple[dict, dict]:
    """Compose one private ENTRY_PAIR packet from two complete frozen v4 snapshots."""
    left_packet, left_schema, left_response, left_validation = _pair_snapshot(left_snapshot, "LEFT")
    right_packet, right_schema, right_response, right_validation = _pair_snapshot(right_snapshot, "RIGHT")
    if left_packet["task"]["taskRef"] == right_packet["task"]["taskRef"]:
        raise ValueError("pair snapshots must retain distinct source task identities")
    priors = {"LEFT": left_response, "RIGHT": right_response}
    packet = _compose_pair_packet(
        task_ref,
        {"LEFT": left_packet, "RIGHT": right_packet},
        priors,
        {"LEFT": left_validation, "RIGHT": right_validation},
    )
    private_inputs = {"LEFT": copy.deepcopy(left_packet), "RIGHT": copy.deepcopy(right_packet)}
    private_schemas = {"LEFT": copy.deepcopy(left_schema), "RIGHT": copy.deepcopy(right_schema)}
    PAIR_RAW_BINDINGS[_pair_binding_key(task_ref, private_inputs, private_schemas)] = _pair_raw_digest(
        packet["firstRoundResults"]
    )
    return packet, {"priorInputs": private_inputs, "priorSchemas": private_schemas}


def _pair_task_sides(packet: dict, priors: dict[str, dict]) -> dict[str, dict]:
    task = packet.get("task") if isinstance(packet, dict) else None
    sides = task.get("taskSides") if isinstance(task, dict) else None
    if not isinstance(sides, dict) or set(sides) != {"LEFT", "RIGHT"}:
        raise ValueError("ENTRY_PAIR taskSides must contain exactly LEFT and RIGHT")
    for side in ("LEFT", "RIGHT"):
        row = sides[side]
        if not isinstance(row, dict) or set(row) != {"taskRef", "entryRefs", "inputRefMap"}:
            raise ValueError(side + " task-side record has the wrong shape")
        if row.get("taskRef") != priors[side]["taskRef"]:
            raise ValueError(side + " prior task identity differs from taskSides")
        if not isinstance(row.get("entryRefs"), list) or not row["entryRefs"] or not all(isinstance(value, str) and value for value in row["entryRefs"]):
            raise ValueError(side + " task-side entry refs are invalid")
        ref_map = row.get("inputRefMap")
        if not isinstance(ref_map, dict) or set(ref_map) != set(PAIR_MAP_DOMAINS):
            raise ValueError(side + " task-side inputRefMap has the wrong groups")
        for domain in PAIR_MAP_DOMAINS:
            mappings = ref_map[domain]
            if not isinstance(mappings, list) or not mappings:
                raise ValueError(side + " task-side map is empty: " + domain)
            if any(not isinstance(mapping, dict) or set(mapping) != {"from", "to"} for mapping in mappings):
                raise ValueError(side + " task-side map has an invalid row: " + domain)
            source_ids = [mapping["from"] for mapping in mappings]
            target_ids = [mapping["to"] for mapping in mappings]
            if any(not isinstance(value, str) or not value for value in source_ids + target_ids) or len(source_ids) != len(set(source_ids)) or len(target_ids) != len(set(target_ids)):
                raise ValueError(side + " task-side map has duplicate or missing refs: " + domain)
    if sides["LEFT"]["taskRef"] == sides["RIGHT"]["taskRef"]:
        raise ValueError("ENTRY_PAIR task sides must retain distinct source tasks")
    return sides


def make_schema(saved_v1_schema: dict, packet_v2: dict, prior_results: Any = None) -> dict:
    """Create the actual, closed response-v4 Schema for a frozen v4 task."""
    task = packet_v2.get("task") if isinstance(packet_v2, dict) else None
    task_kind = task.get("taskKind") if isinstance(task, dict) else None
    pair_priors: dict[str, dict] | None = None
    schema_packet = copy.deepcopy(packet_v2)
    if task_kind == "ENTRY_PAIR":
        pair_priors = _strict_v4_priors(
            packet_v2.get("firstRoundResults") if prior_results is None else prior_results
        )
        _pair_task_sides(packet_v2, pair_priors)
        # The frozen v3 transformer is a single-entry shape transformer only.
        # It receives the exact paired material/IDs, but never the pair wire or
        # a synthetic v3 prior, and v4 installs the genuine pair references below.
        schema_packet["task"] = copy.deepcopy(schema_packet["task"])
        schema_packet["task"]["taskKind"] = "SINGLE_ENTRY"
        schema_packet["task"].pop("taskSides", None)
        task_ref, _materials, _uses, reading_refs = _input_ids(
            packet_v2, allowed_task_kinds=("ENTRY_PAIR",)
        )
    elif task_kind == "SINGLE_ENTRY":
        if prior_results is not None:
            raise ValueError("SINGLE_ENTRY has no v4 prior-result path")
        task_ref, _materials, _uses, reading_refs = _input_ids(packet_v2)
    else:
        raise ValueError("response-v4 supports only SINGLE_ENTRY or complete ENTRY_PAIR")

    # The established single-entry transform retains every unaffected v1/v3
    # expression, condition, quantity, stage and ordering constraint.
    schema = BASE.make_schema(copy.deepcopy(saved_v1_schema), schema_packet)
    root = _required_object(schema, "root")
    defs = schema.get("$defs")
    if not isinstance(defs, dict):
        raise ValueError("saved Schema has no $defs")

    schema["$id"] = "urn:sourceanalysis:ontology-response-v4"
    schema["title"] = "Ontology response v4 (private source-first adapter)"
    _drop_property(root, "typeAssessments")

    ontology = _required_object(root["properties"].get("ontology"), "ontology")
    _drop_property(ontology, "objectTypes")

    defs["providedReadingItems"] = {"type": "string", "enum": list(reading_refs)}
    defs["readingItemResult"] = _closed(
        {
            "disposition": {
                "type": "string",
                "enum": ["MODELED_SPECIFIC", "GENERIC_SUPPORTED", "UNRESOLVED", "EXCLUDED"],
            },
            "factRefs": {"$ref": "#/$defs/idList"},
            "reason": {"type": "string", "minLength": 1},
            "gaps": {"$ref": "#/$defs/stringList"},
        }
    )
    root["properties"]["readingItemResults"] = _closed(
        {reading_ref: {"$ref": "#/$defs/readingItemResult"} for reading_ref in reading_refs}
    )

    object_definition = copy.deepcopy(_required_object(defs.get("objectType"), "objectType"))
    for field in ("candidateRefs", "typeDiscriminators"):
        _drop_property(object_definition, field)
    object_definition["properties"]["typeDiscriminatorConditionRefs"] = {"$ref": "#/$defs/idList"}
    object_definition["required"].append("typeDiscriminatorConditionRefs")
    defs["objectType"] = object_definition
    current_object_ref = _typed_ref_schema(task_ref, "objectTypes")
    current_property_ref = _typed_ref_schema(task_ref, "properties")
    defs["objectDefinitionRef"] = current_object_ref
    defs["propertyDefinitionRef"] = current_property_ref

    defs["businessCandidate"] = {
        "anyOf": [
            _candidate_branch(
                "DEFINE_OBJECT",
                {
                    "observationStatus": {"type": "string", "enum": ["RETAINED", "CORRECTED"]},
                    "definition": {"$ref": "#/$defs/objectType"},
                },
            ),
            _candidate_branch(
                "REFERENCE_OBJECT",
                {
                    "observationStatus": {"type": "string", "enum": ["RETAINED", "CORRECTED"]},
                    "definitionRef": {"$ref": "#/$defs/objectDefinitionRef"},
                },
            ),
            _candidate_branch(
                "AS_ATTRIBUTE",
                {
                    "observationStatus": {"type": "string", "enum": ["RETAINED", "CORRECTED"]},
                    "definitionRef": {"$ref": "#/$defs/propertyDefinitionRef"},
                },
            ),
            _candidate_branch("MERGE_CANDIDATE", {"mergeIntoCandidateRef": {"$ref": "#/$defs/id"}}),
            _candidate_branch("EXCLUDE", {}),
            _candidate_branch("UNRESOLVED", {}),
        ]
    }
    root["properties"]["businessCandidates"] = {
        "type": "array",
        "items": {"$ref": "#/$defs/businessCandidate"},
    }

    for category, definition_name in DEFINITION_NAMES.items():
        definition = _required_object(defs.get(definition_name), definition_name)
        if category == "relations":
            for field in ("sourceObjectRef", "targetObjectRef"):
                _drop_property(definition, field)
        definition["properties"]["readingItemRefs"] = {
            "type": "array",
            "minItems": 1,
            "items": {"$ref": "#/$defs/providedReadingItems"},
        }
        if "readingItemRefs" not in definition["required"]:
            definition["required"].append("readingItemRefs")
        ontology["properties"][category] = {
            "type": "array",
            "items": {"$ref": "#/$defs/" + definition_name},
        }

    # A current typed reference may still name virtual objectTypes: those are
    # the real nested definitions, never a second model-authored array.
    current_categories = [
        "objectTypes",
        *ONTOLOGY_CATEGORIES,
        "evidenceSelections",
        "facts",
        "conditions",
        "sourceBindings",
        "valueStages",
        "businessCandidates",
        "quantityComparisons",
        "readingItemResults",
        "valueSummaries",
        "correspondences",
        "unknowns",
        "conflicts",
        "orderingClaims",
    ]
    defs["currentTaskScopedRef"] = _typed_ref_categories_schema(task_ref, current_categories)
    defs["taskScopedRef"] = {"$ref": "#/$defs/currentTaskScopedRef"}
    defs["priorTaskScopedRef"] = {"type": "null"}
    defs["orderingSubjectRef"] = _typed_ref_categories_schema(task_ref, ["measures", "rules"])
    if pair_priors is not None:
        catalog = _prior_reference_catalog(pair_priors)
        categories_by_task: dict[str, set[str]] = collections.defaultdict(set)
        for row in catalog:
            categories_by_task[row["taskRef"]].add(row["category"])
        prior_task_refs = [
            _typed_ref_categories_schema(prior_task, sorted(categories))
            for prior_task, categories in sorted(categories_by_task.items())
        ]
        prior_object_refs = [
            _typed_ref_schema(prior_task, "objectTypes")
            for prior_task in sorted(categories_by_task)
            if "objectTypes" in categories_by_task[prior_task]
        ]
        prior_property_refs = [
            _typed_ref_schema(prior_task, "properties")
            for prior_task in sorted(categories_by_task)
            if "properties" in categories_by_task[prior_task]
        ]
        defs["objectDefinitionRef"] = {"anyOf": [current_object_ref, *prior_object_refs]}
        defs["propertyDefinitionRef"] = {"anyOf": [current_property_ref, *prior_property_refs]}
        defs["priorTaskScopedRef"] = {"anyOf": prior_task_refs} if prior_task_refs else {"type": "null"}
        defs["taskScopedRef"] = {
            "anyOf": [
                {"$ref": "#/$defs/currentTaskScopedRef"},
                {"$ref": "#/$defs/priorTaskScopedRef"},
            ]
        }
        prior_subject_refs = []
        for prior_task, categories in sorted(categories_by_task.items()):
            subjects = sorted(set(categories) & {"measures", "rules"})
            if subjects:
                prior_subject_refs.append(_typed_ref_categories_schema(prior_task, subjects))
        defs["orderingSubjectRef"] = {
            "anyOf": [_typed_ref_categories_schema(task_ref, ["measures", "rules"]), *prior_subject_refs]
        }
        root["properties"]["amendments"].pop("maxItems", None)
        correspondences = root["properties"]["correspondences"]
        correspondences.pop("maxItems", None)
        correspondence_item = _required_object(correspondences.get("items"), "correspondence")
        correspondence_item["properties"]["leftTaskRef"] = {"type": "string", "const": pair_priors["LEFT"]["taskRef"]}
        correspondence_item["properties"]["rightTaskRef"] = {"type": "string", "const": pair_priors["RIGHT"]["taskRef"]}
    defs.pop("typeAssessment", None)
    _strip_type_assessment_references(schema)

    # The root's field order is intentionally not semantic, but its shape is.
    root["properties"] = {field: root["properties"][field] for field in ROOT_FIELDS}
    root["required"] = list(ROOT_FIELDS)
    root["additionalProperties"] = False
    ontology["properties"] = {field: ontology["properties"][field] for field in ONTOLOGY_CATEGORIES}
    ontology["required"] = list(ONTOLOGY_CATEGORIES)
    ontology["additionalProperties"] = False

    if "typeAssessments" in _compact(schema):
        raise AssertionError("retired typeAssessments remain in response-v4 Schema")
    enum_count = [0]
    def count_enums(node: dict) -> None:
        if isinstance(node.get("enum"), list):
            enum_count[0] += len(node["enum"])
    BASE._walk(schema, count_enums)
    if enum_count[0] > 1000:
        # Keys still exactly enumerate all frozen readings. Only repeated
        # membership slots fall back to the program-owned allowed set.
        defs["providedReadingItems"] = {"$ref": "#/$defs/id"}
    return schema


def parse_response(raw_text: str) -> dict:
    """Strictly parse a single finite JSON object without key overwrites."""
    if not isinstance(raw_text, str):
        raise ValueError("response text must be a string")

    def pairs(rows: list[tuple[str, Any]]) -> dict:
        answer: dict[str, Any] = {}
        for key, value in rows:
            if key in answer:
                raise ValueError("duplicate JSON object key: " + key)
            answer[key] = value
        return answer

    def reject_nonfinite(value: str) -> Any:
        raise ValueError("non-finite JSON number: " + value)

    try:
        value = json.loads(raw_text, object_pairs_hook=pairs, parse_constant=reject_nonfinite)
    except (json.JSONDecodeError, TypeError, ValueError) as exc:
        raise ValueError("invalid strict JSON response: " + str(exc)) from exc
    if not isinstance(value, dict):
        raise ValueError("response JSON must be an object")
    return value


def _provider_schema_errors(schema: dict) -> list[str]:
    """Use the existing finite Structured-Outputs compatibility gate."""
    errors = list(BASE._provider_schema_errors(schema))
    encoded = _compact(schema)
    if len(encoded) > 120_000:
        errors.append("Schema name/enum/constant character budget exceeds 120000")
    return errors


def _error(errors: list[dict], code: str, detail: Any, ref: str | None = None) -> None:
    row: dict[str, Any] = {"code": code, "detail": detail}
    if ref is not None:
        row["ref"] = ref
    errors.append(row)


def _index(rows: Any, key: str, category: str, errors: list[dict]) -> dict[str, dict]:
    if not isinstance(rows, list):
        _error(errors, "SHAPE", category + " must be an array")
        return {}
    result: dict[str, dict] = {}
    for row in rows:
        value = row.get(key) if isinstance(row, dict) else None
        if not isinstance(value, str) or not value:
            _error(errors, "MISSING_ID", value, category)
        elif value in result:
            _error(errors, "DUPLICATE_ID", value, category)
        elif not isinstance(row, dict):
            _error(errors, "SHAPE", category + " row must be object")
        else:
            result[value] = row
    return result


def _typed(task_ref: str, category: str, local_id: str) -> dict:
    return {"taskRef": task_ref, "category": category, "localId": local_id}


def _typed_key(value: Any) -> tuple[str, str, str] | None:
    if not isinstance(value, dict) or set(value) != {"taskRef", "category", "localId"}:
        return None
    task, category, local_id = value.get("taskRef"), value.get("category"), value.get("localId")
    if not all(isinstance(item, str) and item for item in (task, category, local_id)):
        return None
    return task, category, local_id


def _json_pointer(part: str) -> str:
    return part.replace("~", "~0").replace("/", "~1")


def _sorted_refs(values: set[tuple[str, str, str]]) -> list[dict]:
    return [_typed(task, category, local_id) for task, category, local_id in sorted(values)]


def _list(value: Any) -> list:
    return value if isinstance(value, list) else []


def _check_refs(
    values: Any, domain: dict[str, dict], errors: list[dict], code: str, owner: str
) -> None:
    if not isinstance(values, list):
        _error(errors, code, "not an array", owner)
        return
    for value in values:
        if value not in domain:
            _error(errors, code, value, owner)


def _expression(
    value: Any, domains: dict[str, dict], errors: list[dict], owner: str, depth: int = 0
) -> None:
    if not isinstance(value, dict) or depth > 40:
        _error(errors, "EXPRESSION_ARITY", "bounded expression object", owner)
        return
    operands = _list(value.get("operands"))
    size = len(operands)
    allowed = {
        "ADD": size >= 2, "MULTIPLY": size >= 2, "AND": size >= 2, "OR": size >= 2,
        "SUBTRACT": size == 2, "DIVIDE": size == 2, "EQ": size == 2, "NE": size == 2,
        "GT": size == 2, "GTE": size == 2, "LT": size == 2, "LTE": size == 2,
        "ABS": size == 1, "NEGATE": size == 1, "NOT": size == 1, "SUM": size == 1,
        "ROUND": 1 <= size <= 2, "CONVERT": 1 <= size <= 2, "COALESCE": size >= 1,
        "MIN": size >= 1, "MAX": size >= 1, "REJECT": size <= 1, "THROW": size <= 1,
        "UNKNOWN_OPERATOR": isinstance(value.get("gap"), str) and bool(value.get("gap")),
    }
    if not allowed.get(value.get("operator"), False):
        _error(errors, "EXPRESSION_ARITY", {"operator": value.get("operator"), "operandCount": size}, owner)
    _check_refs(value.get("conditionRefs"), domains["conditions"], errors, "CONDITION_REFERENCE", owner)
    binding = value.get("resultBindingRef")
    if binding is not None and binding not in domains["sourceBindings"]:
        _error(errors, "EXPRESSION_BINDING", binding, owner)
    for operand in operands:
        if not isinstance(operand, dict):
            _error(errors, "EXPRESSION_OPERAND", operand, owner)
        elif operand.get("kind") == "BINDING" and operand.get("bindingRef") not in domains["sourceBindings"]:
            _error(errors, "EXPRESSION_BINDING", operand.get("bindingRef"), owner)
        elif operand.get("kind") == "MEASURE" and operand.get("measureRef") not in domains["measures"]:
            _error(errors, "EXPRESSION_MEASURE", operand.get("measureRef"), owner)
        elif operand.get("kind") == "EXPRESSION":
            _expression(operand.get("expression"), domains, errors, owner, depth + 1)


def _projection(
    packet: dict,
    result: dict,
    task_ref: str,
    reading_refs: list[str],
    candidates: dict[str, dict],
    candidate_targets: dict[str, dict],
    domains: dict[str, dict],
) -> dict:
    reading_index: dict[str, dict] = {}
    for reading_ref in sorted(reading_refs):
        reading_index[reading_ref] = {
            "currentCandidateRefs": [],
            "sourceCandidateRefs": [],
            "otherCandidateRefs": [],
            "unknownCandidateRefs": [],
            "definitionRefs": [],
            "relationRefs": [],
        }
    object_candidates: dict[tuple[str, str, str], set[str]] = collections.defaultdict(set)
    definition_refs: dict[str, set[tuple[str, str, str]]] = collections.defaultdict(set)

    for candidate_ref, candidate in candidates.items():
        target = candidate_targets[candidate_ref]
        for reading_ref in candidate.get("readingItemRefs", []):
            index = reading_index[reading_ref]
            role = candidate.get("observationRole")
            role_key = {
                "CURRENT": "currentCandidateRefs",
                "SOURCE": "sourceCandidateRefs",
                "OTHER": "otherCandidateRefs",
                "UNKNOWN": "unknownCandidateRefs",
            }[role]
            index[role_key].append(candidate_ref)
            target_ref = target["targetRef"]
            if target_ref is not None:
                typed_key = _typed_key(target_ref)
                if typed_key is not None:
                    definition_refs[reading_ref].add(typed_key)
                    if typed_key[1] == "objectTypes":
                        object_candidates[typed_key].add(candidate_ref)

    origins: list[dict] = []
    for candidate_ref, candidate in candidates.items():
        if candidate.get("decision") != "DEFINE_OBJECT":
            continue
        local_id = candidate["definition"]["localId"]
        definition_ref = _typed(task_ref, "objectTypes", local_id)
        origins.append(
            {
                "definitionRef": definition_ref,
                "recordRef": _typed(task_ref, "businessCandidates", candidate_ref),
                "jsonPointer": "/businessCandidates/" + str(
                    next(index for index, row in enumerate(result["businessCandidates"]) if row is candidate)
                ) + "/definition",
            }
        )
    for category in ONTOLOGY_CATEGORIES:
        for index, row in enumerate(result["ontology"][category]):
            local_id = row["localId"]
            reference = _typed(task_ref, category, local_id)
            origins.append(
                {"definitionRef": reference, "recordRef": reference, "jsonPointer": "/ontology/" + _json_pointer(category) + "/" + str(index)}
            )
            for reading_ref in row["readingItemRefs"]:
                if category == "relations":
                    continue
                definition_refs[reading_ref].add((task_ref, category, local_id))

    endpoints: list[dict] = []
    for relation_id, relation in domains["relations"].items():
        source = candidate_targets[relation["sourceCandidateRef"]]["targetRef"]
        target = candidate_targets[relation["targetCandidateRef"]]["targetRef"]
        endpoints.append(
            {
                "relationRef": _typed(task_ref, "relations", relation_id),
                "sourceObjectRef": copy.deepcopy(source),
                "targetObjectRef": copy.deepcopy(target),
            }
        )
        for reading_ref in relation["readingItemRefs"]:
            reading_index[reading_ref]["relationRefs"].append(_typed(task_ref, "relations", relation_id))

    for reading_ref, row in reading_index.items():
        for key in ("currentCandidateRefs", "sourceCandidateRefs", "otherCandidateRefs", "unknownCandidateRefs"):
            row[key] = sorted(set(row[key]))
        row["definitionRefs"] = _sorted_refs(definition_refs[reading_ref])
        row["relationRefs"] = [
            _typed(task, category, local_id)
            for task, category, local_id in sorted({tuple(ref.values()) for ref in row["relationRefs"]})
        ]

    target_rows = [candidate_targets[key] for key in sorted(candidate_targets)]
    object_rows = [
        {"objectRef": _typed(task, category, local_id), "candidateRefs": sorted(candidate_refs)}
        for (task, category, local_id), candidate_refs in sorted(object_candidates.items())
    ]
    endpoints.sort(key=lambda row: (row["relationRef"]["taskRef"], row["relationRef"]["category"], row["relationRef"]["localId"]))
    origins.sort(key=lambda row: tuple(row["definitionRef"][key] for key in ("taskRef", "category", "localId")))
    response_fingerprint = hashlib.sha256(_compact(result, sort_keys=True).encode("utf-8")).hexdigest()
    return {
        "formatVersion": PROJECTION_VERSION,
        "responseFingerprint": response_fingerprint,
        "projectionPolicyDigest": POLICY_DIGEST,
        "candidateTargets": target_rows,
        "readingItemIndex": reading_index,
        "objectCandidateIndex": object_rows,
        "resolvedRelationEndpoints": endpoints,
        "definitionOrigins": origins,
    }


def _validate(packet: dict, result: Any, schema: Any, prior_results: Any) -> dict:
    errors: list[dict] = []
    task = packet.get("task") if isinstance(packet, dict) else None
    task_kind = task.get("taskKind") if isinstance(task, dict) else None
    pair_priors: dict[str, dict] | None = None
    prior_catalog: set[tuple[str, str, str]] = set()
    if task_kind == "ENTRY_PAIR":
        try:
            pair_priors = _strict_v4_priors(
                packet.get("firstRoundResults") if prior_results is None else prior_results
            )
            _pair_task_sides(packet, pair_priors)
            expected_catalog = _prior_reference_catalog(pair_priors)
            if packet.get("priorReferenceCatalog") != expected_catalog:
                _error(errors, "PAIR_CATALOG", "priorReferenceCatalog is not the exact actual-prior directory")
            prior_catalog = {
                (row["taskRef"], row["category"], row["localId"])
                for row in expected_catalog
            }
        except (AttributeError, TypeError, ValueError) as exc:
            _error(errors, "PAIR_PRIOR", str(exc))
    elif prior_results is not None:
        _error(errors, "UNSUPPORTED_PRIOR", "SINGLE_ENTRY v4 core has no pair/prior route")
    if not isinstance(schema, dict) or schema.get("$id") != "urn:sourceanalysis:ontology-response-v4":
        _error(errors, "SCHEMA", "validate_result requires the actual response-v4 Schema")
    elif isinstance(result, dict):
        errors.extend(BASE._ajv_validate(schema, result))
    else:
        _error(errors, "SCHEMA", "response must be a JSON object")
    if not isinstance(result, dict):
        return {"valid": False, "errors": errors, "projection": None}

    try:
        allowed = ("ENTRY_PAIR",) if task_kind == "ENTRY_PAIR" else ("SINGLE_ENTRY",)
        task_ref, _materials, _use_refs, reading_refs = _input_ids(packet, allowed_task_kinds=allowed)
    except (TypeError, ValueError) as exc:
        _error(errors, "INPUT", str(exc))
        return {"valid": False, "errors": errors, "projection": None}
    if result.get("taskRef") != task_ref:
        _error(errors, "TASK_REF", {"expected": task_ref, "actual": result.get("taskRef")})

    actual_results = result.get("readingItemResults")
    expected_set = set(reading_refs)
    if not isinstance(actual_results, dict):
        _error(errors, "READING_ITEM_RESULTS", "must be keyed object")
        actual_results = {}
    if set(actual_results) != expected_set:
        _error(errors, "READING_ITEM_KEY_SCOPE", {"expected": sorted(expected_set), "actual": sorted(actual_results)})

    units = _index(packet.get("sourceUnits"), "materialRef", "sourceUnits", errors)
    uses = _index(packet.get("uses"), "useRef", "uses", errors)
    bodies = _index(packet.get("bodies"), "bodyRef", "bodies", errors)
    candidates = _index(result.get("businessCandidates"), "candidateRef", "businessCandidates", errors)
    ontology = result.get("ontology") if isinstance(result.get("ontology"), dict) else {}
    if not isinstance(result.get("ontology"), dict):
        _error(errors, "ONTOLOGY", "must be object")
    domains: dict[str, dict] = {
        "evidenceSelections": _index(result.get("evidenceSelections"), "selectionRef", "evidenceSelections", errors),
        "facts": _index(result.get("facts"), "factRef", "facts", errors),
        "conditions": _index(result.get("conditions"), "localId", "conditions", errors),
        "sourceBindings": _index(result.get("sourceBindings"), "localId", "sourceBindings", errors),
        "valueStages": _index(result.get("valueStages"), "localId", "valueStages", errors),
        "businessCandidates": candidates,
        "quantityComparisons": _index(result.get("quantityComparisons"), "localId", "quantityComparisons", errors),
        "readingItemResults": actual_results,
        "valueSummaries": _index(result.get("valueSummaries"), "quantityRef", "valueSummaries", errors),
        "orderingClaims": _index(result.get("orderingClaims"), "localId", "orderingClaims", errors),
        "correspondences": _index(result.get("correspondences"), "localId", "correspondences", errors),
        "unknowns": _index(result.get("unknowns"), "localId", "unknowns", errors),
        "conflicts": _index(result.get("conflicts"), "localId", "conflicts", errors),
    }
    for category in ONTOLOGY_CATEGORIES:
        domains[category] = _index(ontology.get(category), "localId", category, errors)

    objects: dict[str, dict] = {}
    object_owner: dict[str, str] = {}
    for candidate_ref, candidate in candidates.items():
        if candidate.get("decision") == "DEFINE_OBJECT" and isinstance(candidate.get("definition"), dict):
            local_id = candidate["definition"].get("localId")
            if not isinstance(local_id, str) or not local_id:
                _error(errors, "DEFINITION_ID", local_id, candidate_ref)
            elif local_id in objects:
                _error(errors, "DUPLICATE_DEFINITION", local_id, candidate_ref)
            else:
                objects[local_id] = candidate["definition"]
                object_owner[local_id] = candidate_ref
    domains["objectTypes"] = objects

    prior_records: dict[tuple[str, str, str], dict] = {}
    prior_objects: dict[tuple[str, str, str], dict] = {}
    if pair_priors is not None:
        for side in ("LEFT", "RIGHT"):
            response = pair_priors[side]
            prior_task = response["taskRef"]
            for category, key in PAIR_CATALOG_ROOT:
                values = response[category]
                if category == "readingItemResults":
                    values = [{"localId": local_id, "value": value} for local_id, value in values.items()]
                    key = "localId"
                for row in values:
                    local_id = row.get(key) if isinstance(row, dict) and key is not None else None
                    if isinstance(local_id, str) and local_id:
                        prior_records[(prior_task, category, local_id)] = row
            for row in response["businessCandidates"]:
                if not isinstance(row, dict) or not isinstance(row.get("candidateRef"), str):
                    continue
                prior_records[(prior_task, "businessCandidates", row["candidateRef"])] = row
                definition = row.get("definition") if row.get("decision") == "DEFINE_OBJECT" else None
                local_id = definition.get("localId") if isinstance(definition, dict) else None
                if isinstance(local_id, str) and local_id:
                    prior_records[(prior_task, "objectTypes", local_id)] = definition
                    prior_objects[(prior_task, "objectTypes", local_id)] = definition
            for category in ONTOLOGY_CATEGORIES:
                for row in response["ontology"][category]:
                    local_id = row.get("localId") if isinstance(row, dict) else None
                    if isinstance(local_id, str) and local_id:
                        prior_records[(prior_task, category, local_id)] = row

    def current_typed_exists(value: Any) -> bool:
        key = _typed_key(value)
        return key is not None and key[0] == task_ref and key[2] in domains.get(key[1], {})

    def known_typed_exists(value: Any) -> bool:
        key = _typed_key(value)
        return current_typed_exists(value) or (key is not None and key in prior_catalog)

    def object_definition_for(value: Any) -> dict | None:
        key = _typed_key(value)
        if key is None or key[1] != "objectTypes":
            return None
        if key[0] == task_ref:
            return objects.get(key[2])
        return prior_objects.get(key)

    def property_definition_for(value: Any) -> dict | None:
        key = _typed_key(value)
        if key is None or key[1] != "properties":
            return None
        if key[0] == task_ref:
            return domains["properties"].get(key[2])
        return prior_records.get(key)

    def common(row: dict, owner: str) -> None:
        _check_refs(row.get("useRefs"), uses, errors, "USE_REFERENCE", owner)
        _check_refs(row.get("conditionRefs"), domains["conditions"], errors, "CONDITION_REFERENCE", owner)
        _check_refs(row.get("factRefs"), domains["facts"], errors, "FACT_REFERENCE", owner)

    # Selections and facts retain actual source/material/use/continuity checks.
    for selection_id, selection in domains["evidenceSelections"].items():
        unit = units.get(selection.get("materialRef"))
        use = uses.get(selection.get("useRef"))
        if unit is None:
            _error(errors, "SELECTION_MATERIAL", selection.get("materialRef"), selection_id)
            continue
        if use is None or use.get("materialRef") != selection.get("materialRef"):
            _error(errors, "SELECTION_MATERIAL_USE", {"material": selection.get("materialRef"), "use": selection.get("useRef")}, selection_id)
            continue
        body = bodies.get(unit.get("bodyRef"))
        source, quote, context = body.get("exactText") if body else None, selection.get("quote"), selection.get("context")
        if not isinstance(source, str) or not isinstance(quote, str) or not quote or quote not in source:
            _error(errors, "QUOTE_NOT_CONTINUOUS", quote, selection_id)
            continue
        locations = [index for index in range(len(source)) if source.startswith(quote, index)]
        if len(locations) != 1:
            if not isinstance(context, str) or context.count(quote) != 1 or context not in source:
                _error(errors, "QUOTE_NOT_UNIQUELY_LOCATED", quote, selection_id)
            elif sum(1 for index in range(len(source)) if source.startswith(context, index)) != 1:
                _error(errors, "QUOTE_CONTEXT_NOT_UNIQUE", context, selection_id)
    for fact_id, fact in domains["facts"].items():
        if fact.get("evidenceSelectionRef") not in domains["evidenceSelections"]:
            _error(errors, "FACT_EVIDENCE", fact.get("evidenceSelectionRef"), fact_id)

    for binding_id, binding in domains["sourceBindings"].items():
        use = uses.get(binding.get("useRef"))
        if use is None or use.get("materialRef") != binding.get("materialRef"):
            _error(errors, "BINDING_MATERIAL_USE", binding.get("useRef"), binding_id)
        _check_refs(binding.get("factRefs"), domains["facts"], errors, "BINDING_FACT", binding_id)
    for stage_id, stage in domains["valueStages"].items():
        use = uses.get(stage.get("useRef"))
        if use is None or use.get("executionContext") != stage.get("executionContext"):
            _error(errors, "STAGE_EXECUTION_CONTEXT", stage.get("executionContext"), stage_id)
        if stage.get("bindingRef") not in domains["sourceBindings"]:
            _error(errors, "STAGE_BINDING", stage.get("bindingRef"), stage_id)
        _check_refs(stage.get("applicableConditionRefs"), domains["conditions"], errors, "STAGE_CONDITION", stage_id)
        for fact_ref in _list(stage.get("factRefs")):
            fact = domains["facts"].get(fact_ref)
            selection = domains["evidenceSelections"].get(fact.get("evidenceSelectionRef")) if fact else None
            if selection is None or selection.get("useRef") != stage.get("useRef"):
                _error(errors, "STAGE_FACT_USE", fact_ref, stage_id)

    for condition_id, condition in domains["conditions"].items():
        _check_refs(condition.get("useRefs"), uses, errors, "CONDITION_USE", condition_id)
        _check_refs(condition.get("factRefs"), domains["facts"], errors, "CONDITION_FACT", condition_id)
        _check_refs(condition.get("childConditionRefs"), domains["conditions"], errors, "CONDITION_CHILD", condition_id)
        _expression(condition.get("expression"), domains, errors, "conditions." + condition_id)

    candidate_targets: dict[str, dict] = {}
    merge_edges: dict[str, str] = {}
    for candidate_ref, candidate in candidates.items():
        _check_refs(candidate.get("useRefs"), uses, errors, "CANDIDATE_USE_REFERENCE", candidate_ref)
        _check_refs(candidate.get("typeConditions"), domains["conditions"], errors, "CANDIDATE_CONDITION_REFERENCE", candidate_ref)
        _check_refs(candidate.get("factRefs"), domains["facts"], errors, "CANDIDATE_FACT_REFERENCE", candidate_ref)
        _check_refs(candidate.get("decisionConditionRefs"), domains["conditions"], errors, "CANDIDATE_DECISION_CONDITION_REFERENCE", candidate_ref)
        _check_refs(candidate.get("decisionFactRefs"), domains["facts"], errors, "CANDIDATE_DECISION_FACT", candidate_ref)
        item_refs = candidate.get("readingItemRefs")
        if not isinstance(item_refs, list) or not item_refs or any(ref not in expected_set for ref in item_refs):
            _error(errors, "CANDIDATE_READING_ITEM_SCOPE", item_refs, candidate_ref)
        decision = candidate.get("decision")
        if decision == "DEFINE_OBJECT":
            definition = candidate.get("definition")
            if not isinstance(definition, dict):
                _error(errors, "CANDIDATE_DEFINITION", definition, candidate_ref)
            else:
                common(definition, "objectTypes." + candidate_ref)
                _check_refs(definition.get("typeDiscriminatorConditionRefs"), domains["conditions"], errors, "TYPE_DISCRIMINATOR_CONDITION", candidate_ref)
                base = definition.get("baseObjectRef")
                if base not in (None, "") and base not in objects:
                    _error(errors, "OBJECT_BASE_REFERENCE", base, candidate_ref)
        elif decision == "REFERENCE_OBJECT":
            ref = candidate.get("definitionRef")
            key = _typed_key(ref)
            if key is None or key[1] != "objectTypes":
                _error(errors, "CANDIDATE_REFERENCE_DEFINITION", ref, candidate_ref)
            elif object_definition_for(ref) is None:
                _error(errors, "CANDIDATE_REFERENCE_DEFINITION", ref, candidate_ref)
        elif decision == "AS_ATTRIBUTE":
            ref = candidate.get("definitionRef")
            key = _typed_key(ref)
            if key is None or key[1] != "properties":
                _error(errors, "CANDIDATE_ATTRIBUTE_DEFINITION", ref, candidate_ref)
            elif property_definition_for(ref) is None:
                _error(errors, "CANDIDATE_ATTRIBUTE_DEFINITION", ref, candidate_ref)
        elif decision == "MERGE_CANDIDATE":
            target = candidate.get("mergeIntoCandidateRef")
            if not isinstance(target, str) or not target or target == candidate_ref:
                _error(errors, "MERGE_CANDIDATE_PATH", target, candidate_ref)
            else:
                merge_edges[candidate_ref] = target
        elif decision not in {"EXCLUDE", "UNRESOLVED"}:
            _error(errors, "CANDIDATE_DECISION", decision, candidate_ref)

    def resolve_candidate(candidate_ref: str, seen: set[str] | None = None) -> tuple[str, str | None, dict | None]:
        seen = set() if seen is None else seen
        if candidate_ref in seen:
            _error(errors, "MERGE_CANDIDATE_CYCLE", candidate_ref, candidate_ref)
            return "UNRESOLVED", None, None
        seen.add(candidate_ref)
        candidate = candidates.get(candidate_ref)
        if candidate is None:
            _error(errors, "MERGE_CANDIDATE_PATH", candidate_ref)
            return "UNRESOLVED", None, None
        decision = candidate.get("decision")
        if decision == "DEFINE_OBJECT":
            local_id = candidate.get("definition", {}).get("localId")
            return "OBJECT", candidate_ref, _typed(task_ref, "objectTypes", local_id) if local_id in objects else None
        if decision == "REFERENCE_OBJECT":
            return "OBJECT", candidate_ref, copy.deepcopy(candidate.get("definitionRef"))
        if decision == "AS_ATTRIBUTE":
            return "ATTRIBUTE", candidate_ref, copy.deepcopy(candidate.get("definitionRef"))
        if decision == "MERGE_CANDIDATE":
            target = candidate.get("mergeIntoCandidateRef")
            if target not in candidates:
                _error(errors, "MERGE_CANDIDATE_PATH", target, candidate_ref)
                return "UNRESOLVED", None, None
            if candidate.get("observationRole") != candidates[target].get("observationRole"):
                _error(errors, "MERGE_CANDIDATE_ROLE", target, candidate_ref)
                return "UNRESOLVED", None, None
            return resolve_candidate(target, seen)
        return ("EXCLUDED" if decision == "EXCLUDE" else "UNRESOLVED"), candidate_ref, None

    for candidate_ref in candidates:
        resolution, terminal, target = resolve_candidate(candidate_ref)
        candidate_targets[candidate_ref] = {
            "candidateRef": candidate_ref,
            "terminalCandidateRef": terminal or candidate_ref,
            "resolution": resolution,
            "targetRef": target,
        }

    amended_prior_subjects: set[tuple[str, str, str]] = set()
    if pair_priors is not None:
        task_sides = _pair_task_sides(packet, pair_priors)

        def prior_side_for_task(prior_task_ref: str) -> str | None:
            return next(
                (side for side in ("LEFT", "RIGHT") if pair_priors[side]["taskRef"] == prior_task_ref),
                None,
            )

        def mapped_current_reading_item(side: str, original_ref: str) -> str | None:
            rows = task_sides[side]["inputRefMap"]["readingItemRefs"]
            targets = [row["to"] for row in rows if row["from"] == original_ref]
            return targets[0] if len(targets) == 1 else None

        amended_targets: set[tuple[str, str, str]] = set()
        amendment_rows = result.get("amendments")
        if not isinstance(amendment_rows, list):
            _error(errors, "SHAPE", "amendments must be an array")
            amendment_rows = []
        for amendment_index, amendment in enumerate(amendment_rows):
            amendment_id = "/amendments/" + str(amendment_index)
            if not isinstance(amendment, dict):
                _error(errors, "SHAPE", "amendment must be an object", amendment_id)
                continue
            target = amendment.get("targetTaskScopedRef")
            target_key = _typed_key(target)
            if target_key is None or target_key not in prior_catalog:
                _error(errors, "AMENDMENT_PRIOR_TARGET", target, amendment_id)
                continue
            if target_key in amended_targets:
                _error(errors, "AMENDMENT_DUPLICATE_OWNER", target, amendment_id)
            amended_targets.add(target_key)
            category = target_key[1]
            operation = amendment.get("operation")
            replacement = amendment.get("replacementRecordRef")
            replacement_key = _typed_key(replacement) if replacement is not None else None
            if category == "objectTypes":
                _error(errors, "AMENDMENT_OBJECT_OWNER", target, amendment_id)
            if category == "businessCandidates":
                if operation not in {"REPLACE", "RETRACT"}:
                    _error(errors, "AMENDMENT_CANDIDATE_OPERATION", operation, amendment_id)
            elif operation not in {"ADD_EVIDENCE", "REPLACE", "RETRACT", "RESTRICT_SCOPE"}:
                _error(errors, "AMENDMENT_OPERATION", operation, amendment_id)
            if operation == "REPLACE":
                if replacement_key is None or not current_typed_exists(replacement):
                    _error(errors, "AMENDMENT_REPLACEMENT", replacement, amendment_id)
                elif replacement_key[1] != category:
                    _error(errors, "AMENDMENT_REPLACEMENT_CATEGORY", replacement, amendment_id)
                elif category == "readingItemResults":
                    side = prior_side_for_task(target_key[0])
                    expected = mapped_current_reading_item(side, target_key[2]) if side else None
                    if replacement_key[2] != expected:
                        _error(errors, "AMENDMENT_READING_ITEM_SIDE", replacement, amendment_id)
                elif category == "businessCandidates":
                    replacement_candidate = candidates.get(replacement_key[2])
                    prior_candidate = prior_records.get(target_key)
                    old_definition = (
                        prior_candidate.get("definition")
                        if isinstance(prior_candidate, dict) and prior_candidate.get("decision") == "DEFINE_OBJECT"
                        else None
                    )
                    old_object_id = old_definition.get("localId") if isinstance(old_definition, dict) else None
                    replacement_target = candidate_targets.get(replacement_key[2], {}).get("targetRef")
                    if replacement_candidate is None:
                        _error(errors, "AMENDMENT_CANDIDATE_REPLACEMENT", replacement, amendment_id)
                    elif isinstance(old_object_id, str) and _typed_key(replacement_target) == (
                        target_key[0], "objectTypes", old_object_id
                    ):
                        _error(errors, "AMENDMENT_SELF_PRESERVES_WITHDRAWN_OBJECT", replacement, amendment_id)
            elif replacement is not None:
                _error(errors, "AMENDMENT_UNEXPECTED_REPLACEMENT", replacement, amendment_id)
            for fact_ref in _list(amendment.get("factRefs")):
                if fact_ref not in domains["facts"]:
                    _error(errors, "AMENDMENT_FACT", fact_ref, amendment_id)
            for action in _list(amendment.get("dependentRefActions")):
                dependent = action.get("dependentRef") if isinstance(action, dict) else None
                if not known_typed_exists(dependent):
                    _error(errors, "AMENDMENT_DEPENDENT", dependent, amendment_id)
            if category in {"measures", "rules"}:
                amended_prior_subjects.add(target_key)

        for correspondence_id, correspondence in domains["correspondences"].items():
            for label in ("left", "right"):
                side = label.upper()
                prior_task = pair_priors[side]["taskRef"]
                if correspondence.get(label + "TaskRef") != prior_task:
                    _error(errors, "CORRESPONDENCE_TASK_SIDE", {"side": label, "taskRef": correspondence.get(label + "TaskRef")}, correspondence_id)
                    continue
                object_ref = correspondence.get(label + "ObjectRef")
                if object_ref is not None and (prior_task, "objectTypes", object_ref) not in prior_catalog:
                    _error(errors, "CORRESPONDENCE_OBJECT_SIDE", {"side": label, "objectRef": object_ref}, correspondence_id)
                entities = correspondence.get("priorEntityRefs", {}).get(label) if isinstance(correspondence.get("priorEntityRefs"), dict) else None
                if not isinstance(entities, list):
                    _error(errors, "CORRESPONDENCE_ENTITY_SHAPE", label, correspondence_id)
                else:
                    for object_ref in entities:
                        if (prior_task, "objectTypes", object_ref) not in prior_catalog:
                            _error(errors, "CORRESPONDENCE_ENTITY_SIDE", {"side": label, "objectRef": object_ref}, correspondence_id)

    for category in ONTOLOGY_CATEGORIES:
        for local_id, row in domains[category].items():
            common(row, category + "." + local_id)
            item_refs = row.get("readingItemRefs")
            if not isinstance(item_refs, list) or not item_refs or any(ref not in expected_set for ref in item_refs):
                _error(errors, "READING_ITEM_SCOPE", item_refs, category + "." + local_id)
    for local_id, row in domains["identityCandidates"].items():
        if row.get("objectRef") not in objects:
            _error(errors, "IDENTITY_OBJECT_REFERENCE", row.get("objectRef"), local_id)
    for local_id, row in domains["properties"].items():
        if row.get("ownerObjectRef") not in objects:
            _error(errors, "PROPERTY_OWNER_REFERENCE", row.get("ownerObjectRef"), local_id)
        _check_refs(row.get("readConditionRefs"), domains["conditions"], errors, "PROPERTY_READ_CONDITION", local_id)
        _check_refs(row.get("writeConditionRefs"), domains["conditions"], errors, "PROPERTY_WRITE_CONDITION", local_id)
    for local_id, relation in domains["relations"].items():
        for side in ("sourceCandidateRef", "targetCandidateRef"):
            candidate_ref = relation.get(side)
            target = candidate_targets.get(candidate_ref, {})
            if target.get("resolution") != "OBJECT" or _typed_key(target.get("targetRef")) is None:
                _error(errors, "RELATION_ENDPOINT", {"side": side, "candidate": candidate_ref}, local_id)
        cardinality = relation.get("cardinality")
        if isinstance(cardinality, dict):
            _check_refs(cardinality.get("basisRefs"), domains["facts"], errors, "RELATION_CARDINALITY_FACT", local_id)
    for local_id, row in domains["actions"].items():
        _check_refs(row.get("participantObjectRefs"), objects, errors, "ACTION_OBJECT_REFERENCE", local_id)
        _check_refs(row.get("inputRefs"), domains["sourceBindings"], errors, "ACTION_INPUT_REFERENCE", local_id)
        _check_refs(row.get("outputRefs"), domains["sourceBindings"], errors, "ACTION_OUTPUT_REFERENCE", local_id)
        _check_refs(row.get("preconditionRefs"), domains["conditions"], errors, "ACTION_PRECONDITION", local_id)
        _check_refs(row.get("ruleRefs"), domains["rules"], errors, "ACTION_RULE_REFERENCE", local_id)
    for local_id, row in domains["rules"].items():
        _check_refs(row.get("actionRefs"), domains["actions"], errors, "RULE_ACTION_REFERENCE", local_id)
        _check_refs(row.get("objectRefs"), objects, errors, "RULE_OBJECT_REFERENCE", local_id)
        _check_refs(row.get("configurationRefs"), domains["sourceBindings"], errors, "RULE_BINDING_REFERENCE", local_id)
        _check_refs(row.get("loopConditionRefs"), domains["conditions"], errors, "RULE_CONDITION_REFERENCE", local_id)
        _expression(row.get("predicate"), domains, errors, "rules." + local_id)
    for local_id, row in domains["processes"].items():
        _check_refs(row.get("entryConditionRefs"), domains["conditions"], errors, "PROCESS_CONDITION_REFERENCE", local_id)
        _check_refs(row.get("exitConditionRefs"), domains["conditions"], errors, "PROCESS_CONDITION_REFERENCE", local_id)
        _check_refs(row.get("actionRefs"), domains["actions"], errors, "PROCESS_ACTION_REFERENCE", local_id)
        stage_ids: set[str] = set()
        for stage in _list(row.get("stages")):
            if not isinstance(stage, dict) or not isinstance(stage.get("localId"), str) or not stage["localId"]:
                _error(errors, "PROCESS_STAGE", stage, local_id)
                continue
            if stage["localId"] in stage_ids:
                _error(errors, "PROCESS_STAGE_DUPLICATE", stage["localId"], local_id)
            stage_ids.add(stage["localId"])
            _check_refs(stage.get("useRefs"), uses, errors, "PROCESS_STAGE_USE", local_id)
            _check_refs(stage.get("actionRefs"), domains["actions"], errors, "PROCESS_STAGE_ACTION", local_id)
            _check_refs(stage.get("conditionRefs"), domains["conditions"], errors, "PROCESS_STAGE_CONDITION", local_id)
            _check_refs(stage.get("factRefs"), domains["facts"], errors, "PROCESS_STAGE_FACT", local_id)
        for transition in _list(row.get("transitions")):
            if not isinstance(transition, dict):
                _error(errors, "PROCESS_TRANSITION", transition, local_id)
                continue
            for endpoint in (transition.get("fromStageRef"), transition.get("toStageRef")):
                if endpoint is not None and endpoint not in stage_ids:
                    _error(errors, "PROCESS_STAGE_REFERENCE", endpoint, local_id)
            _check_refs(transition.get("conditionRefs"), domains["conditions"], errors, "PROCESS_TRANSITION_CONDITION", local_id)
    for local_id, row in domains["dimensions"].items():
        if row.get("observedObjectRef") not in objects:
            _error(errors, "DIMENSION_OBJECT_REFERENCE", row.get("observedObjectRef"), local_id)
        _check_refs(row.get("propertyRefs"), domains["properties"], errors, "DIMENSION_PROPERTY_REFERENCE", local_id)
        _check_refs(row.get("relationRefs"), domains["relations"], errors, "DIMENSION_RELATION_REFERENCE", local_id)
    summaries: dict[str, list[dict]] = collections.defaultdict(list)
    for quantity_ref, summary in domains["valueSummaries"].items():
        summaries[quantity_ref].append(summary)
    for local_id, row in domains["measures"].items():
        _expression(row.get("expression"), domains, errors, "measures." + local_id)
        for field, domain_name in (
            ("objectRefs", "objectTypes"), ("sourceBindingRefs", "sourceBindings"),
            ("selfBindingRefs", "sourceBindings"), ("directInputBindings", "sourceBindings"),
            ("stageRefs", "valueStages"), ("filterConditionRefs", "conditions"),
            ("joinRelationRefs", "relations"), ("observationExitFactRefs", "facts"),
        ):
            _check_refs(row.get(field), domains[domain_name], errors, "MEASURE_REFERENCE", local_id)
        summary = summaries.get(local_id, [])
        if len(summary) != 1:
            _error(errors, "MEASURE_SUMMARY_COUNT", len(summary), local_id)
        elif summary[0].get("staticStatus") == "COMPLETE_WITHIN_PROVIDED_SCOPE" and not row.get("observationExitFactRefs"):
            _error(errors, "COMPLETE_MEASURE_WITHOUT_EXIT", local_id, local_id)
    for quantity_ref, summary in domains["valueSummaries"].items():
        if quantity_ref not in domains["measures"]:
            _error(errors, "VALUE_SUMMARY_MEASURE", quantity_ref)
        _check_refs(summary.get("sourceFactRefs"), domains["facts"], errors, "SUMMARY_FACT_REFERENCE", quantity_ref)
        _check_refs(summary.get("stageRefs"), domains["valueStages"], errors, "SUMMARY_STAGE_REFERENCE", quantity_ref)
        if summary.get("staticStatus") == "PARTIAL" and not _list(summary.get("staticGaps")):
            _error(errors, "PARTIAL_MEASURE_WITHOUT_STATIC_GAP", quantity_ref, quantity_ref)
    for local_id, row in domains["metrics"].items():
        _expression(row.get("expression"), domains, errors, "metrics." + local_id)
        _check_refs(row.get("operandRefs"), domains["measures"], errors, "METRIC_OPERAND_REFERENCE", local_id)
        _check_refs(row.get("measureRefs"), domains["measures"], errors, "METRIC_MEASURE_REFERENCE", local_id)
        _check_refs(row.get("dimensionRefs"), domains["dimensions"], errors, "METRIC_DIMENSION_REFERENCE", local_id)
        _check_refs(row.get("filterConditionRefs"), domains["conditions"], errors, "METRIC_CONDITION_REFERENCE", local_id)
        _check_refs(row.get("comparisonRefs"), domains["quantityComparisons"], errors, "METRIC_COMPARISON_REFERENCE", local_id)
    for local_id, row in domains["quantityComparisons"].items():
        if row.get("leftQuantityRef") not in domains["measures"] or row.get("rightQuantityRef") not in domains["measures"]:
            _error(errors, "COMPARISON_MEASURE_REFERENCE", local_id)
        _check_refs(row.get("conditionRefs"), domains["conditions"], errors, "COMPARISON_CONDITION_REFERENCE", local_id)
        _check_refs(row.get("factRefs"), domains["facts"], errors, "COMPARISON_FACT_REFERENCE", local_id)
        for decision in (row.get("difference"), row.get("ratio")):
            if isinstance(decision, dict) and decision.get("metricRef") is not None and decision["metricRef"] not in domains["metrics"]:
                _error(errors, "COMPARISON_METRIC_REFERENCE", decision["metricRef"], local_id)
    for local_id, row in domains["unknowns"].items():
        subject = row.get("subjectRef")
        if subject is not None and not known_typed_exists(subject):
            _error(errors, "UNKNOWN_SUBJECT_REFERENCE", subject, local_id)
        _check_refs(row.get("factRefs"), domains["facts"], errors, "UNKNOWN_FACT_REFERENCE", local_id)
    for local_id, row in domains["conflicts"].items():
        for subject in _list(row.get("subjectRefs")):
            if not known_typed_exists(subject):
                _error(errors, "CONFLICT_SUBJECT_REFERENCE", subject, local_id)
        _check_refs(row.get("factRefs"), domains["facts"], errors, "CONFLICT_FACT_REFERENCE", local_id)
    for local_id, row in domains["orderingClaims"].items():
        subject = _typed_key(row.get("subjectRef"))
        current_subject = (
            subject is not None
            and subject[0] == task_ref
            and subject[1] in {"measures", "rules"}
            and subject[2] in domains[subject[1]]
        )
        if not current_subject and subject not in amended_prior_subjects:
            _error(errors, "ORDERING_SUBJECT", row.get("subjectRef"), local_id)
        for fact_key in ("fromFactRef", "toFactRef"):
            if row.get(fact_key) not in domains["facts"]:
                _error(errors, "ORDERING_FACT", row.get(fact_key), local_id)
        _check_refs(row.get("basisFactRefs"), domains["facts"], errors, "ORDERING_BASIS", local_id)
        if not _list(row.get("basisFactRefs")):
            _error(errors, "ORDERING_BASIS", "empty", local_id)
        guard = row.get("guardConditionRef")
        if guard is not None and guard not in domains["conditions"]:
            _error(errors, "ORDERING_GUARD", guard, local_id)
        if row.get("fromFactRef") == row.get("toFactRef"):
            _error(errors, "ORDERING_SELF_CYCLE", row.get("fromFactRef"), local_id)
        if row.get("relation") == "LOOP_CARRIED" and row.get("iterationBoundary") is None:
            _error(errors, "ORDERING_LOOP_BOUNDARY", local_id, local_id)

    def fact_context(fact_ref: str) -> str | None:
        fact = domains["facts"].get(fact_ref)
        selection = domains["evidenceSelections"].get(fact.get("evidenceSelectionRef")) if fact else None
        use = uses.get(selection.get("useRef")) if selection else None
        return use.get("executionContext") if use else None
    ordering_edges: dict[str, set[str]] = collections.defaultdict(set)
    ordering_kinds: dict[tuple[str, str], set[str]] = collections.defaultdict(set)
    for local_id, row in domains["orderingClaims"].items():
        first, second = row.get("fromFactRef"), row.get("toFactRef")
        first_context, second_context = fact_context(first), fact_context(second)
        if first_context and second_context and first_context != second_context:
            _error(errors, "ORDERING_CONTEXT", {"from": first_context, "to": second_context}, local_id)
        if isinstance(first, str) and isinstance(second, str):
            ordering_kinds[(first, second)].add(row.get("relation"))
            if row.get("relation") == "SEQUENCE":
                ordering_edges[first].add(second)
    for pair, relations in ordering_kinds.items():
        if "SEQUENCE" in relations and "BRANCH_ALTERNATIVE" in relations:
            _error(errors, "ORDERING_FALSE_CYCLE", pair, "ordering")
    marks: dict[str, int] = {}
    def visit(node: str) -> None:
        if marks.get(node) == 1:
            _error(errors, "ORDERING_CYCLE", node, "ordering")
            return
        if marks.get(node) == 2:
            return
        marks[node] = 1
        for successor in ordering_edges.get(node, set()):
            visit(successor)
        marks[node] = 2
    for node in ordering_edges:
        visit(node)

    # The response declares category membership once.  Derived maps must not
    # let excluded readings or generic definitions pretend to be active.
    for reading_ref in reading_refs:
        row = actual_results.get(reading_ref, {})
        _check_refs(row.get("factRefs"), domains["facts"], errors, "READING_ITEM_FACT", reading_ref)
        if row.get("disposition") in {"MODELED_SPECIFIC", "GENERIC_SUPPORTED"} and not _list(row.get("factRefs")):
            _error(errors, "SUPPORTED_READING_ITEM_WITHOUT_FACT", reading_ref, reading_ref)
        attached = [candidate_targets[ref] for ref, candidate in candidates.items() if reading_ref in _list(candidate.get("readingItemRefs"))]
        if row.get("disposition") == "EXCLUDED":
            if any(target["resolution"] in {"OBJECT", "ATTRIBUTE"} for target in attached) or any(
                reading_ref in _list(definition.get("readingItemRefs"))
                for category in ONTOLOGY_CATEGORIES for definition in domains[category].values()
            ):
                _error(errors, "EXCLUDED_ACTIVE_DEFINITION", reading_ref, reading_ref)
        if row.get("disposition") == "MODELED_SPECIFIC":
            specific = any(
                reading_ref in _list(definition.get("readingItemRefs"))
                for category in ONTOLOGY_CATEGORIES
                for definition in domains[category].values()
            )
            for candidate_ref, candidate in candidates.items():
                if reading_ref not in _list(candidate.get("readingItemRefs")):
                    continue
                target = candidate_targets[candidate_ref]
                target_ref = _typed_key(target.get("targetRef"))
                target_definition = object_definition_for(target.get("targetRef"))
                general = (
                    target["resolution"] == "OBJECT" and target_ref is not None
                    and target_definition is not None
                    and target_definition.get("modelingKind") == "GENERAL"
                )
                if target["resolution"] == "OBJECT" and target_ref and not general:
                    specific = True
                if candidate.get("observationRole") in {"CURRENT", "SOURCE"} and (
                    general or target["resolution"] == "UNRESOLVED"
                ):
                    _error(errors, "MODELED_SPECIFIC_ROLE_GAP", candidate_ref, reading_ref)
            if not specific:
                _error(errors, "MODELED_SPECIFIC_GENERAL_OR_MISSING", reading_ref, reading_ref)

    if errors:
        return {"valid": False, "errors": errors, "projection": None}
    try:
        projection = _projection(packet, result, task_ref, reading_refs, candidates, candidate_targets, domains)
    except (KeyError, TypeError, ValueError, StopIteration) as exc:
        return {"valid": False, "errors": [{"code": "PROJECTION", "detail": str(exc)}], "projection": None}
    return {"valid": True, "errors": [], "projection": projection}


def validate_result(packet_v2: dict, result: Any, schema: dict | None = None, prior_results: Any = None) -> dict:
    """Validate one v4 response; malformed input is always a closed failure."""
    try:
        return _validate(packet_v2, result, schema, prior_results)
    except (AttributeError, KeyError, TypeError, ValueError) as exc:
        return {"valid": False, "errors": [{"code": "VALIDATOR_EXCEPTION", "detail": str(exc)}], "projection": None}


def _pair_dispatch_ready(packet: dict, schema: dict, prior_inputs: Any, prior_schemas: Any) -> bool:
    """Fail closed unless private originals deterministically recompose this pair."""
    try:
        if not isinstance(prior_inputs, dict) or set(prior_inputs) != {"LEFT", "RIGHT"}:
            return False
        if not isinstance(prior_schemas, dict) or set(prior_schemas) != {"LEFT", "RIGHT"}:
            return False
        priors = _strict_v4_priors(packet.get("firstRoundResults"))
        validations = {
            "LEFT": _pair_validation(packet["firstRoundResults"][0]["validation"]),
            "RIGHT": _pair_validation(packet["firstRoundResults"][1]["validation"]),
        }
        originals = {
            "LEFT": _pair_input_packet(prior_inputs["LEFT"], "LEFT"),
            "RIGHT": _pair_input_packet(prior_inputs["RIGHT"], "RIGHT"),
        }
        task_ref = packet.get("task", {}).get("taskRef")
        binding = PAIR_RAW_BINDINGS.get(_pair_binding_key(task_ref, prior_inputs, prior_schemas))
        if binding is None or binding != _pair_raw_digest(packet.get("firstRoundResults")):
            return False
        expected = _compose_pair_packet(task_ref, originals, priors, validations)
        if packet != expected:
            return False
        _pair_task_sides(packet, priors)
        if not isinstance(schema, dict) or schema.get("$id") != "urn:sourceanalysis:ontology-response-v4":
            return False
        root = schema.get("$defs", {}).get("root", schema)
        if not isinstance(root, dict) or root.get("properties", {}).get("taskRef", {}).get("const") != task_ref:
            return False
        for side in ("LEFT", "RIGHT"):
            original_schema = prior_schemas[side]
            if not isinstance(original_schema, dict) or original_schema.get("$id") != "urn:sourceanalysis:ontology-response-v4":
                return False
            verdict = validate_result(originals[side], priors[side], original_schema)
            if not verdict.get("valid"):
                return False
        return True
    except (AttributeError, KeyError, TypeError, ValueError):
        return False


def build_request(
    packet: dict,
    schema: dict,
    instructions: str,
    prior_inputs: dict[str, dict] | None = None,
    prior_schemas: dict[str, dict] | None = None,
) -> dict:
    """Return the private request framing and readiness metrics without dispatching."""
    if not isinstance(instructions, str) or not instructions:
        raise ValueError("instructions must be nonempty exact prompt text")
    missing = [
        item.get("readingItemRef")
        for item in packet.get("readingItems", [])
        if not isinstance(item, dict) or item.get("preparationStatus") != "READY"
    ]
    request_text = instructions + "\n\n" + _compact(packet)
    request_bytes = len(request_text.encode("utf-8"))
    schema_bytes = len(_compact(schema).encode("utf-8"))
    total_input_bytes = request_bytes + schema_bytes
    pair_ready = True
    if isinstance(packet.get("task"), dict) and packet["task"].get("taskKind") == "ENTRY_PAIR":
        pair_ready = _pair_dispatch_ready(packet, schema, prior_inputs, prior_schemas)
    ready = (
        not missing
        and pair_ready
        and not _provider_schema_errors(schema)
        and len(request_text) <= BASE.KNOWN_STDIN_CHARACTER_LIMIT
        and total_input_bytes <= BASE.DEFAULT_VISIBLE_INPUT_BYTE_LIMIT
    )
    return {
        "requestText": request_text,
        "requestBytes": request_bytes,
        "requestCharacters": len(request_text),
        "schemaCompactBytes": schema_bytes,
        "totalInputBytes": total_input_bytes,
        "ready": ready,
        "missingReadingItemRefs": missing,
    }


def _prompt_blocks() -> dict[str, str]:
    design = SOURCE_ROOT / "docs/modules/evidence-ontology/source-first-response-v4-design.md"
    text = design.read_text(encoding="utf-8")
    blocks: dict[str, str] = {}
    for name in ("common.zh.txt", "single-entry.zh.txt", "entry-pair.zh.txt", "output-contract.zh.txt"):
        match = re.search(r"### " + re.escape(name) + r"\n\n```text\n(.*?)\n```", text, re.S)
        if match is None:
            raise ValueError("v4 design is missing prompt block " + name)
        blocks[name] = match.group(1)
    return blocks


def _instructions_for(kind: str) -> str:
    blocks = _prompt_blocks()
    if kind == "SINGLE_ENTRY":
        task_block = "single-entry.zh.txt"
    elif kind == "ENTRY_PAIR":
        task_block = "entry-pair.zh.txt"
    else:
        raise ValueError("unknown response-v4 task kind " + repr(kind))
    return "\n\n".join((blocks["common.zh.txt"], blocks[task_block], blocks["output-contract.zh.txt"]))
