"""Private source-owned-facts wire overlay.

This module deliberately owns only the new response wire and its mechanical
validation view.  Source selection, V5 semantics, and pair construction stay
in the frozen distinction-flow/V5 adapters.
"""

from __future__ import annotations

import copy
import hashlib
import importlib.util
import json
from pathlib import Path
from typing import Any


HERE = Path(__file__).resolve().parent
SOURCE_ROOT = HERE.parents[1]
FLOW_PATH = SOURCE_ROOT / ".workspace/source-distinction-flow-20261017/flow_adapter.py"
SCHEMA_ID = "urn:sourceanalysis:ontology-response-owned-facts-experiment-v1"
SAVE_NAME = "source-owned-facts-saved.json"
GAP_KINDS = ("STATIC_GAP", "SEMANTIC_AMBIGUITY", "RUNTIME_VALUE", "EXECUTION_OUTCOME")
_OLD_FACT_DESCRIPTION = "实际facts数组的0起算下标；必须已写出该事实，不得使用材料、用途或阅读项编号的数字。"
_REPLACED_FACT_DESCRIPTION = "本任务0起算证据下标：sourceFacts为固定前缀，additionalFacts为追加尾；仅引用实际支持本断言的项。"
_ADDED_FACT_DESCRIPTION = "索引采用本任务0起算证据序列：sourceFacts为固定前缀，additionalFacts为追加尾；仅引用实际支持本断言的项。"
_OLD_DECISION_DESCRIPTION = "支持本次建模决定的实际facts数组下标；只能引用已写出的facts位置。"
_NEW_DECISION_DESCRIPTION = "支持本次建模决定的合成证据下标：sourceFacts固定前缀＋additionalFacts追加尾；仅选实际支持该决定的项。"


def _fact_descriptions(value: Any, restore: bool = False) -> None:
    if isinstance(value, dict):
        props = value.get("properties", {})
        if isinstance(props, dict):
            for name, definition in props.items():
                if not isinstance(definition, dict) or not (name == "factIndices" or name.endswith("FactIndices") or name in {"fromFactIndex", "toFactIndex"}):
                    continue
                previous = definition.get("description")
                if restore:
                    if previous == _ADDED_FACT_DESCRIPTION:
                        definition.pop("description", None)
                    elif previous == _REPLACED_FACT_DESCRIPTION:
                        definition["description"] = _OLD_FACT_DESCRIPTION
                    elif previous == _NEW_DECISION_DESCRIPTION:
                        definition["description"] = _OLD_DECISION_DESCRIPTION
                elif previous is None:
                    definition["description"] = _ADDED_FACT_DESCRIPTION
                elif previous == _OLD_FACT_DESCRIPTION:
                    definition["description"] = _REPLACED_FACT_DESCRIPTION
                elif previous == _OLD_DECISION_DESCRIPTION:
                    definition["description"] = _NEW_DECISION_DESCRIPTION
                elif previous in {_ADDED_FACT_DESCRIPTION, _REPLACED_FACT_DESCRIPTION, _NEW_DECISION_DESCRIPTION}:
                    continue
                else:
                    raise ValueError("unsupported legacy fact-index description; review before dispatch")
        for child in value.values():
            _fact_descriptions(child, restore)
    elif isinstance(value, list):
        for child in value:
            _fact_descriptions(child, restore)


def _load_flow():
    specification = importlib.util.spec_from_file_location("source_owned_facts_frozen_flow", FLOW_PATH)
    if specification is None or specification.loader is None:
        raise RuntimeError("frozen source distinction flow adapter is unavailable")
    module = importlib.util.module_from_spec(specification)
    specification.loader.exec_module(module)
    return module


FLOW = _load_flow()


def _compact(value: Any) -> str:
    return json.dumps(value, ensure_ascii=False, sort_keys=True, separators=(",", ":"))


def _digest(value: Any) -> str:
    return "sha256:" + hashlib.sha256(_compact(value).encode("utf-8")).hexdigest()


