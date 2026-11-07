"""Private, source-preserving overlay for the finite distinction experiment.

It does not alter the frozen v5 wire.  The only added input field is a
program-owned navigation list; all validation and typed-target resolution stay
with the frozen v5 adapter.
"""

from __future__ import annotations

import copy
import hashlib
import importlib.util
import json
import subprocess
from pathlib import Path
from typing import Any


HERE = Path(__file__).resolve().parent
SOURCE_ROOT = HERE.parents[1]
V5_PATH = SOURCE_ROOT / ".workspace/source-first-remediation-20261017/response-v5/adapter_v5.py"
LITERAL_HELPER = HERE / "extract_literals.cjs"
SAVE_NAME = "source-distinction-flow-saved.json"
NOT_LITERAL = object()
SCOPED_ID = "urn:sourceanalysis:ontology-response-v5-scoped-experiment-v1"


def _load_v5():
    specification = importlib.util.spec_from_file_location("source_distinction_flow_v5", V5_PATH)
    if specification is None or specification.loader is None:
        raise RuntimeError("frozen response-v5 adapter is unavailable")
    module = importlib.util.module_from_spec(specification)
    specification.loader.exec_module(module)
    return module


V5 = _load_v5()


def make_scoped_schema(schema: dict, packet: dict) -> dict:
    answer = copy.deepcopy(schema)
    if answer.get("$id") != V5.SCHEMA_ID:
        raise ValueError("expected frozen v5 base Schema")
    fields = {}
    for scope in organize(packet)["sourceDistinctionScopes"]:
        if scope["role"] not in {"CURRENT", "SOURCE"}:
            continue
        fields[scope["scopeRef"]] = {"anyOf": [{"type": "null"}, {"type": "object", "additionalProperties": False, "properties": {"readingItemRef": {"type": "string", "const": scope["readingItemRef"]}, "role": {"type": "string", "const": scope["role"]}, "index": {"type": "integer", "minimum": 0}}, "required": ["readingItemRef", "role", "index"]}]}
        if scope["role"] == "SOURCE":
            fields[scope["scopeRef"]]["anyOf"].append({"type": "array", "items": copy.deepcopy(fields[scope["scopeRef"]]["anyOf"][1])})
    root = V5._schema_root(answer)
    root["properties"]["scopeBindings"] = {"type": "object", "additionalProperties": False, "properties": fields, "required": list(fields)}
    root["required"].append("scopeBindings")
    answer["$id"] = SCOPED_ID
    return answer


def base_schema(schema: dict) -> dict:
    answer = copy.deepcopy(schema)
    if answer.get("$id") == SCOPED_ID:
        root = V5._schema_root(answer)
        root["properties"].pop("scopeBindings", None)
        root["required"] = [key for key in root["required"] if key != "scopeBindings"]
        answer["$id"] = V5.SCHEMA_ID
    return answer


def _base_response(response: Any) -> Any:
    return {key: copy.deepcopy(value) for key, value in response.items() if key != "scopeBindings"} if isinstance(response, dict) else response


def _base_packet(packet: dict) -> dict:
    answer = copy.deepcopy(packet)
    for prior in answer.get("firstRoundResults", []):
        if isinstance(prior, dict) and isinstance(prior.get("response"), dict):
            prior["response"] = _base_response(prior["response"])
    return answer


