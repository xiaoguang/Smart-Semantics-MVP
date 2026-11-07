"""Private response-v5 thin adapter.

The model wire remains the v5 response.  This module only derives addresses,
catalogues and a projection from that response; it does not prepare material,
call a provider, or turn the derived view into a saved model response.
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
V4_PATH = HERE.parent / "response-v4" / "adapter_v4.py"
INPUT_VERSION = "ontology-source-first-input-v2"
RESPONSE_VERSION = "ontology-response-v5"
SCHEMA_ID = "urn:sourceanalysis:ontology-response-v5"
PROJECTION_VERSION = "ontology-response-projection-v2"
POLICY_DIGEST = hashlib.sha256(
    b"source-first-response-v5/private-projection-v2/owned-observations-retained-v4-validation-r4"
).hexdigest()

ROOT_FIELDS = (
    "taskRef", "readingItemResults", "ontology", "facts", "conditions",
    "sourceBindings", "valueStages", "quantityComparisons", "valueSummaries",
    "orderingClaims", "correspondences", "amendments", "unknowns", "conflicts",
    "scopeAssessment",
)
ONTOLOGY_CATEGORIES = (
    "identityCandidates", "properties", "relations", "actions", "rules",
    "processes", "dimensions", "measures", "metrics",
)
ROLES = ("CURRENT", "SOURCE", "OTHER", "UNKNOWN")
DECISIONS = (
    "DEFINE_OBJECT", "REFERENCE_OBJECT", "AS_ATTRIBUTE", "MERGE_CANDIDATE",
    "EXCLUDE", "UNRESOLVED",
)
OBSERVATION_FIELDS = (
    "observedName", "useRefs", "typeConditions", "availableIdentity", "behavior",
    "factIndices", "limitations", "decision", "reason", "behaviorDifferences",
    "decisionConditionRefs", "decisionFactIndices",
)
DEFINITION_FIELDS = (
    "name", "meaning", "nature", "limitations", "conditionRefs", "modelingKind",
    "baseObjectRef", "typeDiscriminatorConditionRefs", "businessThing",
    "instanceHandling", "responsibility",
)
FACT_FIELDS = ("useRef", "quote", "context", "observation", "limitations")
PAIR_VALIDATION_FIELDS = (
    "contractComplete", "semanticReviewState", "layers", "limitations",
)
PAIR_MAP_DOMAINS = ("materialRefs", "useRefs", "executionContexts", "readingItemRefs")
ROOT_CATALOG_CATEGORIES = (
    "facts", "conditions", "sourceBindings", "valueStages", "quantityComparisons",
    "valueSummaries", "orderingClaims", "correspondences", "unknowns", "conflicts",
)
RETIRED_FACT_FIELDS = {
    "factRef", "factRefs", "decisionFactRefs", "sourceFactRefs", "basisFactRefs",
    "observationExitFactRefs", "fromFactRef", "toFactRef", "basisRefs",
    "evidenceSelectionRef",
}
FACT_FIELD_RENAMES = {
    "factRefs": "factIndices",
    "decisionFactRefs": "decisionFactIndices",
    "sourceFactRefs": "sourceFactIndices",
    "basisFactRefs": "basisFactIndices",
    "observationExitFactRefs": "observationExitFactIndices",
    "fromFactRef": "fromFactIndex",
    "toFactRef": "toFactIndex",
    "basisRefs": "basisFactIndices",
}
PAIR_RAW_BINDINGS: dict[str, str] = {}


def _load_v4():
    spec = importlib.util.spec_from_file_location("source_first_response_v5_v4", V4_PATH)
    if spec is None or spec.loader is None:
        raise RuntimeError("frozen response-v4 adapter is unavailable")
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    return module


V4 = _load_v4()


def _compact(value: Any, *, sort_keys: bool = False) -> str:
    return json.dumps(value, ensure_ascii=False, separators=(",", ":"), sort_keys=sort_keys)


def _closed(properties: dict[str, dict]) -> dict:
    return {
        "type": "object", "additionalProperties": False,
        "properties": properties, "required": list(properties),
    }


def _id() -> dict:
    return {"type": "string", "minLength": 1}


def _strings() -> dict:
    return {"type": "array", "items": _id()}


def _indices() -> dict:
    return {"type": "array", "items": {"type": "integer", "minimum": 0}}


def _pointer_part(value: Any) -> str:
    return str(value).replace("~", "~0").replace("/", "~1")


def _pointer(*parts: Any) -> str:
    return "/" + "/".join(_pointer_part(part) for part in parts)


def _typed(task_ref: str, category: str, local_id: str) -> dict:
    return {"taskRef": task_ref, "category": category, "localId": local_id}


def _typed_key(value: Any) -> tuple[str, str, str] | None:
    if not isinstance(value, dict) or set(value) != {"taskRef", "category", "localId"}:
        return None
    values = (value.get("taskRef"), value.get("category"), value.get("localId"))
    return values if all(isinstance(item, str) and item for item in values) else None


def _strict_int(value: Any) -> bool:
    return isinstance(value, int) and not isinstance(value, bool)


def _list(value: Any) -> list:
    return value if isinstance(value, list) else []


def _input_state(packet: Any, *, allow_pair: bool = True) -> dict[str, Any]:
    if not isinstance(packet, dict) or packet.get("schemaVersion") != INPUT_VERSION:
        raise ValueError("expected immutable " + INPUT_VERSION)
    task = packet.get("task")
    kinds = {"SINGLE_ENTRY", "ENTRY_PAIR"} if allow_pair else {"SINGLE_ENTRY"}
    if not isinstance(task, dict) or task.get("taskKind") not in kinds:
        raise ValueError("packet taskKind is not accepted")
    task_ref = task.get("taskRef")
    if not isinstance(task_ref, str) or not task_ref:
        raise ValueError("packet taskRef must be nonempty")

    def indexed(name: str, key: str, *, nonempty: bool = True) -> dict[str, dict]:
        rows = packet.get(name)
        if not isinstance(rows, list) or (nonempty and not rows):
            raise ValueError("packet lacks nonempty " + name)
        answer: dict[str, dict] = {}
        for row in rows:
            value = row.get(key) if isinstance(row, dict) else None
            if not isinstance(value, str) or not value or value in answer:
                raise ValueError("packet has duplicate or missing " + name + " " + key)
            answer[value] = row
        return answer

    units = indexed("sourceUnits", "materialRef")
    uses = indexed("uses", "useRef")
    bodies = indexed("bodies", "bodyRef")
    readings = indexed("readingItems", "readingItemRef")
    required_uses = {
        use for item in readings.values() for use in _list(item.get("useRefs"))
    }
    required_materials = {
        row.get("materialRef") for ref, row in uses.items() if ref in required_uses
    }
    for material, unit in units.items():
        optional_missing = (
            unit.get("availability") == "MISSING" and unit.get("bodyRef") is None
            and material not in required_materials
        )
        if not optional_missing and unit.get("bodyRef") not in bodies:
            raise ValueError("source unit has no supplied body")
    for use, row in uses.items():
        if row.get("materialRef") not in units:
            raise ValueError("use has no supplied material: " + use)
    for ref, row in readings.items():
        if row.get("preparationStatus") != "READY":
            raise ValueError("reading item is not READY: " + ref)
        if not isinstance(row.get("useRefs"), list) or any(use not in uses for use in row["useRefs"]):
            raise ValueError("reading item has an unknown use: " + ref)
    return {
        "task": task, "taskRef": task_ref, "units": units, "uses": uses,
        "bodies": bodies, "readings": readings,
        "readingRefs": list(readings),
    }


def _schema_root(schema: dict) -> dict:
    node = schema.get("$defs", {}).get("root", schema)
    while isinstance(node, dict) and isinstance(node.get("$ref"), str):
        ref = node["$ref"]
        if not ref.startswith("#/$defs/"):
            break
        node = schema.get("$defs", {}).get(ref.rsplit("/", 1)[1], {})
    if not isinstance(node, dict) or node.get("type") != "object":
        raise ValueError("saved Schema has no root object")
    return node


def _rename_fact_fields(node: Any) -> None:
    if isinstance(node, dict):
        props = node.get("properties")
        if isinstance(props, dict):
            required = node.get("required")
            for old, new in FACT_FIELD_RENAMES.items():
                if old in props:
                    props.pop(old)
                    props[new] = _indices() if new.endswith("Indices") else {"type": "integer", "minimum": 0}
                    if isinstance(required, list):
                        required[:] = [new if item == old else item for item in required]
            for retired in ("factRef", "evidenceSelectionRef"):
                if retired in props:
                    props.pop(retired)
                    if isinstance(required, list):
                        required[:] = [item for item in required if item != retired]
        for value in list(node.values()):
            _rename_fact_fields(value)
    elif isinstance(node, list):
        for value in node:
            _rename_fact_fields(value)


def _typed_schema(task_ref: str, category: str) -> dict:
    return _closed({
        "taskRef": {"type": "string", "const": task_ref},
        "category": {"type": "string", "const": category},
        "localId": _id(),
    })


def _v5_defs(schema: dict, task_ref: str) -> None:
    defs = schema.setdefault("$defs", {})
    defs["v5ObservationRef"] = _closed({
        "readingItemRef": _id(),
        "role": {"type": "string", "enum": list(ROLES)},
        "index": {"type": "integer", "minimum": 0},
    })
    defs["v5PriorObjectRef"] = _closed({"priorRef": _id()})
    defs["v5ObjectRef"] = {
        "anyOf": [{"$ref": "#/$defs/v5ObservationRef"}, {"$ref": "#/$defs/v5PriorObjectRef"}],
    }
    defs["v5PropertyRef"] = _typed_schema(task_ref, "properties")
    definition = _closed({
        "name": _id(), "meaning": _id(), "nature": _id(), "limitations": _strings(),
        "conditionRefs": _strings(), "modelingKind": _id(),
        "baseObjectRef": {"anyOf": [{"type": "null"}, {"$ref": "#/$defs/v5ObjectRef"}]},
        "typeDiscriminatorConditionRefs": _strings(), "businessThing": _id(),
        "instanceHandling": _id(), "responsibility": _id(),
    })
    defs["v5Definition"] = definition
    common = {
        "observedName": _id(), "useRefs": _strings(), "typeConditions": _strings(),
        "availableIdentity": _strings(), "behavior": _strings(), "factIndices": _indices(),
        "limitations": _strings(), "decision": {"type": "string"}, "reason": _id(),
        "behaviorDifferences": _strings(), "decisionConditionRefs": _strings(),
        "decisionFactIndices": _indices(),
    }
    branches = []
    for decision in DECISIONS:
        props = copy.deepcopy(common)
        props["decision"] = {"type": "string", "const": decision}
        if decision == "DEFINE_OBJECT":
            props.update({"observationStatus": {"type": "string", "enum": ["RETAINED", "CORRECTED"]}, "definition": {"$ref": "#/$defs/v5Definition"}})
        elif decision == "REFERENCE_OBJECT":
            props.update({"observationStatus": {"type": "string", "enum": ["RETAINED", "CORRECTED"]}, "definitionRef": {"$ref": "#/$defs/v5ObjectRef"}})
        elif decision == "AS_ATTRIBUTE":
            props.update({"observationStatus": {"type": "string", "enum": ["RETAINED", "CORRECTED"]}, "definitionRef": {"$ref": "#/$defs/v5PropertyRef"}})
        elif decision == "MERGE_CANDIDATE":
            props["mergeIntoObservationRef"] = {"$ref": "#/$defs/v5ObservationRef"}
        branches.append(_closed(props))
    defs["v5Observation"] = {"anyOf": branches}
    defs["v5Observations"] = _closed({role: {"type": "array", "items": {"$ref": "#/$defs/v5Observation"}} for role in ROLES})
    defs["v5SourceLink"] = _closed({
        "currentIndex": {"type": "integer", "minimum": 0},
        "sourceIndex": {"type": "integer", "minimum": 0},
        "orientation": {"type": "string", "enum": ["CURRENT_TO_SOURCE", "SOURCE_TO_CURRENT"]},
        "name": _id(), "meaning": _id(), "nature": _id(), "useRefs": _strings(),
        "conditionRefs": _strings(), "factIndices": _indices(), "limitations": _strings(),
        "carrier": _id(), "mechanism": _id(),
        "cardinality": _closed({"minimum": _id(), "maximum": _id(), "basisFactIndices": _indices()}),
        "optional": {"type": "boolean"},
    })
    base_result = {
        "disposition": {"type": "string", "enum": ["MODELED_SPECIFIC", "GENERIC_SUPPORTED", "UNRESOLVED", "EXCLUDED"]},
        "factIndices": _indices(), "reason": _id(), "gaps": _strings(),
        "observations": {"$ref": "#/$defs/v5Observations"},
    }
    defs["v5ReadingItemResult"] = _closed(base_result)
    with_links = copy.deepcopy(base_result)
    with_links["sourceLinks"] = {"type": "array", "items": {"$ref": "#/$defs/v5SourceLink"}}
    defs["v5SourceReadingItemResult"] = _closed(with_links)
    defs["v5Fact"] = _closed({
        "useRef": _id(), "quote": _id(),
        "context": {"anyOf": [{"type": "null"}, _id()]},
        "observation": _id(), "limitations": _strings(),
    })
    defs["v5RelationRef"] = {"anyOf": [
        _closed({"kind": {"type": "string", "const": "GLOBAL"}, "localId": _id()}),
        _closed({"kind": {"type": "string", "const": "SOURCE_LINK"}, "readingItemRef": _id(), "index": {"type": "integer", "minimum": 0}}),
        _closed({"kind": {"type": "string", "const": "PRIOR"}, "priorRef": _id()}),
    ]}
    defs["v5Dependency"] = _closed({
        "action": {"type": "string", "enum": ["REDIRECT", "QUARANTINE"]},
        "dependentRef": _closed({"taskRef": _id(), "category": _id(), "localId": _id()}),
    })
    defs["v5Amendment"] = _closed({
        "targetTaskScopedRef": _closed({"taskRef": _id(), "category": _id(), "localId": _id()}),
        "operation": {"type": "string", "enum": ["REPLACE", "RETRACT", "ADD_EVIDENCE", "RESTRICT_SCOPE"]},
        "replacementRecordRef": {"anyOf": [{"type": "null"}, _closed({"taskRef": _id(), "category": _id(), "localId": _id()})]},
        "reason": _id(), "factIndices": _indices(),
        "dependentRefActions": {"type": "array", "items": {"$ref": "#/$defs/v5Dependency"}},
    })


def make_schema(saved_v1_schema: dict, packet: dict, prior_results: Any = None) -> dict:
    """Derive the closed v5 schema while retaining the frozen v4 type surface."""
    state = _input_state(packet)
    if not isinstance(saved_v1_schema, dict):
        raise ValueError("saved v1 Schema must be an object")
    seed_packet = copy.deepcopy(packet)
    if state["task"].get("taskKind") == "ENTRY_PAIR":
        seed_packet["task"] = copy.deepcopy(seed_packet["task"])
        seed_packet["task"]["taskKind"] = "SINGLE_ENTRY"
        seed_packet["task"].pop("taskSides", None)
    # v4 remains read-only.  It supplies the retained typed definitions; no v4
    # response, prompt, or prior is sent across this boundary.
    schema = V4.make_schema(copy.deepcopy(saved_v1_schema), seed_packet)
    schema["$id"] = SCHEMA_ID
    schema["title"] = "Ontology response v5 (private source-first adapter)"
    root = _schema_root(schema)
    root["properties"].pop("businessCandidates", None)
    root["properties"].pop("evidenceSelections", None)
    root["required"] = [field for field in root.get("required", []) if field not in {"businessCandidates", "evidenceSelections"}]
    _rename_fact_fields(schema)
    # The retired candidate definition is otherwise an unreachable alternate
    # observation union and would misrepresent the v5 wire to a schema reader.
    schema["$defs"].pop("businessCandidate", None)
    _v5_defs(schema, state["taskRef"])
    defs = schema["$defs"]
    reading_properties = {}
    for ref, item in state["readings"].items():
        name = "v5SourceReadingItemResult" if item.get("kind") == "SOURCE_SELECTION" else "v5ReadingItemResult"
        reading_properties[ref] = {"$ref": "#/$defs/" + name}
    root["properties"]["readingItemResults"] = _closed(reading_properties)
    root["properties"]["facts"] = {"type": "array", "items": {"$ref": "#/$defs/v5Fact"}}
    root["properties"]["amendments"] = {"type": "array", "items": {"$ref": "#/$defs/v5Amendment"}}
    ontology = root["properties"].get("ontology")
    if not isinstance(ontology, dict):
        raise ValueError("saved Schema lacks ontology")
    # Existing categories keep their v4 fields, but all object/relation links
    # use the v5 address forms on the model wire.
    for name in ("identityCandidate", "property", "action", "rule", "dimension", "measure"):
        definition = defs.get(name)
        props = definition.get("properties") if isinstance(definition, dict) else None
        if not isinstance(props, dict):
            continue
        for field in ("objectRef", "ownerObjectRef", "observedObjectRef", "baseObjectRef"):
            if field in props:
                props[field] = {"$ref": "#/$defs/v5ObjectRef"}
        for field in ("participantObjectRefs", "objectRefs"):
            if field in props:
                props[field] = {"type": "array", "items": {"$ref": "#/$defs/v5ObjectRef"}}
        for field in ("relationRefs", "joinRelationRefs"):
            if field in props:
                props[field] = {"type": "array", "items": {"$ref": "#/$defs/v5RelationRef"}}
    relation = defs.get("relation")
    if isinstance(relation, dict) and isinstance(relation.get("properties"), dict):
        props = relation["properties"]
        for old in ("sourceCandidateRef", "targetCandidateRef", "sourceObjectRef", "targetObjectRef", "direction"):
            props.pop(old, None)
            relation["required"] = [field for field in relation.get("required", []) if field != old]
        props["fromObservationRef"] = {"$ref": "#/$defs/v5ObservationRef"}
        props["toObservationRef"] = {"$ref": "#/$defs/v5ObservationRef"}
        relation["required"].extend(["fromObservationRef", "toObservationRef"])
    root["properties"] = {field: root["properties"][field] for field in ROOT_FIELDS}
    root["required"] = list(ROOT_FIELDS)
    root["additionalProperties"] = False
    if isinstance(ontology.get("properties"), dict):
        ontology["properties"] = {field: ontology["properties"][field] for field in ONTOLOGY_CATEGORIES}
        ontology["required"] = list(ONTOLOGY_CATEGORIES)
        ontology["additionalProperties"] = False
    return schema


def parse_response(raw: str) -> dict:
    """Strictly parse one finite object, rejecting duplicate decoded keys."""
    if not isinstance(raw, str):
        raise ValueError("response text must be a string")

    def pairs(rows: list[tuple[str, Any]]) -> dict:
        answer: dict[str, Any] = {}
        for key, value in rows:
            if key in answer:
                raise ValueError("duplicate JSON object key: " + key)
            answer[key] = value
        return answer

    try:
        value = json.loads(raw, object_pairs_hook=pairs, parse_constant=lambda value: (_ for _ in ()).throw(ValueError("non-finite JSON number: " + value)))
    except (TypeError, ValueError, json.JSONDecodeError) as exc:
        raise ValueError("invalid strict JSON response: " + str(exc)) from exc
    if not isinstance(value, dict):
        raise ValueError("response JSON must be an object")
    return value


def _provider_schema_errors(schema: dict) -> list[str]:
    return list(V4._provider_schema_errors(schema))


def _error(errors: list[dict], code: str, detail: Any, ref: str | None = None) -> None:
    row = {"code": code, "detail": detail}
    if ref is not None:
        row["ref"] = ref
    errors.append(row)


def _index_rows(rows: Any, key: str, label: str, errors: list[dict]) -> dict[str, dict]:
    answer: dict[str, dict] = {}
    if not isinstance(rows, list):
        _error(errors, "SHAPE", label + " must be an array")
        return answer
    for row in rows:
        value = row.get(key) if isinstance(row, dict) else None
        if not isinstance(value, str) or not value or value in answer:
            _error(errors, "MISSING_OR_DUPLICATE_ID", value, label)
        elif isinstance(row, dict):
            answer[value] = row
    return answer


def _fact_indices(value: Any, fact_count: int, errors: list[dict], owner: str) -> None:
    if not isinstance(value, list):
        _error(errors, "FACT_INDEX_SHAPE", value, owner)
        return
    for index in value:
        if not _strict_int(index) or index < 0 or index >= fact_count:
            _error(errors, "FACT_INDEX", index, owner)


def _walk_fact_values(value: Any, fact_count: int, errors: list[dict], path: str = "") -> None:
    if isinstance(value, dict):
        for key, child in value.items():
            child_path = path + "/" + _pointer_part(key)
            if key in RETIRED_FACT_FIELDS:
                _error(errors, "RETIRED_FACT_FIELD", key, child_path)
            elif key.endswith("FactIndices") or key == "factIndices":
                _fact_indices(child, fact_count, errors, child_path)
            elif key in {"fromFactIndex", "toFactIndex"}:
                if not _strict_int(child) or child < 0 or child >= fact_count:
                    _error(errors, "FACT_INDEX", child, child_path)
            _walk_fact_values(child, fact_count, errors, child_path)
    elif isinstance(value, list):
        for index, child in enumerate(value):
            _walk_fact_values(child, fact_count, errors, path + "/" + str(index))


def _check_refs(values: Any, domain: dict[str, dict], errors: list[dict], code: str, owner: str) -> None:
    if not isinstance(values, list):
        _error(errors, code, "not an array", owner)
        return
    for value in values:
        if value not in domain:
            _error(errors, code, value, owner)


def _expression(value: Any, domains: dict[str, dict], errors: list[dict], owner: str, depth: int = 0) -> None:
    if not isinstance(value, dict) or depth > 40:
        _error(errors, "EXPRESSION_ARITY", "bounded expression object", owner)
        return
    operands = _list(value.get("operands"))
    count = len(operands)
    valid = {
        "ADD": count >= 2, "MULTIPLY": count >= 2, "AND": count >= 2, "OR": count >= 2,
        "SUBTRACT": count == 2, "DIVIDE": count == 2, "EQ": count == 2, "NE": count == 2,
        "GT": count == 2, "GTE": count == 2, "LT": count == 2, "LTE": count == 2,
        "ABS": count == 1, "NEGATE": count == 1, "NOT": count == 1, "SUM": count == 1,
        "ROUND": 1 <= count <= 2, "CONVERT": 1 <= count <= 2, "COALESCE": count >= 1,
        "MIN": count >= 1, "MAX": count >= 1, "REJECT": count <= 1, "THROW": count <= 1,
        "UNKNOWN_OPERATOR": isinstance(value.get("gap"), str) and bool(value["gap"]),
    }
    if not valid.get(value.get("operator"), False):
        _error(errors, "EXPRESSION_ARITY", {"operator": value.get("operator"), "operandCount": count}, owner)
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


def _pair_validation(value: Any) -> dict:
    if not isinstance(value, dict) or set(value) != set(PAIR_VALIDATION_FIELDS):
        raise ValueError("pair prior validation must be the exact four-field record")
    if value.get("contractComplete") is not True or not isinstance(value.get("semanticReviewState"), str) or not value["semanticReviewState"]:
        raise ValueError("pair prior validation is incomplete")
    if not isinstance(value.get("layers"), list) or not isinstance(value.get("limitations"), list):
        raise ValueError("pair prior validation fields are invalid")
    for layer in value["layers"]:
        if not isinstance(layer, dict) or set(layer) != {"layer", "status", "issues"}:
            raise ValueError("pair prior validation layer is not the closed validation shape")
        if not isinstance(layer["layer"], str) or not isinstance(layer["status"], str) or not isinstance(layer["issues"], list):
            raise ValueError("pair prior validation layer fields are invalid")
    return copy.deepcopy(value)


def _complete_v5_response(value: Any, side: str) -> dict:
    if not isinstance(value, dict) or set(value) != set(ROOT_FIELDS):
        raise ValueError(side + " prior does not retain the complete response-v5 root")
    if not isinstance(value.get("taskRef"), str) or not value["taskRef"]:
        raise ValueError(side + " prior has no taskRef")
    if not isinstance(value.get("readingItemResults"), dict) or not isinstance(value.get("ontology"), dict):
        raise ValueError(side + " prior is structurally incomplete")
    if set(value["ontology"]) != set(ONTOLOGY_CATEGORIES):
        raise ValueError(side + " prior lacks complete ontology")
    if any(not isinstance(value.get(name), list) for name in ROOT_FIELDS if name not in {"taskRef", "readingItemResults", "ontology", "scopeAssessment"}):
        raise ValueError(side + " prior has incomplete root arrays")
    return value


def _strict_priors(value: Any) -> dict[str, dict]:
    if not isinstance(value, list) or len(value) != 2:
        raise ValueError("ENTRY_PAIR requires exactly two ordered complete v5 priors")
    answer: dict[str, dict] = {}
    for expected, row in zip(("left", "right"), value):
        if not isinstance(row, dict) or set(row) != {"side", "response", "validation"} or row.get("side") != expected:
            raise ValueError("pair prior transport shape is invalid")
        _pair_validation(row.get("validation"))
        answer[expected.upper()] = _complete_v5_response(row.get("response"), expected.upper())
    if answer["LEFT"]["taskRef"] == answer["RIGHT"]["taskRef"]:
        raise ValueError("pair priors must retain distinct task identities")
    return answer


def _prior_catalog(priors: dict[str, dict]) -> list[dict]:
    rows: set[tuple[str, str, str, str]] = set()
    for side in ("LEFT", "RIGHT"):
        response = priors[side]
        task_ref = response["taskRef"]
        for reading_ref, result in response["readingItemResults"].items():
            rows.add((task_ref, "readingItemResults", reading_ref, side.lower()))
            observations = result.get("observations", {}) if isinstance(result, dict) else {}
            for role in ROLES:
                for index, observation in enumerate(_list(observations.get(role)) if isinstance(observations, dict) else []):
                    path = _pointer("readingItemResults", reading_ref, "observations", role, index)
                    rows.add((task_ref, "businessCandidates", path, side.lower()))
                    if isinstance(observation, dict) and observation.get("decision") == "DEFINE_OBJECT":
                        rows.add((task_ref, "objectTypes", path + "/definition", side.lower()))
            for index, _link in enumerate(_list(result.get("sourceLinks")) if isinstance(result, dict) else []):
                rows.add((task_ref, "relations", _pointer("readingItemResults", reading_ref, "sourceLinks", index), side.lower()))
        for category in ROOT_CATALOG_CATEGORIES:
            for index, row in enumerate(response.get(category, [])):
                if category == "facts":
                    local_id = _pointer(category, index)
                else:
                    local_id = row.get("quantityRef" if category == "valueSummaries" else "localId") if isinstance(row, dict) else None
                if isinstance(local_id, str) and local_id:
                    rows.add((task_ref, category, local_id, side.lower()))
        ontology = response["ontology"]
        for category in ONTOLOGY_CATEGORIES:
            for row in ontology.get(category, []):
                local_id = row.get("localId") if isinstance(row, dict) else None
                if isinstance(local_id, str) and local_id:
                    rows.add((task_ref, category, local_id, side.lower()))
    ordered = sorted(rows)
    return [
        {"ref": "P" + str(index), "taskRef": task, "category": category, "localId": local_id, "side": side}
        for index, (task, category, local_id, side) in enumerate(ordered, start=1)
    ]


def _prior_aliases(packet: dict, errors: list[dict]) -> dict[str, dict]:
    if packet.get("task", {}).get("taskKind") != "ENTRY_PAIR":
        return {}
    try:
        priors = _strict_priors(packet.get("firstRoundResults"))
        actual = _prior_catalog(priors)
        if packet.get("priorReferenceCatalog") != actual:
            _error(errors, "PAIR_CATALOG", "priorReferenceCatalog is not exact actual-prior directory")
            return {}
        return {row["ref"]: row for row in actual}
    except (TypeError, ValueError) as exc:
        _error(errors, "PAIR_PRIOR", str(exc))
        return {}


def _validate_result(packet: dict, result: Any, schema: Any, prior_results: Any = None) -> dict:
    errors: list[dict] = []
    try:
        state = _input_state(packet)
    except ValueError as exc:
        return {"valid": False, "errors": [{"code": "INPUT", "detail": str(exc)}], "projection": None}
    if not isinstance(schema, dict) or schema.get("$id") != SCHEMA_ID:
        _error(errors, "SCHEMA", "expected response-v5 Schema")
    elif isinstance(result, dict):
        # V5 changes ownership and fact addressing, not the frozen Schema
        # discipline.  Validate the unmodified V5 wire before any semantic
        # projection or retained predicates can inspect it.
        errors.extend(V4.BASE._ajv_validate(schema, result))
    else:
        _error(errors, "SCHEMA", "response must be a JSON object")
    if errors:
        return {"valid": False, "errors": errors, "projection": None}
    if not isinstance(result, dict) or set(result) != set(ROOT_FIELDS):
        return {"valid": False, "errors": [{"code": "ROOT_SHAPE", "detail": "exact v5 root required"}], "projection": None}
    task_ref = state["taskRef"]
    if result.get("taskRef") != task_ref:
        _error(errors, "TASK_REF", {"expected": task_ref, "actual": result.get("taskRef")})
    if not isinstance(result.get("ontology"), dict) or set(result["ontology"]) != set(ONTOLOGY_CATEGORIES):
        _error(errors, "ONTOLOGY_SHAPE", result.get("ontology"))
        return {"valid": False, "errors": errors, "projection": None}
    for field in ROOT_FIELDS:
        if field not in {"taskRef", "readingItemResults", "ontology", "scopeAssessment"} and not isinstance(result.get(field), list):
            _error(errors, "ROOT_ARRAY", field)
    if not isinstance(result.get("scopeAssessment"), dict):
        _error(errors, "SCOPE", result.get("scopeAssessment"))
    expected_readings = set(state["readingRefs"])
    actual_results = result.get("readingItemResults")
    if not isinstance(actual_results, dict) or set(actual_results) != expected_readings:
        _error(errors, "READING_RESULTS", {"expected": sorted(expected_readings), "actual": sorted(actual_results) if isinstance(actual_results, dict) else actual_results})
        return {"valid": False, "errors": errors, "projection": None}

    facts = result["facts"] if isinstance(result.get("facts"), list) else []
    for index, fact in enumerate(facts):
        if not isinstance(fact, dict) or set(fact) != set(FACT_FIELDS):
            _error(errors, "FACT_SHAPE", fact, str(index))
            continue
        use = state["uses"].get(fact.get("useRef"))
        unit = state["units"].get(use.get("materialRef")) if use else None
        body = state["bodies"].get(unit.get("bodyRef")) if unit else None
        text = body.get("exactText") if body else None
        quote, context = fact.get("quote"), fact.get("context")
        if not isinstance(quote, str) or not quote or not isinstance(text, str) or quote not in text:
            _error(errors, "QUOTE_NOT_CONTINUOUS", quote, str(index))
        else:
            locations = [position for position in range(len(text)) if text.startswith(quote, position)]
            if context is None:
                if len(locations) != 1:
                    _error(errors, "QUOTE_NOT_UNIQUE", quote, str(index))
            elif (
                not isinstance(context, str)
                or not context
                or context.count(quote) != 1
                or context not in text
                or sum(1 for position in range(len(text)) if text.startswith(context, position)) != 1
            ):
                _error(errors, "QUOTE_NOT_UNIQUE", quote, str(index))
        if not isinstance(fact.get("observation"), str) or not fact["observation"]:
            _error(errors, "FACT_OBSERVATION", fact.get("observation"), str(index))
        if context is not None and not isinstance(context, str):
            _error(errors, "FACT_CONTEXT", context, str(index))
        if not isinstance(fact.get("limitations"), list) or not use:
            _error(errors, "FACT_USE", fact.get("useRef"), str(index))
    _walk_fact_values(result, len(facts), errors)

    domains: dict[str, dict] = {
        name: _index_rows(result.get(name), "localId", name, errors)
        for name in ("conditions", "sourceBindings", "valueStages", "quantityComparisons", "orderingClaims", "correspondences", "unknowns", "conflicts")
    }
    domains["valueSummaries"] = _index_rows(result.get("valueSummaries"), "quantityRef", "valueSummaries", errors)
    for category in ONTOLOGY_CATEGORIES:
        domains[category] = _index_rows(result["ontology"].get(category), "localId", category, errors)
    prior_aliases = _prior_aliases(packet, errors)

    observations: dict[str, dict] = {}
    observation_meta: dict[str, tuple[str, str, int]] = {}
    definition_data: dict[str, dict] = {}
    source_links: list[tuple[str, int, dict]] = []
    allowed_result_fields = {"disposition", "factIndices", "reason", "gaps", "observations"}
    for reading_ref in state["readingRefs"]:
        row = actual_results[reading_ref]
        item = state["readings"][reading_ref]
        expected_fields = set(allowed_result_fields)
        if item.get("kind") == "SOURCE_SELECTION":
            expected_fields.add("sourceLinks")
        if not isinstance(row, dict) or set(row) != expected_fields:
            _error(errors, "READING_RESULT_SHAPE", row, reading_ref)
            continue
        if row.get("disposition") not in {"MODELED_SPECIFIC", "GENERIC_SUPPORTED", "UNRESOLVED", "EXCLUDED"}:
            _error(errors, "READING_DISPOSITION", row.get("disposition"), reading_ref)
        if not isinstance(row.get("reason"), str) or not row["reason"] or not isinstance(row.get("gaps"), list):
            _error(errors, "READING_REASON", row.get("reason"), reading_ref)
        roles = row.get("observations")
        if not isinstance(roles, dict) or set(roles) != set(ROLES):
            _error(errors, "OBSERVATIONS_SHAPE", roles, reading_ref)
            continue
        for role in ROLES:
            values = roles[role]
            if not isinstance(values, list):
                _error(errors, "OBSERVATION_ARRAY", role, reading_ref)
                continue
            for index, observation in enumerate(values):
                pointer = _pointer("readingItemResults", reading_ref, "observations", role, index)
                observations[pointer] = observation
                observation_meta[pointer] = (reading_ref, role, index)
                if not isinstance(observation, dict):
                    _error(errors, "OBSERVATION_SHAPE", observation, pointer)
                    continue
                decision = observation.get("decision")
                extra = {
                    "DEFINE_OBJECT": {"observationStatus", "definition"},
                    "REFERENCE_OBJECT": {"observationStatus", "definitionRef"},
                    "AS_ATTRIBUTE": {"observationStatus", "definitionRef"},
                    "MERGE_CANDIDATE": {"mergeIntoObservationRef"},
                    "EXCLUDE": set(), "UNRESOLVED": set(),
                }.get(decision)
                if extra is None or set(observation) != set(OBSERVATION_FIELDS) | extra:
                    _error(errors, "OBSERVATION_FIELDS", decision, pointer)
                    continue
                if not isinstance(observation.get("observedName"), str) or not observation["observedName"]:
                    _error(errors, "OBSERVATION_NAME", observation.get("observedName"), pointer)
                _check_refs(observation.get("useRefs"), state["uses"], errors, "OBSERVATION_USE", pointer)
                _check_refs(observation.get("typeConditions"), domains["conditions"], errors, "OBSERVATION_CONDITION", pointer)
                _check_refs(observation.get("decisionConditionRefs"), domains["conditions"], errors, "OBSERVATION_DECISION_CONDITION", pointer)
                if decision in {"DEFINE_OBJECT", "REFERENCE_OBJECT", "AS_ATTRIBUTE"} and observation.get("observationStatus") not in {"RETAINED", "CORRECTED"}:
                    _error(errors, "OBSERVATION_STATUS", observation.get("observationStatus"), pointer)
                if decision == "DEFINE_OBJECT":
                    definition = observation.get("definition")
                    if not isinstance(definition, dict) or set(definition) != set(DEFINITION_FIELDS):
                        _error(errors, "DEFINITION_SHAPE", definition, pointer)
                    else:
                        if any(not isinstance(definition.get(field), str) or not definition[field] for field in ("name", "meaning", "nature", "modelingKind", "businessThing", "instanceHandling", "responsibility")):
                            _error(errors, "DEFINITION_TEXT", definition, pointer)
                        _check_refs(definition.get("conditionRefs"), domains["conditions"], errors, "DEFINITION_CONDITION", pointer)
                        _check_refs(definition.get("typeDiscriminatorConditionRefs"), domains["conditions"], errors, "DEFINITION_TYPE_CONDITION", pointer)
                        definition_data[pointer + "/definition"] = definition
        if item.get("kind") == "SOURCE_SELECTION":
            links = row.get("sourceLinks")
            if not isinstance(links, list):
                _error(errors, "SOURCE_LINKS", links, reading_ref)
            else:
                for index, link in enumerate(links):
                    source_links.append((reading_ref, index, link))
                    expected = {"currentIndex", "sourceIndex", "orientation", "name", "meaning", "nature", "useRefs", "conditionRefs", "factIndices", "limitations", "carrier", "mechanism", "cardinality", "optional"}
                    if not isinstance(link, dict) or set(link) != expected:
                        _error(errors, "SOURCE_LINK_SHAPE", link, reading_ref)
                    elif link.get("orientation") not in {"CURRENT_TO_SOURCE", "SOURCE_TO_CURRENT"}:
                        _error(errors, "SOURCE_LINK_ORIENTATION", link.get("orientation"), reading_ref)
                    else:
                        _check_refs(link.get("useRefs"), state["uses"], errors, "SOURCE_LINK_USE", reading_ref)
                        _check_refs(link.get("conditionRefs"), domains["conditions"], errors, "SOURCE_LINK_CONDITION", reading_ref)
                        cardinality = link.get("cardinality")
                        if not isinstance(cardinality, dict) or set(cardinality) != {"minimum", "maximum", "basisFactIndices"}:
                            _error(errors, "SOURCE_LINK_CARDINALITY", cardinality, reading_ref)

    # This is the V5-owned-address adaptation of the frozen V4 prior-record
    # loop.  It deliberately enumerates the actual complete prior responses;
    # neither projections nor name matching can create a prior record.
    priors: dict[str, dict] = {}
    if state["task"].get("taskKind") == "ENTRY_PAIR":
        try:
            priors = _strict_priors(packet.get("firstRoundResults"))
        except (TypeError, ValueError):
            priors = {}
    prior_records: dict[tuple[str, str, str], dict] = {}
    prior_objects: dict[tuple[str, str, str], dict] = {}
    for side in ("LEFT", "RIGHT"):
        prior = priors.get(side)
        if not isinstance(prior, dict):
            continue
        prior_task = prior["taskRef"]
        for prior_reading, prior_result in prior["readingItemResults"].items():
            if not isinstance(prior_result, dict):
                continue
            prior_records[(prior_task, "readingItemResults", prior_reading)] = prior_result
            prior_roles = prior_result.get("observations")
            if isinstance(prior_roles, dict):
                for role in ROLES:
                    for index, prior_observation in enumerate(_list(prior_roles.get(role))):
                        path = _pointer("readingItemResults", prior_reading, "observations", role, index)
                        if isinstance(prior_observation, dict):
                            prior_records[(prior_task, "businessCandidates", path)] = prior_observation
                            definition = prior_observation.get("definition") if prior_observation.get("decision") == "DEFINE_OBJECT" else None
                            if isinstance(definition, dict):
                                definition_path = path + "/definition"
                                prior_records[(prior_task, "objectTypes", definition_path)] = definition
                                prior_objects[(prior_task, "objectTypes", definition_path)] = definition
            for index, prior_link in enumerate(_list(prior_result.get("sourceLinks"))):
                if isinstance(prior_link, dict):
                    path = _pointer("readingItemResults", prior_reading, "sourceLinks", index)
                    prior_records[(prior_task, "relations", path)] = prior_link
        for category in ROOT_CATALOG_CATEGORIES:
            for index, prior_row in enumerate(_list(prior.get(category))):
                local_id = _pointer(category, index) if category == "facts" else prior_row.get("quantityRef" if category == "valueSummaries" else "localId") if isinstance(prior_row, dict) else None
                if isinstance(local_id, str) and local_id and isinstance(prior_row, dict):
                    prior_records[(prior_task, category, local_id)] = prior_row
        prior_ontology = prior.get("ontology")
        if isinstance(prior_ontology, dict):
            for category in ONTOLOGY_CATEGORIES:
                for prior_row in _list(prior_ontology.get(category)):
                    local_id = prior_row.get("localId") if isinstance(prior_row, dict) else None
                    if isinstance(local_id, str) and local_id:
                        prior_records[(prior_task, category, local_id)] = prior_row

    def current_typed_exists(value: Any) -> bool:
        key = _typed_key(value)
        if key is None or key[0] != task_ref:
            return False
        category, local_id = key[1], key[2]
        if category == "facts":
            return local_id in {_pointer("facts", index) for index in range(len(facts))}
        if category == "readingItemResults":
            return local_id in actual_results
        if category == "businessCandidates":
            return local_id in observations
        if category == "objectTypes":
            return local_id in definition_data
        if category == "relations":
            return local_id in domains["relations"] or any(
                local_id == _pointer("readingItemResults", reading_ref, "sourceLinks", index)
                for reading_ref, index, _link in source_links
            )
        return local_id in domains.get(category, {})

    def known_typed_exists(value: Any) -> bool:
        key = _typed_key(value)
        return current_typed_exists(value) or (key is not None and key in prior_records)

    def object_definition_for(value: Any) -> dict | None:
        key = _typed_key(value)
        if key is None or key[1] != "objectTypes":
            return None
        if key[0] == task_ref:
            return definition_data.get(key[2])
        return prior_objects.get(key)

    def observation_pointer(value: Any) -> str | None:
        if not isinstance(value, dict) or set(value) != {"readingItemRef", "role", "index"}:
            return None
        reading, role, index = value.get("readingItemRef"), value.get("role"), value.get("index")
        if not isinstance(reading, str) or reading not in state["readings"] or role not in ROLES or not _strict_int(index) or index < 0:
            return None
        pointer = _pointer("readingItemResults", reading, "observations", role, index)
        return pointer if pointer in observations else None

    resolving: set[str] = set()
    resolved: dict[str, tuple[str, dict | None, dict | None]] = {}

    def resolve_object_ref(value: Any, owner: str) -> tuple[str, dict | None, dict | None] | None:
        if isinstance(value, dict) and set(value) == {"priorRef"}:
            alias = prior_aliases.get(value.get("priorRef"))
            target = _typed(alias["taskRef"], "objectTypes", alias["localId"]) if alias and alias.get("category") == "objectTypes" else None
            if target is not None and object_definition_for(target) is not None:
                return ("OBJECT", target, None)
            _error(errors, "PRIOR_OBJECT_REFERENCE", value, owner)
            return None
        pointer = observation_pointer(value)
        if pointer is None:
            _error(errors, "OBSERVATION_REFERENCE", value, owner)
            return None
        return resolve_observation(pointer)

    def resolve_observation(pointer: str) -> tuple[str, dict | None, dict | None] | None:
        if pointer in resolved:
            return resolved[pointer]
        if pointer in resolving:
            _error(errors, "OBSERVATION_REFERENCE_CYCLE", pointer, pointer)
            return None
        resolving.add(pointer)
        observation = observations.get(pointer)
        if not isinstance(observation, dict):
            answer = None
        elif observation.get("decision") == "DEFINE_OBJECT":
            answer = ("OBJECT", _typed(task_ref, "objectTypes", pointer + "/definition"), {"readingItemRef": observation_meta[pointer][0], "role": observation_meta[pointer][1], "index": observation_meta[pointer][2]})
        elif observation.get("decision") == "REFERENCE_OBJECT":
            answer = resolve_object_ref(observation.get("definitionRef"), pointer)
        elif observation.get("decision") == "MERGE_CANDIDATE":
            target = observation_pointer(observation.get("mergeIntoObservationRef"))
            if target is None or observation_meta.get(target, (None, None, None))[:2] != observation_meta[pointer][:2] or target == pointer:
                _error(errors, "MERGE_REFERENCE", observation.get("mergeIntoObservationRef"), pointer)
                answer = None
            else:
                answer = resolve_observation(target)
        elif observation.get("decision") == "AS_ATTRIBUTE":
            key = _typed_key(observation.get("definitionRef"))
            if key is None or key[0] != task_ref or key[1] != "properties" or key[2] not in domains["properties"]:
                _error(errors, "ATTRIBUTE_REFERENCE", observation.get("definitionRef"), pointer)
                answer = None
            else:
                answer = ("ATTRIBUTE", observation["definitionRef"], {"readingItemRef": observation_meta[pointer][0], "role": observation_meta[pointer][1], "index": observation_meta[pointer][2]})
        elif observation.get("decision") in {"EXCLUDE", "UNRESOLVED"}:
            answer = ("EXCLUDED" if observation["decision"] == "EXCLUDE" else "UNRESOLVED", None, None)
        else:
            answer = None
        resolving.discard(pointer)
        if answer is not None:
            resolved[pointer] = answer
        return answer

    for pointer in observations:
        resolve_observation(pointer)

    def valid_object(value: Any, owner: str, *, allow_null: bool = False) -> dict | None:
        if value is None and allow_null:
            return None
        answer = resolve_object_ref(value, owner)
        if answer is None or answer[0] != "OBJECT" or not isinstance(answer[1], dict):
            _error(errors, "OBJECT_REFERENCE", value, owner)
            return None
        if object_definition_for(answer[1]) is None:
            _error(errors, "OBJECT_REFERENCE", value, owner)
            return None
        return answer[1]

    for pointer, definition in definition_data.items():
        valid_object(definition.get("baseObjectRef"), pointer, allow_null=True)

    for category in ONTOLOGY_CATEGORIES:
        for local_id, row in domains[category].items():
            owner = category + "." + local_id
            _check_refs(row.get("useRefs"), state["uses"], errors, "DEFINITION_USE", owner)
            _check_refs(row.get("conditionRefs"), domains["conditions"], errors, "DEFINITION_CONDITION", owner)
            reading_refs = row.get("readingItemRefs")
            if not isinstance(reading_refs, list) or not reading_refs or any(ref not in state["readings"] for ref in reading_refs):
                _error(errors, "READING_ITEM_SCOPE", reading_refs, owner)
    for local_id, row in domains["conditions"].items():
        _check_refs(row.get("useRefs"), state["uses"], errors, "CONDITION_USE", local_id)
        _check_refs(row.get("childConditionRefs"), domains["conditions"], errors, "CONDITION_CHILD", local_id)
        _expression(row.get("expression"), domains, errors, "conditions." + local_id)
    for local_id, row in domains["sourceBindings"].items():
        use = state["uses"].get(row.get("useRef"))
        if use is None or use.get("materialRef") != row.get("materialRef"):
            _error(errors, "BINDING_MATERIAL_USE", row.get("useRef"), local_id)
    for local_id, row in domains["valueStages"].items():
        use = state["uses"].get(row.get("useRef"))
        binding = domains["sourceBindings"].get(row.get("bindingRef"))
        if (
            use is None
            or row.get("executionContext") != use.get("executionContext")
            or binding is None
            or binding.get("useRef") != row.get("useRef")
        ):
            _error(errors, "STAGE_CONTEXT_OR_BINDING", row, local_id)
        _check_refs(row.get("applicableConditionRefs"), domains["conditions"], errors, "STAGE_CONDITION", local_id)
        for fact_index in _list(row.get("factIndices")):
            if _strict_int(fact_index) and 0 <= fact_index < len(facts):
                if facts[fact_index].get("useRef") != row.get("useRef"):
                    _error(errors, "STAGE_FACT_USE", fact_index, local_id)
    for local_id, row in domains["identityCandidates"].items():
        valid_object(row.get("objectRef"), "identityCandidates." + local_id)
    for local_id, row in domains["properties"].items():
        valid_object(row.get("ownerObjectRef"), "properties." + local_id)
        _check_refs(row.get("readConditionRefs"), domains["conditions"], errors, "PROPERTY_READ_CONDITION", local_id)
        _check_refs(row.get("writeConditionRefs"), domains["conditions"], errors, "PROPERTY_WRITE_CONDITION", local_id)
    for local_id, row in domains["actions"].items():
        for value in _list(row.get("participantObjectRefs")):
            valid_object(value, "actions." + local_id)
        _check_refs(row.get("inputRefs"), domains["sourceBindings"], errors, "ACTION_INPUT", local_id)
        _check_refs(row.get("outputRefs"), domains["sourceBindings"], errors, "ACTION_OUTPUT", local_id)
        _check_refs(row.get("preconditionRefs"), domains["conditions"], errors, "ACTION_CONDITION", local_id)
        _check_refs(row.get("ruleRefs"), domains["rules"], errors, "ACTION_RULE", local_id)
    for local_id, row in domains["rules"].items():
        for value in _list(row.get("objectRefs")):
            valid_object(value, "rules." + local_id)
        _check_refs(row.get("actionRefs"), domains["actions"], errors, "RULE_ACTION", local_id)
        _check_refs(row.get("configurationRefs"), domains["sourceBindings"], errors, "RULE_BINDING", local_id)
        _check_refs(row.get("loopConditionRefs"), domains["conditions"], errors, "RULE_CONDITION", local_id)
        _expression(row.get("predicate"), domains, errors, "rules." + local_id)
    for local_id, row in domains["processes"].items():
        _check_refs(row.get("entryConditionRefs"), domains["conditions"], errors, "PROCESS_CONDITION", local_id)
        _check_refs(row.get("exitConditionRefs"), domains["conditions"], errors, "PROCESS_CONDITION", local_id)
        _check_refs(row.get("actionRefs"), domains["actions"], errors, "PROCESS_ACTION", local_id)
        stage_ids: set[str] = set()
        for stage in _list(row.get("stages")):
            if not isinstance(stage, dict) or not isinstance(stage.get("localId"), str) or not stage["localId"]:
                _error(errors, "PROCESS_STAGE", stage, local_id)
                continue
            if stage["localId"] in stage_ids:
                _error(errors, "PROCESS_STAGE_DUPLICATE", stage["localId"], local_id)
            stage_ids.add(stage["localId"])
            _check_refs(stage.get("useRefs"), state["uses"], errors, "PROCESS_STAGE_USE", local_id)
            _check_refs(stage.get("actionRefs"), domains["actions"], errors, "PROCESS_STAGE_ACTION", local_id)
            _check_refs(stage.get("conditionRefs"), domains["conditions"], errors, "PROCESS_STAGE_CONDITION", local_id)
        for transition in _list(row.get("transitions")):
            if not isinstance(transition, dict):
                _error(errors, "PROCESS_TRANSITION", transition, local_id)
                continue
            for endpoint in (transition.get("fromStageRef"), transition.get("toStageRef")):
                if endpoint is not None and endpoint not in stage_ids:
                    _error(errors, "PROCESS_STAGE_REFERENCE", endpoint, local_id)
            _check_refs(transition.get("conditionRefs"), domains["conditions"], errors, "PROCESS_TRANSITION_CONDITION", local_id)

    relation_endpoints: list[dict] = []
    relation_refs: set[tuple[str, str, int | None]] = set()
    for reading_ref, index, link in source_links:
        owner = _pointer("readingItemResults", reading_ref, "sourceLinks", index)
        roles = actual_results[reading_ref].get("observations", {})
        current_index, source_index = link.get("currentIndex") if isinstance(link, dict) else None, link.get("sourceIndex") if isinstance(link, dict) else None
        if not _strict_int(current_index) or not _strict_int(source_index) or current_index < 0 or source_index < 0 or current_index >= len(_list(roles.get("CURRENT"))) or source_index >= len(_list(roles.get("SOURCE"))):
            _error(errors, "SOURCE_LINK_ENDPOINT_INDEX", link, owner)
            continue
        current = resolve_observation(_pointer("readingItemResults", reading_ref, "observations", "CURRENT", current_index))
        source = resolve_observation(_pointer("readingItemResults", reading_ref, "observations", "SOURCE", source_index))
        if not current or current[0] != "OBJECT" or not source or source[0] != "OBJECT":
            _error(errors, "SOURCE_LINK_ENDPOINT", link, owner)
            continue
        if link.get("orientation") == "CURRENT_TO_SOURCE":
            from_ref, to_ref = current[1], source[1]
        else:
            from_ref, to_ref = source[1], current[1]
        relation_refs.add(("SOURCE_LINK", reading_ref, index))
        relation_endpoints.append({"relationRef": {"kind": "SOURCE_LINK", "readingItemRef": reading_ref, "index": index}, "fromObjectRef": from_ref, "toObjectRef": to_ref})
    for local_id, row in domains["relations"].items():
        first = resolve_object_ref(row.get("fromObservationRef"), "relations." + local_id)
        second = resolve_object_ref(row.get("toObservationRef"), "relations." + local_id)
        if not first or first[0] != "OBJECT" or not second or second[0] != "OBJECT":
            _error(errors, "RELATION_ENDPOINT", local_id, local_id)
        else:
            relation_endpoints.append({"relationRef": {"kind": "GLOBAL", "localId": local_id}, "fromObjectRef": first[1], "toObjectRef": second[1]})
        relation_refs.add(("GLOBAL", local_id, None))

    def valid_relation(value: Any, owner: str) -> bool:
        if not isinstance(value, dict):
            _error(errors, "RELATION_REFERENCE", value, owner)
            return False
        if set(value) == {"kind", "localId"} and value.get("kind") == "GLOBAL":
            valid = ("GLOBAL", value.get("localId"), None) in relation_refs
        elif set(value) == {"kind", "readingItemRef", "index"} and value.get("kind") == "SOURCE_LINK" and _strict_int(value.get("index")):
            valid = ("SOURCE_LINK", value.get("readingItemRef"), value.get("index")) in relation_refs
        elif set(value) == {"kind", "priorRef"} and value.get("kind") == "PRIOR":
            alias = prior_aliases.get(value.get("priorRef"))
            valid = bool(alias and alias.get("category") == "relations")
        else:
            valid = False
        if not valid:
            _error(errors, "RELATION_REFERENCE", value, owner)
        return valid

    for local_id, row in domains["dimensions"].items():
        valid_object(row.get("observedObjectRef"), "dimensions." + local_id)
        _check_refs(row.get("propertyRefs"), domains["properties"], errors, "DIMENSION_PROPERTY", local_id)
        for ref in _list(row.get("relationRefs")):
            valid_relation(ref, "dimensions." + local_id)
    for local_id, row in domains["measures"].items():
        _expression(row.get("expression"), domains, errors, "measures." + local_id)
        for ref in _list(row.get("objectRefs")):
            valid_object(ref, "measures." + local_id)
        for field, domain in (("sourceBindingRefs", "sourceBindings"), ("selfBindingRefs", "sourceBindings"), ("directInputBindings", "sourceBindings"), ("stageRefs", "valueStages"), ("filterConditionRefs", "conditions")):
            _check_refs(row.get(field), domains[domain], errors, "MEASURE_REFERENCE", local_id)
        for ref in _list(row.get("joinRelationRefs")):
            valid_relation(ref, "measures." + local_id)
        if row.get("defaultHandling") is None:
            _error(errors, "MEASURE_DEFAULT", row.get("defaultHandling"), local_id)
    for local_id, row in domains["metrics"].items():
        _expression(row.get("expression"), domains, errors, "metrics." + local_id)
        _check_refs(row.get("operandRefs"), domains["measures"], errors, "METRIC_MEASURE", local_id)
        _check_refs(row.get("measureRefs"), domains["measures"], errors, "METRIC_MEASURE", local_id)
        _check_refs(row.get("dimensionRefs"), domains["dimensions"], errors, "METRIC_DIMENSION", local_id)
        _check_refs(row.get("filterConditionRefs"), domains["conditions"], errors, "METRIC_CONDITION", local_id)
        _check_refs(row.get("comparisonRefs"), domains["quantityComparisons"], errors, "METRIC_COMPARISON", local_id)
        if not _list(row.get("operandRefs")) or not _list(row.get("measureRefs")):
            _error(errors, "METRIC_MEASURE", "metric requires actual measure inputs and operands", local_id)
    for local_id, row in domains["quantityComparisons"].items():
        if row.get("leftQuantityRef") not in domains["measures"] or row.get("rightQuantityRef") not in domains["measures"]:
            _error(errors, "COMPARISON_MEASURE", local_id, local_id)
        _check_refs(row.get("conditionRefs"), domains["conditions"], errors, "COMPARISON_CONDITION", local_id)
        for decision in (row.get("difference"), row.get("ratio")):
            if isinstance(decision, dict) and decision.get("metricRef") is not None and decision["metricRef"] not in domains["metrics"]:
                _error(errors, "COMPARISON_METRIC", decision["metricRef"], local_id)
    summaries: dict[str, list[dict]] = collections.defaultdict(list)
    for row in result.get("valueSummaries", []):
        if isinstance(row, dict) and isinstance(row.get("quantityRef"), str):
            summaries[row["quantityRef"]].append(row)
    for local_id, row in domains["measures"].items():
        values = summaries.get(local_id, [])
        if len(values) != 1:
            _error(errors, "MEASURE_SUMMARY_COUNT", len(values), local_id)
        elif values[0].get("staticStatus") == "COMPLETE_WITHIN_PROVIDED_SCOPE" and not _list(row.get("observationExitFactIndices")):
            _error(errors, "COMPLETE_MEASURE_WITHOUT_EXIT", local_id, local_id)
        elif values[0].get("staticStatus") == "PARTIAL" and not _list(values[0].get("staticGaps")):
            _error(errors, "PARTIAL_MEASURE_WITHOUT_STATIC_GAP", local_id, local_id)
    for quantity_ref, rows in summaries.items():
        if quantity_ref not in domains["measures"]:
            _error(errors, "VALUE_SUMMARY_MEASURE", quantity_ref)
        for summary in rows:
            _check_refs(summary.get("stageRefs"), domains["valueStages"], errors, "SUMMARY_STAGE", quantity_ref)

    amended_prior_subjects: set[tuple[str, str, str]] = set()
    if state["task"].get("taskKind") == "ENTRY_PAIR":
        task_sides = state["task"].get("taskSides") if isinstance(state["task"].get("taskSides"), dict) else {}

        def prior_side_for_task(prior_task_ref: str) -> str | None:
            return next((side for side in ("LEFT", "RIGHT") if priors.get(side, {}).get("taskRef") == prior_task_ref), None)

        def mapped_current_reading_item(side: str, original_ref: str) -> str | None:
            side_row = task_sides.get(side)
            mapping = side_row.get("inputRefMap", {}).get("readingItemRefs") if isinstance(side_row, dict) else None
            targets = [row.get("to") for row in _list(mapping) if isinstance(row, dict) and row.get("from") == original_ref]
            return targets[0] if len(targets) == 1 and isinstance(targets[0], str) else None

        amended_targets: set[tuple[str, str, str]] = set()
        for amendment_index, amendment in enumerate(_list(result.get("amendments"))):
            amendment_id = _pointer("amendments", amendment_index)
            if not isinstance(amendment, dict):
                _error(errors, "AMENDMENT_SHAPE", amendment, amendment_id)
                continue
            target = _typed_key(amendment.get("targetTaskScopedRef"))
            operation = amendment.get("operation")
            replacement_value = amendment.get("replacementRecordRef")
            replacement = _typed_key(replacement_value) if replacement_value is not None else None
            if target is None or target not in prior_records:
                _error(errors, "AMENDMENT_PRIOR_TARGET", amendment.get("targetTaskScopedRef"), amendment_id)
                continue
            if target in amended_targets:
                _error(errors, "AMENDMENT_DUPLICATE_OWNER", amendment.get("targetTaskScopedRef"), amendment_id)
            amended_targets.add(target)
            category = target[1]
            nested_reading_record = (
                category in {"businessCandidates", "objectTypes"}
                or (category == "relations" and target[2].startswith("/readingItemResults/"))
            )
            simple_owner = category in {"readingItemResults", "facts"}
            if nested_reading_record:
                _error(errors, "AMENDMENT_NESTED_OWNER", amendment.get("targetTaskScopedRef"), amendment_id)
            elif simple_owner:
                if operation not in {"REPLACE", "RETRACT"}:
                    _error(errors, "AMENDMENT_OWNER_OR_OPERATION", {"category": category, "operation": operation}, amendment_id)
            elif operation not in {"ADD_EVIDENCE", "REPLACE", "RETRACT", "RESTRICT_SCOPE"}:
                _error(errors, "AMENDMENT_OPERATION", operation, amendment_id)
            if operation == "REPLACE":
                if replacement is None or not current_typed_exists(replacement_value):
                    _error(errors, "AMENDMENT_REPLACEMENT", replacement_value, amendment_id)
                elif replacement[1] != category:
                    _error(errors, "AMENDMENT_REPLACEMENT_CATEGORY", replacement_value, amendment_id)
                elif category == "readingItemResults":
                    side = prior_side_for_task(target[0])
                    expected = mapped_current_reading_item(side, target[2]) if side else None
                    if replacement[2] != expected:
                        _error(errors, "AMENDMENT_READING_ITEM_SIDE", replacement_value, amendment_id)
            elif replacement_value is not None:
                _error(errors, "AMENDMENT_UNEXPECTED_REPLACEMENT", replacement_value, amendment_id)
            for action in _list(amendment.get("dependentRefActions")):
                dependent = action.get("dependentRef") if isinstance(action, dict) else None
                if not known_typed_exists(dependent):
                    _error(errors, "AMENDMENT_DEPENDENT", dependent, amendment_id)
            if category in {"measures", "rules"}:
                amended_prior_subjects.add(target)

        for correspondence_id, correspondence in domains["correspondences"].items():
            for label in ("left", "right"):
                side = label.upper()
                prior_task = priors.get(side, {}).get("taskRef")
                if correspondence.get(label + "TaskRef") != prior_task:
                    _error(errors, "CORRESPONDENCE_TASK_SIDE", {"side": label, "taskRef": correspondence.get(label + "TaskRef")}, correspondence_id)
                    continue
                object_ref = correspondence.get(label + "ObjectRef")
                if object_ref is not None and (prior_task, "objectTypes", object_ref) not in prior_records:
                    _error(errors, "CORRESPONDENCE_OBJECT_SIDE", {"side": label, "objectRef": object_ref}, correspondence_id)
                entities = correspondence.get("priorEntityRefs", {}).get(label) if isinstance(correspondence.get("priorEntityRefs"), dict) else None
                if not isinstance(entities, list):
                    _error(errors, "CORRESPONDENCE_ENTITY_SHAPE", label, correspondence_id)
                else:
                    for object_ref in entities:
                        if (prior_task, "objectTypes", object_ref) not in prior_records:
                            _error(errors, "CORRESPONDENCE_ENTITY_SIDE", {"side": label, "objectRef": object_ref}, correspondence_id)
    elif result.get("amendments"):
        _error(errors, "SINGLE_AMENDMENTS", result.get("amendments"))

    for local_id, row in domains["unknowns"].items():
        subject = row.get("subjectRef")
        if subject is not None and not known_typed_exists(subject):
            _error(errors, "UNKNOWN_SUBJECT_REFERENCE", subject, local_id)
    for local_id, row in domains["conflicts"].items():
        for subject in _list(row.get("subjectRefs")):
            if not known_typed_exists(subject):
                _error(errors, "CONFLICT_SUBJECT_REFERENCE", subject, local_id)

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
        for fact_key in ("fromFactIndex", "toFactIndex"):
            fact_index = row.get(fact_key)
            if not _strict_int(fact_index) or fact_index < 0 or fact_index >= len(facts):
                _error(errors, "ORDERING_FACT", fact_index, local_id)
        _fact_indices(row.get("basisFactIndices"), len(facts), errors, local_id)
        if not _list(row.get("basisFactIndices")):
            _error(errors, "ORDERING_BASIS", "empty", local_id)
        guard = row.get("guardConditionRef")
        if guard is not None and guard not in domains["conditions"]:
            _error(errors, "ORDERING_GUARD", guard, local_id)
        if row.get("fromFactIndex") == row.get("toFactIndex"):
            _error(errors, "ORDERING_SELF_CYCLE", row.get("fromFactIndex"), local_id)
        if row.get("relation") == "LOOP_CARRIED" and row.get("iterationBoundary") is None:
            _error(errors, "ORDERING_LOOP_BOUNDARY", local_id, local_id)

    def fact_context(index: Any) -> str | None:
        if not _strict_int(index) or index < 0 or index >= len(facts):
            return None
        use = state["uses"].get(facts[index].get("useRef"))
        return use.get("executionContext") if use else None

    ordering_edges: dict[int, set[int]] = collections.defaultdict(set)
    ordering_kinds: dict[tuple[int, int], set[str]] = collections.defaultdict(set)
    for local_id, row in domains["orderingClaims"].items():
        first, second = row.get("fromFactIndex"), row.get("toFactIndex")
        first_context, second_context = fact_context(first), fact_context(second)
        if first_context and second_context and first_context != second_context:
            _error(errors, "ORDERING_CONTEXT", {"from": first_context, "to": second_context}, local_id)
        if _strict_int(first) and _strict_int(second):
            ordering_kinds[(first, second)].add(row.get("relation"))
            if row.get("relation") == "SEQUENCE":
                ordering_edges[first].add(second)
    for pair, relations in ordering_kinds.items():
        if "SEQUENCE" in relations and "BRANCH_ALTERNATIVE" in relations:
            _error(errors, "ORDERING_FALSE_CYCLE", pair, "ordering")
    marks: dict[int, int] = {}

    def visit(node: int) -> None:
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

    for reading_ref, result_row in actual_results.items():
        roles = result_row.get("observations", {}) if isinstance(result_row, dict) else {}
        if result_row.get("disposition") in {"MODELED_SPECIFIC", "GENERIC_SUPPORTED"} and not _list(result_row.get("factIndices")):
            _error(errors, "SUPPORTED_READING_ITEM_WITHOUT_FACT", reading_ref, reading_ref)
        specific = False
        for role in ROLES:
            for index, _observation in enumerate(_list(roles.get(role)) if isinstance(roles, dict) else []):
                pointer = _pointer("readingItemResults", reading_ref, "observations", role, index)
                target = resolved.get(pointer)
                if target and result_row.get("disposition") == "EXCLUDED" and target[0] in {"OBJECT", "ATTRIBUTE"}:
                    _error(errors, "EXCLUDED_ACTIVE_DEFINITION", pointer, reading_ref)
                if target and result_row.get("disposition") == "MODELED_SPECIFIC" and role in {"CURRENT", "SOURCE"} and target[0] == "UNRESOLVED":
                    _error(errors, "MODELED_SPECIFIC_ROLE_GAP", pointer, reading_ref)
                if target and target[0] == "OBJECT":
                    ref = target[1]
                    definition = object_definition_for(ref)
                    general = bool(definition and definition.get("modelingKind") == "GENERAL")
                    if role in {"CURRENT", "SOURCE"} and result_row.get("disposition") == "MODELED_SPECIFIC" and general:
                        _error(errors, "MODELED_SPECIFIC_GENERAL", pointer, reading_ref)
                    if not general:
                        specific = True
        if any(reading_ref in _list(row.get("readingItemRefs")) for category in ONTOLOGY_CATEGORIES for row in domains[category].values()):
            if result_row.get("disposition") == "EXCLUDED":
                _error(errors, "EXCLUDED_ACTIVE_DEFINITION", reading_ref, reading_ref)
            specific = True
        if result_row.get("disposition") == "MODELED_SPECIFIC" and not specific:
            _error(errors, "MODELED_SPECIFIC_MISSING", reading_ref, reading_ref)
        if state["readings"][reading_ref].get("kind") == "SOURCE_SELECTION" and result_row.get("disposition") == "MODELED_SPECIFIC":
            current = _list(roles.get("CURRENT"))
            source = _list(roles.get("SOURCE"))
            if not current or not source:
                _error(errors, "SOURCE_SELECTION_ROLES", reading_ref, reading_ref)
            for role, values in (("CURRENT", current), ("SOURCE", source)):
                if not any(
                    target
                    and target[0] == "OBJECT"
                    and not bool(object_definition_for(target[1]) and object_definition_for(target[1]).get("modelingKind") == "GENERAL")
                    for target in (
                        resolved.get(_pointer("readingItemResults", reading_ref, "observations", role, index))
                        for index, _observation in enumerate(values)
                    )
                ):
                    _error(errors, "SOURCE_SELECTION_ROLE_GAP", role, reading_ref)
            covered = {index for ref, index, _link in source_links if ref == reading_ref and isinstance(_link, dict) and _strict_int(_link.get("sourceIndex"))}
            for index, _observation in enumerate(source):
                target = resolved.get(_pointer("readingItemResults", reading_ref, "observations", "SOURCE", index))
                if target and target[0] == "OBJECT" and index not in covered:
                    _error(errors, "SOURCE_SELECTION_UNCOVERED", index, reading_ref)

    if errors:
        return {"valid": False, "errors": errors, "projection": None}
    return {"valid": True, "errors": [], "projection": _projection(state, result, resolved, definition_data, relation_endpoints)}


def _projection(state: dict, result: dict, resolved: dict[str, tuple[str, dict | None, dict | None]], definition_data: dict[str, dict], relation_endpoints: list[dict]) -> dict:
    task_ref = state["taskRef"]
    targets: dict[str, dict] = {}
    reading_index: dict[str, dict] = {}
    grouped: dict[str, list[dict]] = collections.defaultdict(list)
    origins: list[dict] = []
    for reading_ref in state["readingRefs"]:
        roles = result["readingItemResults"][reading_ref]["observations"]
        item = {
            "currentObservationRefs": [], "sourceObservationRefs": [],
            "otherObservationRefs": [], "unknownObservationRefs": [],
            "definitionRefs": [], "relationRefs": [],
        }
        for role in ROLES:
            for index, observation in enumerate(roles[role]):
                pointer = _pointer("readingItemResults", reading_ref, "observations", role, index)
                obs_ref = {"readingItemRef": reading_ref, "role": role, "index": index}
                resolution, target_ref, terminal = resolved[pointer]
                targets[pointer] = {"observationRef": obs_ref, "resolution": resolution, "targetRef": target_ref, "terminalObservationRef": terminal}
                item[{"CURRENT": "currentObservationRefs", "SOURCE": "sourceObservationRefs", "OTHER": "otherObservationRefs", "UNKNOWN": "unknownObservationRefs"}[role]].append(obs_ref)
                if target_ref is not None:
                    item["definitionRefs"].append(target_ref)
                    if resolution == "OBJECT":
                        grouped[_compact(target_ref, sort_keys=True)].append(obs_ref)
                if observation.get("decision") == "DEFINE_OBJECT":
                    origins.append({"definitionRef": target_ref, "ownerRef": _typed(task_ref, "readingItemResults", reading_ref), "jsonPointer": pointer + "/definition"})
        for index, _link in enumerate(result["readingItemResults"][reading_ref].get("sourceLinks", [])):
            relation_ref = {"kind": "SOURCE_LINK", "readingItemRef": reading_ref, "index": index}
            item["relationRefs"].append(relation_ref)
            origins.append({"definitionRef": _typed(task_ref, "relations", _pointer("readingItemResults", reading_ref, "sourceLinks", index)), "ownerRef": _typed(task_ref, "readingItemResults", reading_ref), "jsonPointer": _pointer("readingItemResults", reading_ref, "sourceLinks", index)})
        reading_index[reading_ref] = item
    for category in ONTOLOGY_CATEGORIES:
        for index, row in enumerate(result["ontology"][category]):
            reference = _typed(task_ref, category, row["localId"])
            origins.append({"definitionRef": reference, "ownerRef": reference, "jsonPointer": _pointer("ontology", category, index)})
            for reading_ref in _list(row.get("readingItemRefs")):
                if category != "relations":
                    reading_index[reading_ref]["definitionRefs"].append(reference)
                else:
                    reading_index[reading_ref]["relationRefs"].append({"kind": "GLOBAL", "localId": row["localId"]})
    object_index = []
    for values in grouped.values():
        object_index.append({"objectRef": targets[_pointer("readingItemResults", values[0]["readingItemRef"], "observations", values[0]["role"], values[0]["index"])]["targetRef"], "observationRefs": values})
    object_index.sort(key=lambda row: _compact(row["objectRef"], sort_keys=True))
    fact_origins = []
    for index, fact in enumerate(result["facts"]):
        use = state["uses"][fact["useRef"]]
        fact_origins.append({"index": index, "factRef": _typed(task_ref, "facts", _pointer("facts", index)), "jsonPointer": _pointer("facts", index), "useRef": fact["useRef"], "selectionRef": {"useRef": fact["useRef"], "materialRef": use["materialRef"]}})
    return {
        "formatVersion": PROJECTION_VERSION,
        "responseFingerprint": hashlib.sha256(_compact(result, sort_keys=True).encode("utf-8")).hexdigest(),
        "projectionPolicyDigest": POLICY_DIGEST,
        "observationTargets": targets,
        "readingItemIndex": reading_index,
        "objectObservationIndex": object_index,
        "resolvedRelationEndpoints": sorted(relation_endpoints, key=lambda row: _compact(row["relationRef"], sort_keys=True)),
        "definitionOrigins": sorted(origins, key=lambda row: (row["jsonPointer"], _compact(row["definitionRef"], sort_keys=True))),
        "factOrigins": fact_origins,
    }


def validate_result(packet: dict, response: Any, schema: dict | None = None, prior_results: Any = None) -> dict:
    try:
        return _validate_result(packet, response, schema, prior_results)
    except (AttributeError, KeyError, TypeError, ValueError) as exc:
        return {"valid": False, "errors": [{"code": "VALIDATOR_EXCEPTION", "detail": str(exc)}], "projection": None}


def _original_ids(packet: dict, domain: str) -> list[str]:
    if domain == "materialRefs":
        return [row["materialRef"] for row in packet["sourceUnits"]]
    if domain == "useRefs":
        return [row["useRef"] for row in packet["uses"]]
    if domain == "executionContexts":
        return list(dict.fromkeys(row["executionContext"] for row in packet["uses"]))
    if domain == "readingItemRefs":
        return [row["readingItemRef"] for row in packet["readingItems"]]
    raise ValueError("unknown pair map domain")


def _next(prefix: str, counters: dict[str, int]) -> str:
    counters[prefix] = counters.get(prefix, 0) + 1
    return prefix + str(counters[prefix])


def _compose_pair(task_ref: str, originals: dict[str, dict], priors: dict[str, dict], validations: dict[str, dict]) -> dict:
    if not isinstance(task_ref, str) or not task_ref:
        raise ValueError("pair taskRef must be nonempty")
    counters: dict[str, int] = {}
    bodies: list[dict] = []
    source_units: list[dict] = []
    uses: list[dict] = []
    readings: list[dict] = []
    links: list[dict] = []
    gaps: list[dict] = []
    body_map_by_content: dict[tuple[str, str], str] = {}
    task_sides: dict[str, dict] = {}
    for side in ("LEFT", "RIGHT"):
        packet = originals[side]
        state = _input_state(packet, allow_pair=False)
        if state["taskRef"] != priors[side]["taskRef"]:
            raise ValueError(side + " input/prior task identity differs")
        entry_ids = list(dict.fromkeys(list(packet["task"].get("entryRefs", [])) + [row.get("entryRef") for rows in (packet["sourceUnits"], packet["uses"], packet["readingItems"]) for row in rows if isinstance(row.get("entryRef"), str)]))
        if not entry_ids:
            raise ValueError(side + " packet has no entry refs")
        entry_map = {value: _next("E", counters) for value in entry_ids}
        material_map = {value: _next("M", counters) for value in _original_ids(packet, "materialRefs")}
        use_map = {value: _next("U", counters) for value in _original_ids(packet, "useRefs")}
        context_map = {value: _next("X", counters) for value in _original_ids(packet, "executionContexts")}
        reading_map = {value: _next("I", counters) for value in _original_ids(packet, "readingItemRefs")}
        link_map = {row.get("linkRef"): _next("K", counters) for row in packet.get("contextLinks", []) if isinstance(row, dict) and isinstance(row.get("linkRef"), str)}
        body_map: dict[str, str] = {}
        for row in packet["bodies"]:
            if not isinstance(row.get("exactText"), str) or not isinstance(row.get("language"), str):
                raise ValueError(side + " body lacks exact text/language")
            key = (row["exactText"], row["language"])
            target = body_map_by_content.get(key)
            if target is None:
                target = _next("B", counters)
                body_map_by_content[key] = target
                bodies.append({"bodyRef": target, "exactText": row["exactText"], "language": row["language"]})
            body_map[row["bodyRef"]] = target
        for row in packet["sourceUnits"]:
            copy_row = copy.deepcopy(row)
            copy_row["materialRef"] = material_map[row["materialRef"]]
            if row.get("entryRef") in entry_map:
                copy_row["entryRef"] = entry_map[row["entryRef"]]
            copy_row["bodyRef"] = None if row.get("bodyRef") is None else body_map[row["bodyRef"]]
            source_units.append(copy_row)
        for row in packet["uses"]:
            copy_row = copy.deepcopy(row)
            copy_row["useRef"] = use_map[row["useRef"]]
            copy_row["materialRef"] = material_map[row["materialRef"]]
            copy_row["executionContext"] = context_map[row["executionContext"]]
            if row.get("entryRef") in entry_map:
                copy_row["entryRef"] = entry_map[row["entryRef"]]
            uses.append(copy_row)
        for row in packet["readingItems"]:
            copy_row = copy.deepcopy(row)
            copy_row["readingItemRef"] = reading_map[row["readingItemRef"]]
            copy_row["useRefs"] = [use_map[value] for value in row.get("useRefs", [])]
            parent = row.get("parentReadingItemRef")
            copy_row["parentReadingItemRef"] = None if parent is None else reading_map[parent]
            if row.get("entryRef") in entry_map:
                copy_row["entryRef"] = entry_map[row["entryRef"]]
            copy_row["contextLinkRefs"] = [link_map.get(value, value) for value in row.get("contextLinkRefs", [])]
            copy_row["recordedConditions"] = [dict(condition, useRef=use_map.get(condition.get("useRef"), condition.get("useRef"))) if isinstance(condition, dict) else copy.deepcopy(condition) for condition in row.get("recordedConditions", [])]
            readings.append(copy_row)
        for row in packet.get("contextLinks", []):
            if not isinstance(row, dict):
                continue
            copy_row = copy.deepcopy(row)
            if row.get("linkRef") in link_map:
                copy_row["linkRef"] = link_map[row["linkRef"]]
            for field in ("fromUseRef", "toUseRef"):
                if row.get(field) in use_map:
                    copy_row[field] = use_map[row[field]]
            copy_row["candidateUseRefs"] = [use_map.get(value, value) for value in row.get("candidateUseRefs", [])]
            copy_row["supportMaterialRefs"] = [material_map.get(value, value) for value in row.get("supportMaterialRefs", [])]
            links.append(copy_row)
        current_map = {**material_map, **use_map, **context_map, **reading_map, **link_map}
        for row in packet.get("technicalGaps", []):
            copy_row = copy.deepcopy(row)
            if isinstance(copy_row, dict) and isinstance(copy_row.get("subjectRefs"), list):
                copy_row["subjectRefs"] = [current_map.get(value, value) for value in copy_row["subjectRefs"]]
            gaps.append(copy_row)
        task_sides[side] = {
            "taskRef": state["taskRef"],
            "entryRefs": [entry_map[value] for value in packet["task"].get("entryRefs", [])],
            "inputRefMap": {domain: [{"from": value, "to": ({"materialRefs": material_map, "useRefs": use_map, "executionContexts": context_map, "readingItemRefs": reading_map}[domain])[value]} for value in _original_ids(packet, domain)] for domain in PAIR_MAP_DOMAINS},
        }
    return {
        "schemaVersion": INPUT_VERSION,
        "task": {"taskRef": task_ref, "taskKind": "ENTRY_PAIR", "entryRefs": task_sides["LEFT"]["entryRefs"] + task_sides["RIGHT"]["entryRefs"], "taskSides": task_sides},
        "bodies": bodies, "sourceUnits": source_units, "uses": uses, "readingItems": readings,
        "contextLinks": links, "technicalGaps": gaps,
        "firstRoundResults": [{"side": "left", "response": copy.deepcopy(priors["LEFT"]), "validation": copy.deepcopy(validations["LEFT"])}, {"side": "right", "response": copy.deepcopy(priors["RIGHT"]), "validation": copy.deepcopy(validations["RIGHT"])}],
        "priorReferenceCatalog": _prior_catalog(priors),
    }


def _pair_binding_key(task_ref: Any, inputs: dict, schemas: dict) -> str:
    return hashlib.sha256(_compact({"taskRef": task_ref, "priorInputs": inputs, "priorSchemas": schemas}, sort_keys=True).encode("utf-8")).hexdigest()


def _raw_digest(value: Any) -> str:
    return hashlib.sha256(_compact(value, sort_keys=True).encode("utf-8")).hexdigest()


def assemble_pair(taskRef: str, leftSnapshot: dict, rightSnapshot: dict) -> tuple[dict, dict]:
    snapshots = {"LEFT": leftSnapshot, "RIGHT": rightSnapshot}
    originals: dict[str, dict] = {}
    schemas: dict[str, dict] = {}
    priors: dict[str, dict] = {}
    validations: dict[str, dict] = {}
    for side, snapshot in snapshots.items():
        if not isinstance(snapshot, dict) or set(snapshot) != {"packet", "schema", "response", "validation"}:
            raise ValueError(side + " snapshot must contain exactly packet/schema/response/validation")
        state = _input_state(snapshot["packet"], allow_pair=False)
        schema = snapshot["schema"]
        if not isinstance(schema, dict) or schema.get("$id") != SCHEMA_ID:
            raise ValueError(side + " snapshot has no response-v5 Schema")
        response = _complete_v5_response(snapshot["response"], side)
        if response["taskRef"] != state["taskRef"]:
            raise ValueError(side + " snapshot task identities differ")
        verdict = validate_result(snapshot["packet"], response, schema)
        if not verdict.get("valid"):
            raise ValueError(side + " snapshot response does not revalidate")
        originals[side] = copy.deepcopy(snapshot["packet"])
        schemas[side] = copy.deepcopy(schema)
        priors[side] = copy.deepcopy(response)
        validations[side] = _pair_validation(snapshot["validation"])
    packet = _compose_pair(taskRef, originals, priors, validations)
    private = {"priorInputs": originals, "priorSchemas": schemas}
    PAIR_RAW_BINDINGS[_pair_binding_key(taskRef, originals, schemas)] = _raw_digest(packet["firstRoundResults"])
    return packet, private


def _pair_dispatch_ready(packet: dict, schema: dict, prior_inputs: Any, prior_schemas: Any) -> bool:
    try:
        if not isinstance(prior_inputs, dict) or set(prior_inputs) != {"LEFT", "RIGHT"}:
            return False
        if not isinstance(prior_schemas, dict) or set(prior_schemas) != {"LEFT", "RIGHT"}:
            return False
        priors = _strict_priors(packet.get("firstRoundResults"))
        validations = {"LEFT": _pair_validation(packet["firstRoundResults"][0]["validation"]), "RIGHT": _pair_validation(packet["firstRoundResults"][1]["validation"])}
        originals = {side: _input_state(prior_inputs[side], allow_pair=False) and prior_inputs[side] for side in ("LEFT", "RIGHT")}
        task_ref = packet.get("task", {}).get("taskRef")
        key = _pair_binding_key(task_ref, prior_inputs, prior_schemas)
        if PAIR_RAW_BINDINGS.get(key) != _raw_digest(packet.get("firstRoundResults")):
            return False
        if packet != _compose_pair(task_ref, originals, priors, validations):
            return False
        if not isinstance(schema, dict) or schema.get("$id") != SCHEMA_ID:
            return False
        for side in ("LEFT", "RIGHT"):
            original_schema = prior_schemas[side]
            if not isinstance(original_schema, dict) or original_schema.get("$id") != SCHEMA_ID:
                return False
            if not validate_result(prior_inputs[side], priors[side], original_schema).get("valid"):
                return False
        return True
    except (AttributeError, KeyError, TypeError, ValueError):
        return False


def build_request(packet: dict, schema: dict, instructions: str, prior_inputs: dict | None = None, prior_schemas: dict | None = None) -> dict:
    if not isinstance(instructions, str) or not instructions:
        raise ValueError("instructions must be nonempty exact prompt text")
    missing = [item.get("readingItemRef") for item in packet.get("readingItems", []) if not isinstance(item, dict) or item.get("preparationStatus") != "READY"]
    request_text = instructions + "\n\n" + _compact(packet)
    request_bytes = len(request_text.encode("utf-8"))
    schema_bytes = len(_compact(schema).encode("utf-8"))
    total = request_bytes + schema_bytes
    pair_ready = True
    if isinstance(packet.get("task"), dict) and packet["task"].get("taskKind") == "ENTRY_PAIR":
        pair_ready = _pair_dispatch_ready(packet, schema, prior_inputs, prior_schemas)
    ready = not missing and pair_ready and not _provider_schema_errors(schema) and len(request_text) <= V4.BASE.KNOWN_STDIN_CHARACTER_LIMIT and total <= V4.BASE.DEFAULT_VISIBLE_INPUT_BYTE_LIMIT
    return {"requestText": request_text, "requestBytes": request_bytes, "requestCharacters": len(request_text), "schemaCompactBytes": schema_bytes, "totalInputBytes": total, "ready": ready, "missingReadingItemRefs": missing}


def _prompt_blocks() -> dict[str, str]:
    text = (SOURCE_ROOT / "docs/modules/evidence-ontology/source-first-response-v5-design.md").read_text(encoding="utf-8")
    blocks: dict[str, str] = {}
    for name in ("common.zh.txt", "single-entry.zh.txt", "entry-pair.zh.txt", "output-contract.zh.txt"):
        match = re.search(r"### " + re.escape(name) + r"\n\n```text\n(.*?)\n```", text, re.S)
        if match is None:
            raise ValueError("v5 design is missing prompt block " + name)
        blocks[name] = match.group(1)
    return blocks


def _instructions_for(kind: str) -> str:
    blocks = _prompt_blocks()
    if kind == "SINGLE_ENTRY":
        task_block = "single-entry.zh.txt"
    elif kind == "ENTRY_PAIR":
        task_block = "entry-pair.zh.txt"
    else:
        raise ValueError("unknown response-v5 task kind " + repr(kind))
    return "\n\n".join((blocks["common.zh.txt"], blocks[task_block], blocks["output-contract.zh.txt"]))