def _raw_digest(raw: str) -> str:
    return "sha256:" + hashlib.sha256(raw.encode("utf-8")).hexdigest()


def _error(code: str, detail: Any) -> dict:
    return {"code": code, "detail": detail}


def _receipt(code: str, detail: Any) -> dict:
    return {
        "valid": False,
        "errors": [_error(code, detail)],
        "projection": None,
        "semanticAdmissionReady": False,
        "factAddressMap": [],
    }


def _rows(rows: Any, key: str) -> dict[str, dict]:
    if not isinstance(rows, list):
        return {}
    return {
        row[key]: row
        for row in rows
        if isinstance(row, dict) and isinstance(row.get(key), str) and row[key]
    }


def _computed_source_facts(packet: dict) -> list[dict]:
    units = _rows(packet.get("sourceUnits"), "materialRef")
    bodies = _rows(packet.get("bodies"), "bodyRef")
    answer: list[dict] = []
    for use in packet.get("uses", []) if isinstance(packet.get("uses"), list) else []:
        if not isinstance(use, dict) or not isinstance(use.get("useRef"), str) or not use["useRef"]:
            continue
        unit = units.get(use.get("materialRef"))
        body_ref = unit.get("bodyRef") if isinstance(unit, dict) else None
        body = bodies.get(body_ref)
        if not isinstance(body_ref, str) or not isinstance(body, dict) or not isinstance(body.get("exactText"), str) or not body["exactText"]:
            continue
        answer.append({"index": len(answer), "useRef": use["useRef"], "bodyRef": body_ref})
    return answer


def _expected_scopes(packet: dict, facts: list[dict]) -> list[dict]:
    organized = FLOW.organize(packet)
    by_use = {row["useRef"]: row["index"] for row in facts}
    scopes = organized.get("sourceDistinctionScopes", [])
    if not isinstance(scopes, list):
        raise ValueError("frozen organizer did not produce scopes")
    answer: list[dict] = []
    for scope in scopes:
        if not isinstance(scope, dict):
            raise ValueError("frozen organizer produced malformed scope")
        row = copy.deepcopy(scope)
        uses = row.get("useRefs") if isinstance(row.get("useRefs"), list) else []
        row["supportFactIndices"] = [by_use[use_ref] for use_ref in uses if use_ref in by_use]
        answer.append(row)
    return answer


def _same_existing_scopes(existing: Any, expected: list[dict]) -> bool:
    if not isinstance(existing, list) or len(existing) != len(expected):
        return False
    for actual, calculated in zip(existing, expected):
        if not isinstance(actual, dict):
            return False
        if actual.get("supportFactIndices") != calculated.get("supportFactIndices"):
            return False
        without_support = {key: value for key, value in actual.items() if key != "supportFactIndices"}
        expected_without_support = {key: value for key, value in calculated.items() if key != "supportFactIndices"}
        if without_support != expected_without_support:
            return False
    return True


def prepare(packet: dict) -> dict:
    """Add and verify the deterministic, program-owned source directory."""
    if not isinstance(packet, dict):
        raise ValueError("prepared source packet must be an object")
    facts = _computed_source_facts(packet)
    if "sourceFacts" in packet and packet.get("sourceFacts") != facts:
        raise ValueError("SOURCE_FACT_DIRECTORY_DRIFT")
    scopes = _expected_scopes(packet, facts)
    if "sourceDistinctionScopes" in packet:
        existing = packet.get("sourceDistinctionScopes")
        first_migration = "sourceFacts" not in packet and isinstance(existing, list) and all(isinstance(row, dict) and "supportFactIndices" not in row for row in existing)
        expected_old = [{key: value for key, value in row.items() if key != "supportFactIndices"} for row in scopes]
        if (first_migration and existing != expected_old) or (not first_migration and not _same_existing_scopes(existing, scopes)):
            raise ValueError("SOURCE_FACT_SCOPE_SUPPORT_DRIFT")
    answer = copy.deepcopy(packet)
    answer["sourceFacts"] = facts
    answer["sourceDistinctionScopes"] = scopes
    return answer