def _binding_errors(packet: dict, response: Any) -> list[dict]:
    scopes = {row["scopeRef"]: row for row in organize(packet)["sourceDistinctionScopes"] if row["role"] in {"CURRENT", "SOURCE"}}
    bindings = response.get("scopeBindings") if isinstance(response, dict) else None
    if not isinstance(bindings, dict) or set(bindings) != set(scopes):
        return [{"code": "SCOPE_BINDING_KEYS", "detail": "binding keys must equal input CURRENT/SOURCE scopes"}]
    errors = []
    for key, scope in scopes.items():
        ref = bindings[key]
        if ref is None:
            continue
        if isinstance(ref, list):
            if scope["role"] != "SOURCE" or not ref or len({_compact(row) for row in ref}) != len(ref):
                errors.append({"code": "SCOPE_BINDING_ARRAY", "scopeRef": key})
                continue
            for one in ref:
                # Validate one member without introducing another result owner.
                if not isinstance(one, dict) or set(one) != {"readingItemRef", "role", "index"} or one.get("readingItemRef") != scope["readingItemRef"] or one.get("role") != "SOURCE":
                    errors.append({"code": "SCOPE_BINDING_OWNER", "scopeRef": key})
                    continue
                observations = response.get("readingItemResults", {}).get(one["readingItemRef"], {}).get("observations", {}).get("SOURCE", [])
                if type(one.get("index")) is not int or one["index"] < 0 or one["index"] >= len(observations):
                    errors.append({"code": "SCOPE_BINDING_INDEX", "scopeRef": key})
            continue
        if not isinstance(ref, dict) or set(ref) != {"readingItemRef", "role", "index"} or ref.get("readingItemRef") != scope["readingItemRef"] or ref.get("role") != scope["role"]:
            errors.append({"code": "SCOPE_BINDING_OWNER", "scopeRef": key})
            continue
        readings = response.get("readingItemResults", {})
        reading = readings.get(ref["readingItemRef"], {}) if isinstance(readings, dict) else {}
        roles = reading.get("observations", {}) if isinstance(reading, dict) else {}
        observations = roles.get(ref["role"], []) if isinstance(roles, dict) else []
        index = ref["index"]
        if not isinstance(observations, list) or type(index) is not int or index < 0 or index >= len(observations):
            errors.append({"code": "SCOPE_BINDING_INDEX", "scopeRef": key})
    if errors:
        return errors
    for key, scope in scopes.items():
        source = bindings[key]
        if scope["role"] != "SOURCE" or source is None:
            continue
        current = next((bindings[s] for s, row in scopes.items() if row["readingItemRef"] == scope["readingItemRef"] and row["role"] == "CURRENT"), None)
        if not isinstance(current, dict):
            continue
        reading = response.get("readingItemResults", {}).get(scope["readingItemRef"], {})
        links = reading.get("sourceLinks", []) if isinstance(reading, dict) else []
        for source_ref in source if isinstance(source, list) else [source]:
            if not any(isinstance(link, dict) and link.get("currentIndex") == current.get("index") and link.get("sourceIndex") == source_ref.get("index") for link in (links if isinstance(links, list) else [])):
                errors.append({"code": "SCOPE_SOURCE_LINK_UNCOVERED", "scopeRef": key})
    return errors


def assemble_pair(task_ref: str, left: dict, right: dict) -> tuple[dict, dict]:
    bases = []
    for snapshot in (left, right):
        if not validate(snapshot["packet"], snapshot["response"], snapshot["schema"]).get("valid"):
            raise ValueError("invalid scoped prior cannot enter pair")
        bases.append({"packet": snapshot["packet"], "response": _base_response(snapshot["response"]), "schema": base_schema(snapshot["schema"]), "validation": snapshot["validation"]})
    packet, private = V5.assemble_pair(task_ref, *bases)
    for row, snapshot in zip(packet["firstRoundResults"], (left, right)):
        row["response"] = copy.deepcopy(snapshot["response"])
    return organize(packet), private


def _compact(value: Any) -> str:
    return json.dumps(value, ensure_ascii=False, sort_keys=True, separators=(",", ":"))


def _digest(value: Any) -> str:
    return "sha256:" + hashlib.sha256(_compact(value).encode("utf-8")).hexdigest()


def _pointer_part(value: Any) -> str:
    return str(value).replace("~", "~0").replace("/", "~1")


def _pointer(reading_ref: str, role: str, index: int) -> str:
    return "/readingItemResults/{}/observations/{}/{}".format(
        _pointer_part(reading_ref), _pointer_part(role), index
    )


def _index(rows: Any, key: str) -> dict[str, dict]:
    return {
        row[key]: row for row in rows if isinstance(row, dict)
        and isinstance(row.get(key), str) and row[key]
    } if isinstance(rows, list) else {}


def _js_body(body: dict) -> bool:
    language = body.get("language")
    return isinstance(language, str) and language.upper() in {"JAVASCRIPT", "JS", "VUE", "VUE2", "VUE3"}


def _literal_rows(bodies: dict[str, dict]) -> dict[str, dict]:
    selected = [
        {"bodyRef": ref, "exactText": row.get("exactText")}
        for ref, row in sorted(bodies.items())
        if _js_body(row) and isinstance(row.get("exactText"), str)
    ]
    if not selected:
        return {}
    try:
        completed = subprocess.run(
            ["node", str(LITERAL_HELPER)], input=_compact({"bodies": selected}), text=True,
            capture_output=True, check=False, timeout=15,
        )
        decoded = json.loads(completed.stdout) if completed.returncode == 0 else {}
        if not isinstance(decoded, dict) or not isinstance(decoded.get("rows"), list):
            message = decoded.get("error") if isinstance(decoded, dict) else completed.stderr.strip()
            return {row["bodyRef"]: {"assignments": [], "unsupported": [], "error": message or "VUE_PARSER_FAILURE"} for row in selected}
        results = _index(decoded["rows"], "bodyRef")
        for row in selected:
            results.setdefault(row["bodyRef"], {"bodyRef": row["bodyRef"], "assignments": [], "unsupported": [], "error": "VUE_PARSER_MISSING_RESULT"})
        return results
    except (OSError, subprocess.TimeoutExpired, TypeError, ValueError, json.JSONDecodeError) as error:
        return {row["bodyRef"]: {"assignments": [], "unsupported": [], "error": "VUE_PARSER_UNAVAILABLE: " + str(error)} for row in selected}


def _scope_ref(task_ref: str, reading_ref: str, role: str, call_ref: str | None) -> str:
    return "scope:{}:{}:{}:{}".format(task_ref, reading_ref, role, call_ref or "-")


def _body_evidence(use_refs: list[str], uses: dict[str, dict], units: dict[str, dict], literals: dict[str, dict]) -> tuple[list[dict], list[dict]]:
    assignments: list[dict] = []
    gaps: list[dict] = []
    seen_bodies: set[str] = set()
    for use_ref in use_refs:
        use = uses.get(use_ref, {})
        unit = units.get(use.get("materialRef"), {})
        body_ref = unit.get("bodyRef")
        if not isinstance(body_ref, str) or body_ref in seen_bodies:
            continue
        seen_bodies.add(body_ref)
        extracted = literals.get(body_ref)
        if not isinstance(extracted, dict):
            continue
        for row in extracted.get("assignments", []):
            if isinstance(row, dict):
                assignment = copy.deepcopy(row)
                assignment["bodyRef"] = body_ref
                assignments.append(assignment)
        for row in extracted.get("unsupported", []):
            if isinstance(row, dict):
                issue = copy.deepcopy(row)
                issue["bodyRef"] = body_ref
                gaps.append(issue)
        if extracted.get("error"):
            gaps.append({"bodyRef": body_ref, "reason": "LITERAL_EXTRACTION_GAP", "detail": extracted["error"]})
    assignments.sort(key=lambda row: (row.get("bodyRef", ""), row.get("start", -1), row.get("end", -1)))
    return assignments, gaps


def _scope_gaps(packet: dict, use_refs: list[str]) -> list[dict]:
    wanted = set(use_refs)
    return [copy.deepcopy(row) for row in packet.get("technicalGaps", []) if isinstance(row, dict) and wanted.intersection(row.get("subjectRefs", []))]


def _scope(
    task_ref: str, reading: dict, role: str, use_refs: list[str], *, call_ref: str | None,
    owner_label: str, conditions: Any, uses: dict[str, dict], units: dict[str, dict],
    literals: dict[str, dict], packet: dict, owner_reading_ref: str | None = None,
) -> dict:
    assignments, literal_gaps = _body_evidence(use_refs, uses, units, literals)
    row = {
        "scopeRef": _scope_ref(task_ref, reading["readingItemRef"], role, call_ref),
        "readingItemRef": reading["readingItemRef"],
        "role": role,
        "ownerLabel": owner_label,
        "useRefs": list(use_refs),
        "callRef": call_ref,
        "literalBindings": [],
        "recordedConditions": copy.deepcopy(conditions) if isinstance(conditions, list) else [],
    }
    if owner_reading_ref is not None:
        row["ownerReadingItemRef"] = owner_reading_ref
    if role == "CURRENT":
        row["literalAssignments"] = assignments
    known = _scope_gaps(packet, use_refs) + literal_gaps
    if known:
        row["knownUnsupported"] = known
    return row