def _root(schema: dict) -> dict:
    return FLOW.V5._schema_root(schema)


def _typed_gap_schema() -> dict:
    return {
        "type": "object",
        "additionalProperties": False,
        "properties": {
            "kind": {"type": "string", "enum": list(GAP_KINDS)},
            "detail": {"type": "string", "minLength": 1},
        },
        "required": ["kind", "detail"],
    }


def make_schema(scoped_schema: dict, packet: dict) -> dict:
    """Mechanically derive the owned-facts Schema from the frozen scoped one."""
    prepare(packet)
    if not isinstance(scoped_schema, dict) or scoped_schema.get("$id") != FLOW.SCOPED_ID:
        raise ValueError("expected frozen scoped Schema")
    answer = copy.deepcopy(scoped_schema)
    root = _root(answer)
    properties = root.get("properties")
    if not isinstance(properties, dict) or "facts" not in properties:
        raise ValueError("scoped Schema lacks facts")
    properties["additionalFacts"] = properties.pop("facts")
    required = root.get("required")
    if not isinstance(required, list):
        raise ValueError("scoped Schema lacks required root fields")
    root["required"] = ["additionalFacts" if field == "facts" else field for field in required]
    defs = answer.get("$defs")
    if not isinstance(defs, dict):
        raise ValueError("scoped Schema lacks definitions")
    for name in ("v5ReadingItemResult", "v5SourceReadingItemResult"):
        definition = defs.get(name)
        props = definition.get("properties") if isinstance(definition, dict) else None
        if not isinstance(props, dict) or "gaps" not in props:
            raise ValueError("scoped Schema lacks " + name + " gaps")
        props["gaps"] = {"type": "array", "items": _typed_gap_schema()}
    unknown = defs.get("unknown")
    unknown_props = unknown.get("properties") if isinstance(unknown, dict) else None
    unknown_required = unknown.get("required") if isinstance(unknown, dict) else None
    if not isinstance(unknown_props, dict) or not isinstance(unknown_required, list):
        raise ValueError("scoped Schema lacks unknown definition")
    unknown_props["kind"] = {"type": "string", "enum": list(GAP_KINDS)}
    unknown["required"] = list(unknown_required) + ["kind"]
    _fact_descriptions(answer)
    answer["$id"] = SCHEMA_ID
    return answer


def legacy_schema(schema: dict) -> dict:
    """Recover exactly the scoped Schema, without tagging the provider Schema."""
    if not isinstance(schema, dict) or schema.get("$id") != SCHEMA_ID:
        raise ValueError("expected source-owned-facts Schema")
    answer = copy.deepcopy(schema)
    root = _root(answer)
    properties = root.get("properties")
    if not isinstance(properties, dict) or "additionalFacts" not in properties:
        raise ValueError("owned Schema lacks additionalFacts")
    properties["facts"] = properties.pop("additionalFacts")
    root["required"] = ["facts" if field == "additionalFacts" else field for field in root.get("required", [])]
    defs = answer.get("$defs")
    if not isinstance(defs, dict):
        raise ValueError("owned Schema lacks definitions")
    for name in ("v5ReadingItemResult", "v5SourceReadingItemResult"):
        props = defs.get(name, {}).get("properties") if isinstance(defs.get(name), dict) else None
        if not isinstance(props, dict) or "gaps" not in props:
            raise ValueError("owned Schema lacks " + name + " gaps")
        props["gaps"] = {"type": "array", "items": {"type": "string", "minLength": 1}}
    unknown = defs.get("unknown")
    if not isinstance(unknown, dict) or not isinstance(unknown.get("properties"), dict):
        raise ValueError("owned Schema lacks unknown definition")
    unknown["properties"].pop("kind", None)
    unknown["required"] = [field for field in unknown.get("required", []) if field != "kind"]
    _fact_descriptions(answer, restore=True)
    answer["$id"] = FLOW.SCOPED_ID
    return answer