def organize(packet: dict) -> dict:
    """Return a lossless packet copy with deterministic program-owned scopes."""
    answer = copy.deepcopy(packet)
    task = packet.get("task") if isinstance(packet, dict) else {}
    task_ref = task.get("taskRef") if isinstance(task, dict) and isinstance(task.get("taskRef"), str) else "UNRESOLVED_TASK"
    readings = _index(packet.get("readingItems"), "readingItemRef")
    uses, units, bodies = _index(packet.get("uses"), "useRef"), _index(packet.get("sourceUnits"), "materialRef"), _index(packet.get("bodies"), "bodyRef")
    links = _index(packet.get("contextLinks"), "linkRef")
    literals = _literal_rows(bodies)
    scopes: list[dict] = []
    for reading_ref, reading in sorted(readings.items()):
        kind = reading.get("kind")
        reading_uses = [value for value in reading.get("useRefs", []) if value in uses]
        label = reading.get("label") if isinstance(reading.get("label"), str) else reading_ref
        if kind == "PAGE_OPERATION":
            page_role = "CURRENT" if label.endswith("#default") or "#" not in label else "READING"
            scopes.append(_scope(task_ref, reading, page_role, reading_uses, call_ref=None, owner_label=label,
                                 conditions=reading.get("recordedConditions"), uses=uses, units=units, literals=literals, packet=packet))
            continue
        if kind == "SOURCE_SELECTION":
            parent = readings.get(reading.get("parentReadingItemRef"))
            owner = parent if isinstance(parent, dict) else reading
            owner_uses = [value for value in owner.get("useRefs", []) if value in uses]
            owner_label = owner.get("label") if isinstance(owner.get("label"), str) else label
            current = _scope(task_ref, reading, "CURRENT", owner_uses, call_ref=None, owner_label=owner_label,
                             conditions=owner.get("recordedConditions"), uses=uses, units=units, literals=literals, packet=packet,
                             owner_reading_ref=owner.get("readingItemRef"))
            current["scopeRecordedConditions"] = copy.deepcopy(reading.get("recordedConditions", []))
            scopes.append(current)
            direct = [
                link for ref in reading.get("contextLinkRefs", []) if isinstance(ref, str)
                for link in [links.get(ref)] if isinstance(link, dict) and link.get("fromUseRef") in reading_uses
            ]
            if not direct:
                source = _scope(task_ref, reading, "SOURCE", reading_uses, call_ref=None, owner_label=label,
                                conditions=reading.get("recordedConditions"), uses=uses, units=units, literals=literals, packet=packet,
                                owner_reading_ref=owner.get("readingItemRef"))
                source["sourceCallLimit"] = "NO_APPLICABLE_DIRECT_CONTEXT_LINK"
                scopes.append(source)
            for link in sorted(direct, key=lambda value: value["linkRef"]):
                source = _scope(task_ref, reading, "SOURCE", [link["fromUseRef"], link.get("toUseRef")], call_ref=link["linkRef"], owner_label=label,
                                conditions=reading.get("recordedConditions"), uses=uses, units=units, literals=literals, packet=packet,
                                owner_reading_ref=owner.get("readingItemRef"))
                source["useRefs"] = [value for value in source["useRefs"] if value in uses]
                source["literalBindings"] = copy.deepcopy(link.get("argumentBindings", [])) if isinstance(link.get("argumentBindings"), list) else []
                scopes.append(source)
            continue
        scopes.append(_scope(task_ref, reading, "READING", reading_uses, call_ref=None, owner_label=label,
                             conditions=reading.get("recordedConditions"), uses=uses, units=units, literals=literals, packet=packet))
    answer["sourceDistinctionScopes"] = sorted(scopes, key=lambda row: (row["readingItemRef"], row["role"], row["callRef"] or ""))
    return answer