def _source_fact_records(packet: dict) -> list[dict]:
    prepared = prepare(packet)
    bodies = _rows(prepared.get("bodies"), "bodyRef")
    records: list[dict] = []
    for row in prepared["sourceFacts"]:
        body = bodies.get(row["bodyRef"])
        text = body.get("exactText") if isinstance(body, dict) else None
        if not isinstance(text, str) or not text:
            raise ValueError("SOURCE_FACT_BODY_DRIFT")
        records.append({
            "useRef": row["useRef"],
            "quote": text,
            "context": None,
            "observation": "Program-owned source text supplied for this use; it does not itself establish business semantics.",
            "limitations": ["PROGRAM_SOURCE_FACT", "BUSINESS_SEMANTICS_NOT_AUTOMATICALLY_ESTABLISHED"],
        })
    return records


def _legacy_response(response: dict, prefix_facts: list[dict]) -> dict:
    if not isinstance(response, dict):
        raise ValueError("owned response must be an object")
    answer = copy.deepcopy(response)
    additional = answer.pop("additionalFacts", None)
    if not isinstance(additional, list):
        raise ValueError("owned response lacks additionalFacts")
    answer["facts"] = copy.deepcopy(prefix_facts) + additional
    results = answer.get("readingItemResults")
    if isinstance(results, dict):
        for result in results.values():
            if not isinstance(result, dict) or not isinstance(result.get("gaps"), list):
                continue
            converted = []
            for gap in result["gaps"]:
                if not isinstance(gap, dict) or not isinstance(gap.get("detail"), str):
                    raise ValueError("typed reading gap is malformed")
                converted.append(gap["detail"])
            result["gaps"] = converted
    unknowns = answer.get("unknowns")
    if isinstance(unknowns, list):
        for unknown in unknowns:
            if isinstance(unknown, dict):
                unknown.pop("kind", None)
    return answer


def validation_view(packet: dict, response: dict) -> dict:
    """Build the explicitly derived old-wire validation view; never mutate raw."""
    return _legacy_response(response, _source_fact_records(packet))


def fact_address_map(packet: dict, response: dict) -> list[dict]:
    prepared = prepare(packet)
    additional = response.get("additionalFacts") if isinstance(response, dict) else None
    if not isinstance(additional, list):
        return []
    prefix = len(prepared["sourceFacts"])
    answer = []
    for index in range(prefix + len(additional)):
        if index < prefix:
            owner, pointer = "INPUT", "/sourceFacts/" + str(index)
        else:
            owner, pointer = "RESPONSE", "/additionalFacts/" + str(index - prefix)
        answer.append({
            "index": index,
            "owner": owner,
            "jsonPointer": pointer,
            "validationViewPointer": "/facts/" + str(index),
        })
    return answer


def _prepared_exact(packet: dict) -> tuple[dict | None, list[dict]]:
    try:
        prepared = prepare(packet)
    except (AttributeError, KeyError, TypeError, ValueError) as exc:
        return None, [_error("SOURCE_FACT_DIRECTORY", str(exc))]
    if packet != prepared:
        return None, [_error("PREPARED_SOURCE_REQUIRED", "packet must retain the recomputed sourceFacts and scope support")]
    return prepared, []


def _typed_gap_errors(response: dict) -> list[dict]:
    errors: list[dict] = []
    results = response.get("readingItemResults") if isinstance(response, dict) else None
    if not isinstance(results, dict):
        return errors
    for reading_ref, result in results.items():
        if not isinstance(result, dict) or result.get("disposition") != "UNRESOLVED":
            continue
        gaps = result.get("gaps")
        kinds = {
            gap.get("kind") for gap in gaps
            if isinstance(gap, dict) and isinstance(gap.get("kind"), str)
        } if isinstance(gaps, list) else set()
        if not kinds.intersection({"STATIC_GAP", "SEMANTIC_AMBIGUITY"}):
            errors.append(_error("UNRESOLVED_REQUIRES_STATIC_OR_SEMANTIC_GAP", reading_ref))
    return errors