def _definition(packet: dict, response: dict, target: Any, terminal: Any) -> dict | None:
    if not isinstance(target, dict) or target.get("category") != "objectTypes":
        return None
    if isinstance(terminal, dict):
        result = response.get("readingItemResults", {}).get(terminal.get("readingItemRef"), {})
        observations = result.get("observations", {}) if isinstance(result, dict) else {}
        values = observations.get(terminal.get("role"), []) if isinstance(observations, dict) else []
        index = terminal.get("index")
        if isinstance(index, int) and 0 <= index < len(values) and isinstance(values[index], dict):
            value = values[index].get("definition")
            if isinstance(value, dict):
                return value
    task_ref = target.get("taskRef") if isinstance(target.get("taskRef"), str) else None
    local_id = target.get("localId") if isinstance(target.get("localId"), str) else None
    for prior in packet.get("firstRoundResults", []) if isinstance(packet.get("firstRoundResults"), list) else []:
        prior_response = prior.get("response") if isinstance(prior, dict) else None
        if not isinstance(prior_response, dict) or prior_response.get("taskRef") != task_ref or not local_id:
            continue
        value: Any = prior_response
        try:
            for part in local_id.lstrip("/").split("/"):
                value = value[part.replace("~1", "/").replace("~0", "~")]
        except (KeyError, TypeError):
            continue
        if isinstance(value, dict):
            return value
    for prior in packet.get("firstRoundResults", []):
        prior_response = prior.get("response", {}) if isinstance(prior, dict) else {}
        if prior_response.get("taskRef") != target.get("taskRef"):
            continue
        pointer = target.get("localId")
        if not isinstance(pointer, str) or not pointer.startswith("/readingItemResults/"):
            continue
        value = prior_response
        try:
            for part in pointer[1:].split("/"):
                part = part.replace("~1", "/").replace("~0", "~")
                value = value[int(part)] if isinstance(value, list) else value[part]
        except (KeyError, ValueError, TypeError, IndexError):
            continue
        if isinstance(value, dict) and "modelingKind" in value:
            return value
    return None


def _scope_targets(scope: dict, projection: dict, response: dict | None = None) -> list[dict]:
    target_rows = projection.get("observationTargets", {}) if isinstance(projection, dict) else {}
    if scope.get("role") != "READING" and isinstance(response, dict) and "scopeBindings" in response:
        ref = response["scopeBindings"].get(scope["scopeRef"])
        if ref is None:
            return []
        refs = ref if isinstance(ref, list) else [ref]
        return [row for value in refs for row in [target_rows.get(_pointer(value["readingItemRef"], value["role"], value["index"]))] if isinstance(row, dict)]
    roles = ("CURRENT",) if scope["role"] == "CURRENT" else ("SOURCE",) if scope["role"] == "SOURCE" else ("CURRENT", "SOURCE", "OTHER", "UNKNOWN")
    selected = []
    for row in target_rows.values() if isinstance(target_rows, dict) else []:
        observation = row.get("observationRef") if isinstance(row, dict) else None
        if isinstance(observation, dict) and observation.get("readingItemRef") == scope["readingItemRef"] and observation.get("role") in roles:
            selected.append(row)
    return sorted(selected, key=lambda row: (row["observationRef"].get("role", ""), row["observationRef"].get("index", -1)))


def _object_key(value: Any) -> str:
    return _compact(value) if isinstance(value, dict) else ""


def _literal_value(expression: Any) -> Any:
    if not isinstance(expression, str):
        return NOT_LITERAL
    text = expression.strip()
    if len(text) >= 2 and text[0] == text[-1] and text[0] in {"'", '"'}:
        return text[1:-1]
    if text == "null":
        return None
    if text == "":
        return ""
    return NOT_LITERAL


def _assignment_values(scope: dict) -> dict[str, set[Any]]:
    answer: dict[str, set[Any]] = {}
    for row in scope.get("literalAssignments", []):
        if isinstance(row, dict) and not row.get("conditional") and isinstance(row.get("target"), str) and "value" in row:
            try:
                answer.setdefault(row["target"].rsplit(".", 1)[-1], set()).add(row["value"])
            except TypeError:
                pass
    return answer