def _immutable_prior_fact_errors(packet: dict, response: dict) -> list[dict]:
    task = packet.get("task") if isinstance(packet, dict) else None
    if not isinstance(task, dict) or task.get("taskKind") != "ENTRY_PAIR" or not isinstance(response, dict):
        return []
    banks = packet.get("priorSourceFacts")
    if not isinstance(banks, dict):
        return []
    task_sides = task.get("taskSides") if isinstance(task.get("taskSides"), dict) else {}
    prefixes = {
        side: len(banks.get(side, [])) if isinstance(banks.get(side), list) else 0
        for side in ("LEFT", "RIGHT")
    }
    task_to_side = {
        side_data.get("taskRef"): side
        for side, side_data in task_sides.items()
        if side in prefixes and isinstance(side_data, dict) and isinstance(side_data.get("taskRef"), str)
    }
    errors: list[dict] = []
    for index, amendment in enumerate(response.get("amendments", []) if isinstance(response.get("amendments"), list) else []):
        target = amendment.get("targetTaskScopedRef") if isinstance(amendment, dict) else None
        if not isinstance(target, dict) or target.get("category") != "facts":
            continue
        side = task_to_side.get(target.get("taskRef"))
        local_id = target.get("localId")
        if side is None or not isinstance(local_id, str) or not local_id.startswith("/facts/"):
            continue
        try:
            fact_index = int(local_id[len("/facts/"):])
        except ValueError:
            continue
        if str(fact_index) == local_id[len("/facts/"):] and 0 <= fact_index < prefixes[side]:
            errors.append(_error("PROGRAM_SOURCE_FACT_IMMUTABLE", {"amendment": index, "side": side, "target": target}))
    return errors


def validate(packet: dict, response: Any, schema: dict | None = None, prior_results: Any = None) -> dict:
    """Strictly validate the new wire, then delegate all old semantics to flow."""
    prepared, input_errors = _prepared_exact(packet)
    if input_errors:
        return {"valid": False, "errors": input_errors, "projection": None, "semanticAdmissionReady": False, "factAddressMap": []}
    if not isinstance(schema, dict) or schema.get("$id") != SCHEMA_ID:
        return _receipt("SCHEMA", "expected source-owned-facts Schema")
    if not isinstance(response, dict):
        return _receipt("SCHEMA", "response must be a JSON object")
    try:
        checked_packet = validation_packet(prepared)
        prior_addresses = prior_fact_address_map(prepared)
    except (AttributeError, KeyError, TypeError, ValueError) as exc:
        return _receipt("PRIOR_SOURCE_FACT_DRIFT", str(exc))
    schema_errors = list(FLOW.V5.V4.BASE._ajv_validate(schema, response))
    typed_errors = _typed_gap_errors(response)
    immutable_errors = _immutable_prior_fact_errors(prepared, response)
    mapping = fact_address_map(prepared, response)
    if schema_errors or typed_errors or immutable_errors:
        return {
            "valid": False,
            "errors": schema_errors + typed_errors + immutable_errors,
            "projection": None,
            "semanticAdmissionReady": False,
            "factAddressMap": mapping,
        }
    try:
        view = validation_view(prepared, response)
        # Pair priors retain the owned raw wire in the real packet.  The
        # frozen validator receives a separate mechanical packet projection,
        # never a rewritten model input or saved response.
        verdict = FLOW.validate(checked_packet, view, legacy_schema(schema), prior_results)
    except (AttributeError, KeyError, TypeError, ValueError) as exc:
        return {
            "valid": False,
            "errors": [_error("VALIDATION_VIEW", str(exc))],
            "projection": None,
            "semanticAdmissionReady": False,
            "factAddressMap": mapping,
        }
    answer = copy.deepcopy(verdict)
    answer["factAddressMap"] = mapping
    answer["priorFactAddressMap"] = prior_addresses
    if isinstance(answer.get("projection"), dict):
        projection = copy.deepcopy(answer["projection"])
        projection["ownership"] = "PROGRAM_DERIVED_VALIDATION_VIEW"
        projection["rawResponseFingerprint"] = _digest(response)
        projection["factAddressMap"] = copy.deepcopy(mapping)
        projection["priorFactAddressMap"] = copy.deepcopy(prior_addresses)
        answer["projection"] = projection
    return answer


def save_reopen(directory: str | Path, packet: dict, response: str | dict, schema: dict | None = None, prior_results: Any = None) -> dict:
    """Save exact new-wire JSON plus its clearly labelled derived view."""
    try:
        raw = response if isinstance(response, str) else _compact(response)
        try:
            parsed = FLOW.V5.parse_response(raw)
            parse_failure = None
        except (TypeError, ValueError) as exc:
            parsed = None
            parse_failure = _receipt("STRICT_RESPONSE_PARSE", str(exc))
    except (TypeError, ValueError) as exc:
        return _receipt("STRICT_RESPONSE_PARSE", str(exc))
    packet_fingerprint, schema_fingerprint, response_fingerprint = _digest(packet), _digest(schema), _raw_digest(raw)
    path = Path(directory) / SAVE_NAME
    try:
        if path.exists():
            stored = FLOW.V5.parse_response(path.read_text(encoding="utf-8"))
            if _digest(stored.get("packet")) != stored.get("packetFingerprint"):
                return _receipt("SAVED_PACKET_DRIFT", "saved packet does not match its fingerprint")
            if _digest(stored.get("schema")) != stored.get("schemaFingerprint"):
                return _receipt("SAVED_SCHEMA_DRIFT", "saved Schema does not match its fingerprint")
            if not isinstance(stored.get("rawResponse"), str) or _raw_digest(stored["rawResponse"]) != stored.get("responseFingerprint"):
                return _receipt("SAVED_RESPONSE_DRIFT", "saved raw response does not match its fingerprint")
            if stored.get("packetFingerprint") != packet_fingerprint:
                return _receipt("SOURCE_PACKET_DRIFT", {"expected": stored.get("packetFingerprint"), "actual": packet_fingerprint})
            if stored.get("schemaFingerprint") != schema_fingerprint:
                return _receipt("SCHEMA_DRIFT", {"expected": stored.get("schemaFingerprint"), "actual": schema_fingerprint})
            if stored.get("responseFingerprint") != response_fingerprint or stored.get("rawResponse") != raw:
                return _receipt("RAW_RESPONSE_DRIFT", "immutable new-wire response bytes differ")
        verdict = parse_failure or validate(packet, parsed, schema, prior_results)
        try:
            derived_view = validation_view(packet, parsed) if parsed is not None else None
        except (AttributeError, KeyError, TypeError, ValueError):
            derived_view = None
        record = {
            "packet": copy.deepcopy(packet),
            "packetFingerprint": packet_fingerprint,
            "schema": copy.deepcopy(schema),
            "schemaFingerprint": schema_fingerprint,
            "rawResponse": raw,
            "responseEncoding": "STRICT_JSON_STRING" if isinstance(response, str) else "STRICT_JSON_FROM_DICT_FIXTURE",
            "responseFingerprint": response_fingerprint,
            "derivedValidationView": derived_view,
            "derivedValidationViewOwnership": "PROGRAM_DERIVED_VALIDATION_VIEW",
            "factAddressMap": copy.deepcopy(verdict["factAddressMap"]),
            "priorFactAddressMap": copy.deepcopy(verdict.get("priorFactAddressMap", {})),
            "validation": copy.deepcopy(verdict),
        }
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_text(_compact(record), encoding="utf-8")
        return verdict
    except (OSError, KeyError, TypeError, ValueError) as exc:
        return _receipt("SAVE_REOPEN", str(exc))