def _error(code: str, detail: Any, scope_ref: str | None = None) -> dict:
    row = {"code": code, "detail": detail}
    if scope_ref is not None:
        row["scopeRef"] = scope_ref
    return row


def check_scopes(packet: dict, response: dict, projection: dict) -> dict:
    """Derive source-scope coverage only from the v5 projection and response."""
    scopes = packet.get("sourceDistinctionScopes") if isinstance(packet, dict) else None
    if not isinstance(scopes, list):
        scopes = organize(packet).get("sourceDistinctionScopes", [])
    errors: list[dict] = []
    mappings: list[dict] = []
    concrete_by_scope: dict[str, set[str]] = {}
    observed_objects_by_scope: dict[str, set[str]] = {}
    for scope in scopes:
        if not isinstance(scope, dict) or not isinstance(scope.get("scopeRef"), str):
            errors.append(_error("SCOPE_SHAPE", scope))
            continue
        rows = _scope_targets(scope, projection, response)
        if scope.get("role") == "SOURCE" and "scopeBindings" in response and scope.get("callRef"):
            call = next((row for row in packet.get("contextLinks", []) if row.get("linkRef") == scope["callRef"]), {})
            caller = call.get("fromUseRef")
            for target_row in rows:
                ref = target_row["observationRef"]
                observation = response["readingItemResults"][ref["readingItemRef"]]["observations"][ref["role"]][ref["index"]]
                support = set(observation.get("useRefs", []))
                for index in observation.get("factIndices", []) + observation.get("decisionFactIndices", []):
                    if type(index) is int and 0 <= index < len(response.get("facts", [])):
                        support.add(response["facts"][index].get("useRef"))
                if caller not in support:
                    errors.append(_error("SOURCE_SCOPE_CALLER_MISMATCH", "source observation does not retain its actual caller", scope["scopeRef"]))
        if scope.get("role") == "READING":
            reading_result = response.get("readingItemResults", {}).get(scope.get("readingItemRef"))
            processed = isinstance(reading_result, dict)
            mappings.append({"scopeRef": scope["scopeRef"], "readingItemRef": scope.get("readingItemRef"), "role": "READING", "observationRefs": [copy.deepcopy(row["observationRef"]) for row in rows], "objectRefs": [], "concrete": False, "processed": processed, "status": "HANDLED_NON_ENTITY_ALLOWED" if processed else "INCOMPLETE"})
            if not processed:
                errors.append(_error("INCOMPLETE_SCOPE", "reading item has no result", scope["scopeRef"]))
            continue
        object_refs: list[dict] = []
        dispositions: list[str] = []
        for row in rows:
            resolution, target = row.get("resolution"), row.get("targetRef")
            if resolution != "OBJECT" or not isinstance(target, dict) or target.get("category") != "objectTypes":
                dispositions.append(str(resolution))
                continue
            definition = _definition(packet, response, target, row.get("terminalObservationRef"))
            if definition is None or definition.get("modelingKind") == "GENERAL":
                dispositions.append("GENERAL_OR_UNKNOWN")
                continue
            object_refs.append(target)
        unique = {_object_key(value): value for value in object_refs}
        if unique:
            observed_objects_by_scope[scope["scopeRef"]] = set(unique)
        # Runtime-value unknowns and nonliteral assignments remain evidence
        # limits; they do not alone prohibit identifying a business entity.
        # Coverage does not turn multiple observations, pages, or state paths
        # into a demand for one new object.  It only requires each registered
        # observation endpoint to be a concrete, typed object.
        concrete = bool(rows) and len(object_refs) == len(rows) and not dispositions
        mapping = {
            "scopeRef": scope["scopeRef"], "readingItemRef": scope.get("readingItemRef"), "role": scope.get("role"),
            "observationRefs": [copy.deepcopy(row["observationRef"]) for row in rows],
            "objectRefs": [copy.deepcopy(unique[key]) for key in sorted(unique)], "concrete": concrete,
        }
        if concrete:
            concrete_by_scope[scope["scopeRef"]] = set(unique)
        else:
            mapping["status"] = "INCOMPLETE"
            errors.append(_error("INCOMPLETE_SCOPE", {"observations": len(rows), "nonConcrete": dispositions}, scope["scopeRef"]))
        mappings.append(mapping)

    for scope in scopes:
        if not isinstance(scope, dict) or scope.get("role") != "SOURCE":
            continue
        source_keys = observed_objects_by_scope.get(scope.get("scopeRef"), set())
        current = next((row for row in scopes if isinstance(row, dict) and row.get("readingItemRef") == scope.get("readingItemRef") and row.get("role") == "CURRENT"), None)
        current_keys = observed_objects_by_scope.get(current.get("scopeRef") if isinstance(current, dict) else None, set())
        if not source_keys or not current_keys:
            continue
        parameter_values = {}
        for row in scope.get("literalBindings", []):
            if not isinstance(row, dict) or not isinstance(row.get("toExpression"), str):
                continue
            value = _literal_value(row.get("fromExpression"))
            if value is not NOT_LITERAL:
                parameter_values[row["toExpression"]] = value
        expected_keys: set[str] = set()
        for candidate in scopes:
            if candidate.get("role") != "CURRENT":
                continue
            assignments = _assignment_values(candidate)
            shared = [(name, value) for name, value in parameter_values.items() if name in assignments]
            if shared and all(value in assignments[name] for name, value in shared):
                expected_keys.update(observed_objects_by_scope.get(candidate["scopeRef"], set()))
        if expected_keys and not source_keys.issubset(expected_keys):
            errors.append(_error("SOURCE_SCOPE_MISMATCH", {"expected": sorted(expected_keys), "source": sorted(source_keys)}, scope.get("scopeRef")))
        elif len(expected_keys) > 1:
            errors.append(_error("INCOMPLETE_SCOPE", "same source signature still has multiple ununified definition IDs", scope.get("scopeRef")))

    object_scopes: dict[str, list[dict]] = {}
    for scope in scopes:
        if not isinstance(scope, dict) or scope.get("role") != "CURRENT":
            continue
        keys = observed_objects_by_scope.get(scope.get("scopeRef"), set())
        if len(keys) == 1:
            object_scopes.setdefault(next(iter(keys)), []).append(scope)
    for object_ref, current_scopes in object_scopes.items():
        alternatives: dict[str, set[Any]] = {}
        for scope in current_scopes:
            for name, values in _assignment_values(scope).items():
                alternatives.setdefault(name, set()).update(values)
        conflicts = {name: sorted(values, key=repr) for name, values in alternatives.items() if len(values) > 1}
        if conflicts:
            errors.append(_error("INCOMPATIBLE_SCOPE_COLLAPSE", {"objectRef": json.loads(object_ref), "staticAlternatives": conflicts}))

    object_mappings = [row for row in mappings if row.get("role") != "READING"]
    return {"valid": not errors, "errors": errors, "scopeMappings": mappings, "objectScopeCount": len(object_mappings), "concreteComplete": all(row.get("concrete") for row in object_mappings) and not errors}