def _prior_prefix_facts(pair_packet: dict, side: str) -> list[dict]:
    banks = pair_packet.get("priorSourceFacts", {})
    side_row = pair_packet.get("task", {}).get("taskSides", {}).get(side, {})
    mappings = side_row.get("inputRefMap", {}).get("useRefs", [])
    body_mappings = pair_packet.get("priorBodyRefMaps", {}).get(side)
    bank = banks.get(side) if isinstance(banks, dict) else None
    if not isinstance(bank, list) or not isinstance(mappings, list) or not isinstance(body_mappings, list):
        raise ValueError("PRIOR_SOURCE_FACT_MAPPING_MISSING: " + side)
    use_map = {row["from"]: row["to"] for row in mappings if isinstance(row, dict) and isinstance(row.get("from"), str) and isinstance(row.get("to"), str)}
    body_map = {row["from"]: row["to"] for row in body_mappings if isinstance(row, dict) and isinstance(row.get("from"), str) and isinstance(row.get("to"), str)}
    if len(use_map) != len(mappings) or len(body_map) != len(body_mappings):
        raise ValueError("PRIOR_SOURCE_FACT_MAPPING_DUPLICATE: " + side)
    units, bodies = _rows(pair_packet.get("sourceUnits"), "materialRef"), _rows(pair_packet.get("bodies"), "bodyRef")
    use_bodies = {}
    for use in pair_packet.get("uses", []):
        unit = units.get(use.get("materialRef"), {})
        body = bodies.get(unit.get("bodyRef"))
        if isinstance(body, dict) and isinstance(body.get("exactText"), str) and body["exactText"]:
            use_bodies[use["useRef"]] = body
    expected_uses = [row["from"] for row in mappings if row["to"] in use_bodies]
    if [row.get("useRef") for row in bank if isinstance(row, dict)] != expected_uses:
        raise ValueError("PRIOR_SOURCE_FACT_ORDER_DRIFT: " + side)
    answer = []
    for index, row in enumerate(bank):
        if not isinstance(row, dict) or set(row) != {"index", "useRef", "bodyRef"} or type(row.get("index")) is not int or row["index"] != index:
            raise ValueError("PRIOR_SOURCE_FACT_SHAPE: " + side)
        body = use_bodies[use_map[row["useRef"]]]
        if body_map.get(row["bodyRef"]) != body["bodyRef"]:
            raise ValueError("PRIOR_SOURCE_BODY_DRIFT: " + side)
        answer.append({"useRef": row["useRef"], "quote": body["exactText"], "context": None,
            "observation": "Program-owned source text supplied for this use; it does not itself establish business semantics.",
            "limitations": ["PROGRAM_SOURCE_FACT", "BUSINESS_SEMANTICS_NOT_AUTOMATICALLY_ESTABLISHED"]})
    return answer


def prior_fact_address_map(packet: dict) -> dict:
    if packet.get("task", {}).get("taskKind") != "ENTRY_PAIR":
        return {}
    answer = {}
    for side_index, side in enumerate(("LEFT", "RIGHT")):
        _prior_prefix_facts(packet, side)
        response = packet["firstRoundResults"][side_index]["response"]
        task_ref = response["taskRef"]
        if task_ref != packet["task"]["taskSides"][side]["taskRef"]:
            raise ValueError("PRIOR_SOURCE_TASK_DRIFT: " + side)
        prefix = len(packet["priorSourceFacts"][side])
        tail = response.get("additionalFacts")
        if not isinstance(tail, list):
            raise ValueError("PRIOR_ADDITIONAL_FACTS_SHAPE: " + side)
        answer[side] = [{"index": index, "taskRef": task_ref,
            "owner": "INPUT" if index < prefix else "PRIOR_RESPONSE",
            "jsonPointer": "/priorSourceFacts/{}/{}".format(side, index) if index < prefix else "/firstRoundResults/{}/response/additionalFacts/{}".format(side_index, index-prefix),
            "validationViewPointer": "/firstRoundResults/{}/response/facts/{}".format(side_index, index)}
            for index in range(prefix + len(tail))]
    return answer