def _unavailable_scope() -> dict:
    return {"valid": False, "errors": [_error("SCOPE_UNAVAILABLE", "base v5 validation did not produce a projection")], "scopeMappings": [], "concreteComplete": False}


def validate(packet: dict, response: Any, schema: dict | None = None, prior_results: Any = None) -> dict:
    """Run frozen v5 validation first, then add a derived scope result."""
    scoped = isinstance(schema, dict) and schema.get("$id") == SCOPED_ID
    if scoped:
        binding_errors = _binding_errors(packet, response)
        if binding_errors:
            return {"valid": False, "errors": binding_errors, "projection": None, "scopeValidation": _unavailable_scope(), "semanticAdmissionReady": False}
    base = V5.validate_result(_base_packet(packet) if scoped else packet, _base_response(response) if scoped else response, base_schema(schema) if scoped else schema, prior_results)
    result = copy.deepcopy(base)
    # Ajv may stop at the schema constant before v5 reaches its own task check.
    # Preserve that original diagnostic and expose the immutable packet/response
    # identity mismatch as well; this does not repair or replace the response.
    expected_task = packet.get("task", {}).get("taskRef") if isinstance(packet, dict) else None
    actual_task = response.get("taskRef") if isinstance(response, dict) else None
    has_task_error = any(isinstance(row, dict) and row.get("code") == "TASK_REF" for row in result.get("errors", []))
    if isinstance(expected_task, str) and expected_task and actual_task != expected_task and not has_task_error:
        result["errors"] = list(result.get("errors", [])) + [_error("TASK_REF", {"expected": expected_task, "actual": actual_task})]
    if not base.get("valid") or not isinstance(base.get("projection"), dict) or not isinstance(response, dict):
        result["scopeValidation"] = _unavailable_scope()
        return result
    scope_validation = check_scopes(organize(packet), response, base["projection"])
    result["scopeValidation"] = scope_validation
    fatal_scope_errors = [row for row in scope_validation["errors"] if row.get("code") != "INCOMPLETE_SCOPE"]
    if fatal_scope_errors:
        result["valid"] = False
        result["errors"] = list(base.get("errors", [])) + copy.deepcopy(fatal_scope_errors)
        result["projection"] = None
    result["semanticAdmissionReady"] = bool(scope_validation["concreteComplete"])
    return result