def validation_packet(packet: dict) -> dict:
    """Expose an old-wire pair packet solely for frozen V5/flow validation."""
    answer = copy.deepcopy(packet)
    task = answer.get("task") if isinstance(answer, dict) else None
    if not isinstance(task, dict) or task.get("taskKind") != "ENTRY_PAIR":
        return answer
    priors = answer.get("firstRoundResults")
    if not isinstance(priors, list) or len(priors) != 2:
        raise ValueError("pair requires exactly two first-round results")
    for expected_side, row in zip(("left", "right"), priors):
        if not isinstance(row, dict) or row.get("side") != expected_side or set(row) != {"side", "response", "validation"}:
            raise ValueError("pair prior transport is malformed")
        side = expected_side.upper()
        row["response"] = _legacy_response(row["response"], _prior_prefix_facts(answer, side))
    return answer


def assemble_pair(task_ref: str, left: dict, right: dict) -> tuple[dict, dict]:
    """Assemble with frozen flow, retaining new-wire raw priors and source banks."""
    snapshots = {"LEFT": left, "RIGHT": right}
    validated: dict[str, dict] = {}
    for side, snapshot in snapshots.items():
        if not isinstance(snapshot, dict) or set(snapshot) != {"packet", "schema", "response", "validation"}:
            raise ValueError(side + " snapshot must contain packet/schema/response/validation")
        if not isinstance(snapshot.get("validation"), dict) or snapshot["validation"].get("contractComplete") is not True:
            raise ValueError(side + " snapshot is not contract-complete")
        verdict = validate(snapshot["packet"], snapshot["response"], snapshot["schema"])
        if not verdict.get("valid"):
            raise ValueError(side + " snapshot response does not revalidate")
        validated[side] = verdict
    legacy_snapshots = {}
    for side, snapshot in snapshots.items():
        legacy_snapshots[side] = {
            "packet": copy.deepcopy(snapshot["packet"]),
            "schema": legacy_schema(snapshot["schema"]),
            "response": validation_view(snapshot["packet"], snapshot["response"]),
            "validation": copy.deepcopy(snapshot["validation"]),
        }
    old_packet, _old_private = FLOW.assemble_pair(task_ref, legacy_snapshots["LEFT"], legacy_snapshots["RIGHT"])
    # The frozen assembler has produced its own old-flow scopes.  They have no
    # supportFactIndices, so the owned directory must derive its fresh scopes
    # from the immutable merged uses instead of accepting that older view.
    old_packet = copy.deepcopy(old_packet)
    old_packet.pop("sourceDistinctionScopes", None)
    answer = prepare(old_packet)
    for row, side in zip(answer["firstRoundResults"], ("LEFT", "RIGHT")):
        row["response"] = copy.deepcopy(snapshots[side]["response"])
        row["validation"] = copy.deepcopy(snapshots[side]["validation"])
    answer["priorSourceFacts"] = {
        "LEFT": copy.deepcopy(snapshots["LEFT"]["packet"]["sourceFacts"]),
        "RIGHT": copy.deepcopy(snapshots["RIGHT"]["packet"]["sourceFacts"]),
    }
    current_bodies = {(row["language"], row["exactText"]): row["bodyRef"] for row in answer["bodies"]}
    answer["priorBodyRefMaps"] = {}
    for side in ("LEFT", "RIGHT"):
        original = snapshots[side]["packet"]
        used_bodies = {row["bodyRef"] for row in original["sourceFacts"]}
        answer["priorBodyRefMaps"][side] = [{"from": row["bodyRef"], "to": current_bodies[(row["language"], row["exactText"]) ]}
            for row in original["bodies"] if row["bodyRef"] in used_bodies]
    validation_packet(answer)
    private = {
        "priorInputs": {side: copy.deepcopy(snapshots[side]["packet"]) for side in ("LEFT", "RIGHT")},
        "priorSchemas": {side: copy.deepcopy(snapshots[side]["schema"]) for side in ("LEFT", "RIGHT")},
    }
    return answer, private