def _receipt_error(code: str, detail: Any) -> dict:
    return {"valid": False, "errors": [_error(code, detail)], "projection": None, "scopeValidation": _unavailable_scope()}


def save_reopen(directory: str | Path, packet: dict, response: str | dict, schema: dict | None = None, prior_results: Any = None) -> dict:
    """Persist one exact response and reject later packet/schema/response drift."""
    try:
        packet_fingerprint, schema_fingerprint = _digest(packet), _digest(schema)
        response_raw = response if isinstance(response, str) else _compact(response)
        parsed = V5.parse_response(response_raw)
    except (TypeError, ValueError) as error:
        return _receipt_error("STRICT_RESPONSE_PARSE", str(error))
    path = Path(directory) / SAVE_NAME
    try:
        if path.exists():
            stored = V5.parse_response(path.read_text(encoding="utf-8"))
            if _digest(stored.get("packet")) != stored.get("packetFingerprint"):
                return _receipt_error("SAVED_PACKET_DRIFT", "saved canonical packet does not match its fingerprint")
            if _digest(stored.get("schema")) != stored.get("schemaFingerprint"):
                return _receipt_error("SAVED_SCHEMA_DRIFT", "saved canonical schema does not match its fingerprint")
            saved_response = V5.parse_response(stored.get("responseRaw"))
            if _digest(saved_response) != stored.get("responseFingerprint"):
                return _receipt_error("SAVED_RESPONSE_DRIFT", "saved strict response does not match its fingerprint")
            if stored.get("packetFingerprint") != packet_fingerprint:
                return _receipt_error("SOURCE_PACKET_DRIFT", {"expected": stored.get("packetFingerprint"), "actual": packet_fingerprint})
            if stored.get("schemaFingerprint") != schema_fingerprint:
                return _receipt_error("SCHEMA_DRIFT", {"expected": stored.get("schemaFingerprint"), "actual": schema_fingerprint})
            if stored.get("responseRaw") != response_raw:
                return _receipt_error("RAW_RESPONSE_DRIFT", "immutable response bytes differ")
        else:
            path.parent.mkdir(parents=True, exist_ok=True)
            stored = {
                "packet": copy.deepcopy(packet), "packetFingerprint": packet_fingerprint,
                "schema": copy.deepcopy(schema), "schemaFingerprint": schema_fingerprint,
                "responseRaw": response_raw, "responseEncoding": "STRICT_JSON_STRING" if isinstance(response, str) else "STRICT_JSON_FROM_DICT_FIXTURE",
                "responseFingerprint": _digest(parsed),
            }
            path.write_text(_compact(stored), encoding="utf-8")
            stored = V5.parse_response(path.read_text(encoding="utf-8"))
        saved_response = V5.parse_response(stored["responseRaw"])
        verdict = validate(packet, saved_response, schema, prior_results)
        stored["validation"] = copy.deepcopy(verdict)
        path.write_text(_compact(stored), encoding="utf-8")
        return verdict
    except (OSError, KeyError, TypeError, ValueError) as error:
        return _receipt_error("SAVE_REOPEN", str(error))
