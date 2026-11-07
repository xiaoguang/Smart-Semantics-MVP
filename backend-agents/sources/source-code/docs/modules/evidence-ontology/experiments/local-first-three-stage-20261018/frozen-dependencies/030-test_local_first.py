"""RED contract tests for the private local-first three-stage experiment.

The tests deliberately exercise only the private ``adapter.py`` seam.  They
reuse the frozen static-semantics input as evidence, construct small stage
answers in memory, and never invoke a provider or a business model.
"""

from __future__ import annotations

import copy
import hashlib
import importlib.util
import json
import re
import tempfile
import unittest
from pathlib import Path


HERE = Path(__file__).resolve().parent
ADAPTER_PATH = HERE / "adapter.py"
SOURCE_ROOT = HERE.parents[1]
PREVIOUS = SOURCE_ROOT / ".workspace" / "static-semantics-thin-20261018"
PREPARED_A = PREVIOUS / "prepared" / "A"

A_REQUIRED = {
    "taskRef",
    "stage",
    "scopeObservations",
    "readingReviews",
    "unknowns",
}
B_REQUIRED = {
    "taskRef",
    "stage",
    "ontology",
    "additionalEntities",
    "sameTypeCorrespondences",
    "handoffResults",
    "conditions",
    "unknowns",
    "correctionRequests",
    "categoryDisposition",
}
C_REQUIRED = {
    "taskRef",
    "stage",
    "ontology",
    "conditions",
    "sourceBindings",
    "valueStages",
    "quantityComparisons",
    "valueSummaries",
    "orderingClaims",
    "unknowns",
    "correctionRequests",
    "categoryDisposition",
}
B_ONTOLOGY = (
    "identityCandidates",
    "properties",
    "relations",
    "actions",
    "processes",
)
C_ONTOLOGY = ("rules", "dimensions", "measures", "metrics")


def _load_json(path: Path) -> dict:
    return json.loads(path.read_text(encoding="utf-8"))


def _source_sections(raw: bytes) -> dict[str, bytes]:
    """Split source bytes without newline normalization or text decoding."""

    headings = list(re.finditer(rb"(?m)^\r?\n## ([A-Za-z0-9_]+) \[", raw))
    return {
        match.group(1).decode("ascii"): raw[
            match.start() : headings[index + 1].start()
            if index + 1 < len(headings)
            else len(raw)
        ]
        for index, match in enumerate(headings)
    }


def _sha256(path: Path) -> str:
    return hashlib.sha256(path.read_bytes()).hexdigest()


def _load_adapter(test_case: unittest.TestCase):
    """Load the private seam with a useful failure while it is absent."""

    test_case.assertTrue(
        ADAPTER_PATH.is_file(),
        "RED: missing private local-first adapter.py",
    )
    specification = importlib.util.spec_from_file_location(
        "local_first_three_stage_adapter", ADAPTER_PATH
    )
    test_case.assertIsNotNone(specification)
    assert specification is not None
    test_case.assertIsNotNone(specification.loader)
    assert specification.loader is not None
    module = importlib.util.module_from_spec(specification)
    try:
        specification.loader.exec_module(module)
    except Exception as exc:  # pragma: no cover - target RED diagnostic
        test_case.fail("RED: adapter.py could not initialize: %r" % (exc,))
    for name in (
        "assemble",
        "schema_for",
        "derive_a",
        "derive_b",
        "check",
        "verify_frozen_stage",
    ):
        test_case.assertTrue(callable(getattr(module, name, None)), "RED: missing API " + name)
    return module


def _subject(scope_ref: str, facts: list[int], suffix: str = "") -> dict:
    label = f"局部业务主体 {scope_ref}{suffix}"
    return {
        "businessLabel": label,
        "meaning": f"{label} 的局部含义",
        "scopeLevel": "BUSINESS_TYPE",
        "responsibility": f"{label} 的局部职责",
        "typeConditions": [f"scope={scope_ref}"],
        "identityHandling": ["按本用途中的真实标识处理"],
        "behavior": ["执行本用途中的局部行为"],
        "factIndices": facts[:1] or [0],
        "limitations": [],
    }


def _a_answer(metadata: dict) -> dict:
    """Build an A answer in the real static-semantics-thin shape."""

    item_by_ref = {item["readingItemRef"]: item for item in metadata["readingItems"]}
    observations: dict[str, dict] = {}
    for scope in metadata["sourceScopes"]:
        facts = list(scope.get("factIndices", []))
        item = item_by_ref[scope["readingItemRef"]]
        is_technical_reading = (
            scope["role"] == "READING" and item["kind"] == "BACKEND_OPERATION"
        )
        observations[scope["scopeRef"]] = {
            "status": "NO_SUBJECT" if is_technical_reading else "OBSERVED",
            "subjects": []
            if is_technical_reading
            else [_subject(scope["scopeRef"], facts)],
            "participants": [],
            "reason": "本用途按完整原文作局部观察。",
            "gaps": [],
        }

    reading_reviews = {
        item["readingItemRef"]: {
            "status": "READ",
            "factIndices": list(item.get("factIndices", [])),
            "reason": "完整阅读项已保留。",
        }
        for item in metadata["readingItems"]
    }
    return {
        "taskRef": metadata["task"]["taskRef"],
        "stage": "SUBJECT_OBSERVATIONS",
        "scopeObservations": observations,
        "readingReviews": reading_reviews,
        "unknowns": [],
    }


def _first_business_scope(metadata: dict) -> str:
    for scope in metadata["sourceScopes"]:
        if scope["role"] == "CURRENT":
            return scope["scopeRef"]
    raise AssertionError("fixture has no CURRENT scope")


def _first_handoff(metadata: dict) -> dict:
    return metadata["handoffTasks"][0]


def _b_answer(metadata: dict, derived_a: dict) -> dict:
    """Build a minimal B answer with all five concentrated ontology classes."""

    entity_ids = [entity["localId"] for entity in derived_a["entities"]]
    first_entity = entity_ids[0]
    fact_count = len(metadata["navigation"]["rows"])

    ontology = {
        "identityCandidates": [
            {
                "localId": "IC_MODEL",
                "entityRef": first_entity,
                "factIndices": [0],
            }
        ],
        "properties": [
            {
                "localId": "P_MODEL",
                "entityRef": first_entity,
                "factIndices": [0],
            }
        ],
        "relations": [
            {
                "localId": "REL_MODEL",
                "fromEntityRef": first_entity,
                "toEntityRef": first_entity,
                "factIndices": [0],
            }
        ],
        "actions": [
            {
                "localId": "ACT_MODEL",
                "entityRef": first_entity,
                "factIndices": [0],
            }
        ],
        "processes": [
            {
                "localId": "PROC_MODEL",
                "entityRef": first_entity,
                "factIndices": [0],
            }
        ],
    }

    handoff_results = {}
    scope_subjects = derived_a["scopeSubjects"]
    for task in metadata["handoffTasks"]:
        current_ids = scope_subjects.get(task["currentScopeRef"], [])
        source_ids = scope_subjects.get(task["sourceScopeRef"], [])
        assertions = []
        if current_ids and source_ids:
            assertions.append(
                {
                    "name": "来源任务断言",
                    "meaning": "当前用途向来源用途传递真实业务信息。",
                    "direction": "CURRENT_TO_SOURCE",
                    "carrier": "真实调用参数或返回值",
                    "mechanism": "原文可定位的来源任务",
                    "optional": False,
                    "cardinality": "ONE_TO_ONE",
                    "conditionRefs": [],
                    "factIndices": [0 if fact_count else 0],
                }
            )
        handoff_results[task["sourceScopeRef"]] = {
            "decision": "ESTABLISHED" if assertions else "UNRESOLVED",
            "assertions": assertions,
            "reason": "端点由程序从本次 A 的局部主体候选中确定。",
            "factIndices": [0 if fact_count else 0],
        }

    return {
        "taskRef": metadata["task"]["taskRef"],
        "stage": "ONTOLOGY_AND_HANDOFFS",
        "ontology": ontology,
        "additionalEntities": [],
        "sameTypeCorrespondences": [],
        "handoffResults": handoff_results,
        "conditions": [],
        "unknowns": [],
        "correctionRequests": [],
        "categoryDisposition": {
            category: {"status": "PROVIDED", "reason": "本测试提供最小合同记录。"}
            for category in B_ONTOLOGY
        },
    }


def _c_answer(metadata: dict) -> dict:
    return {
        "taskRef": metadata["task"]["taskRef"],
        "stage": "RULES_AND_CALCULATIONS",
        "ontology": {category: [] for category in C_ONTOLOGY},
        "conditions": [],
        "sourceBindings": [],
        "valueStages": [],
        "quantityComparisons": [],
        "valueSummaries": [],
        "orderingClaims": [],
        "unknowns": [],
        "correctionRequests": [],
        "categoryDisposition": {
            category: {"status": "NO_EVIDENCE", "reason": "本测试未提交该类业务定义。"}
            for category in C_ONTOLOGY
        },
    }


def _c_with_measure(metadata: dict) -> dict:
    answer = _c_answer(metadata)
    answer["ontology"]["measures"] = [{"localId": "M1", "factIndices": [0]}]
    answer["categoryDisposition"]["measures"] = {
        "status": "PROVIDED",
        "reason": "本测试提供一个基础量。",
    }
    answer["valueSummaries"] = [
        {
            "quantityRef": "M1",
            "sourceFactIndices": [0],
            "stageRefs": [],
            "staticGaps": [],
            "staticStatus": "COMPLETE_WITHIN_PROVIDED_SCOPE",
            "summary": "基础量的来源、过滤和单位摘要。",
        }
    ]
    return answer


def _error_kinds(test_case: unittest.TestCase, errors: list[dict]) -> set[str]:
    test_case.assertTrue(errors, "expected a contract error")
    test_case.assertTrue(
        all(isinstance(error, dict) and isinstance(error.get("kind"), str) for error in errors),
        errors,
    )
    return {error["kind"] for error in errors}


def _write_frozen_stage_fixture(directory: Path) -> dict[str, str]:
    """Write a tiny valid freeze/preflight pair without model or source data."""

    request = directory / "request.txt"
    schema = directory / "response-schema.json"
    request.write_bytes(b"frozen request\r\n")
    schema.write_bytes(b'{"type":"object","required":[]}\n')
    freeze = directory / "freeze.json"
    freeze.write_text(
        json.dumps(
            {
                "ready": True,
                "stage": "A",
                "files": {
                    str(request.resolve()): _sha256(request),
                    str(schema.resolve()): _sha256(schema),
                },
            },
            ensure_ascii=False,
            sort_keys=True,
        ),
        encoding="utf-8",
    )
    preflight = {
        "approvedForOneTask": True,
        "stage": "A",
        "freezeSHA256": _sha256(freeze),
        "requestSHA256": _sha256(request),
        "schemaSHA256": _sha256(schema),
    }
    (directory / "preflight.json").write_text(
        json.dumps(preflight, ensure_ascii=False, sort_keys=True),
        encoding="utf-8",
    )
    return preflight


def _assert_rejected(test_case: unittest.TestCase, operation) -> None:
    """Accept an exception or an explicit structured rejection, never success."""

    try:
        result = operation()
    except Exception:
        return
    if result is False:
        return
    if isinstance(result, list) and result:
        return
    if isinstance(result, dict) and (
        result.get("valid") is False
        or result.get("approved") is False
        or result.get("errors")
        or result.get("issues")
    ):
        return
    test_case.fail(f"expected frozen-stage rejection, got {result!r}")


class LocalFirstThreeStageContractTests(unittest.TestCase):
    def setUp(self) -> None:
        self.adapter = _load_adapter(self)
        self.metadata, self.source, self.coverage = self.adapter.assemble()

    def test_assemble_preserves_every_frozen_section_bytes_and_original_connections(self):
        baseline_metadata = _load_json(PREPARED_A / "input-canonical.json")
        baseline_source = (PREPARED_A / "source-text.txt").read_bytes()

        for key in ("sourceScopes", "readingItems", "handoffTasks", "connections", "navigation"):
            self.assertEqual(baseline_metadata[key], self.metadata[key], key)

        self.assertEqual(
            _source_sections(baseline_source),
            _source_sections(self.source.encode("utf-8")),
        )
        self.assertEqual(len(baseline_source), len(self.source.encode("utf-8")))
        self.assertTrue(self.coverage)

    def test_schema_for_exposes_legal_a_b_c_roots_without_an_a_global_catalog(self):
        a = _a_answer(self.metadata)
        derived_a = self.adapter.derive_a(a, self.metadata)
        b = _b_answer(self.metadata, derived_a)
        schemas = {
            "A": self.adapter.schema_for("A", self.metadata),
            "B": self.adapter.schema_for("B", self.metadata, prior=a),
            "C": self.adapter.schema_for(
                "C",
                self.metadata,
                prior={"A": a, "B": b},
            ),
        }
        for stage, schema in schemas.items():
            self.assertEqual("object", schema["type"], stage)
            self.assertEqual(
                {"A": A_REQUIRED, "B": B_REQUIRED, "C": C_REQUIRED}[stage],
                set(schema["required"]),
                stage,
            )
            self.assertFalse(schema.get("additionalProperties", True), stage)
        self.assertNotIn("entities", schemas["A"]["properties"])
        self.assertIn("scopeObservations", schemas["A"]["properties"])
        self.assertIn("readingReviews", schemas["A"]["properties"])

    def test_a_contains_only_independent_scope_observations_and_exact_reading_reviews(self):
        answer = _a_answer(self.metadata)
        self.assertEqual(
            {scope["scopeRef"] for scope in self.metadata["sourceScopes"]},
            set(answer["scopeObservations"]),
        )
        self.assertEqual(
            {item["readingItemRef"] for item in self.metadata["readingItems"]},
            set(answer["readingReviews"]),
        )
        self.assertNotIn("entities", answer)
        self.assertEqual([], self.adapter.check("A", answer, self.metadata))

    def test_a_subject_has_all_local_fields_and_technical_reading_no_subject_is_allowed(self):
        schema = self.adapter.schema_for("A", self.metadata)
        self.assertEqual(
            {
                "businessLabel",
                "meaning",
                "scopeLevel",
                "responsibility",
                "typeConditions",
                "identityHandling",
                "behavior",
                "factIndices",
                "limitations",
            },
            set(schema["$defs"]["subject"]["required"]),
        )
        technical_scope = next(
            scope["scopeRef"]
            for scope in self.metadata["sourceScopes"]
            if scope["role"] == "READING"
            and next(
                item["kind"]
                for item in self.metadata["readingItems"]
                if item["readingItemRef"] == scope["readingItemRef"]
            )
            == "BACKEND_OPERATION"
        )
        answer = _a_answer(self.metadata)
        self.assertEqual("NO_SUBJECT", answer["scopeObservations"][technical_scope]["status"])
        self.assertEqual([], self.adapter.check("A", answer, self.metadata))

    def test_a_observed_subject_without_fact_indices_is_rejected(self):
        answer = _a_answer(self.metadata)
        scope_ref = _first_business_scope(self.metadata)
        answer["scopeObservations"][scope_ref]["subjects"][0]["factIndices"] = []
        kinds = _error_kinds(self, self.adapter.check("A", answer, self.metadata))
        self.assertTrue(
            kinds
            & {
                "OBSERVED_SUBJECT_WITHOUT_FACTS",
                "SUBJECT_FACT_INDICES_REQUIRED",
                "SUBJECT_WITHOUT_FACT_INDICES",
            },
            kinds,
        )

    def test_a_business_source_without_a_subject_is_rejected(self):
        answer = _a_answer(self.metadata)
        source_scope = next(
            scope["scopeRef"]
            for scope in self.metadata["sourceScopes"]
            if scope["role"] == "SOURCE"
        )
        answer["scopeObservations"][source_scope] = {
            "status": "NO_SUBJECT",
            "subjects": [],
            "participants": [],
            "reason": "故意遗漏来源主体。",
            "gaps": [],
        }
        kinds = _error_kinds(self, self.adapter.check("A", answer, self.metadata))
        self.assertTrue(kinds & {"SOURCE_NO_SUBJECT", "SOURCE_WITHOUT_SUBJECT"}, kinds)

    def test_a_allows_independent_multiple_subjects_with_distinct_positions(self):
        answer = _a_answer(self.metadata)
        scope_ref = _first_business_scope(self.metadata)
        answer["scopeObservations"][scope_ref]["subjects"].append(
            _subject(scope_ref, answer["scopeObservations"][scope_ref]["subjects"][0]["factIndices"], "#2")
        )
        self.assertEqual([], self.adapter.check("A", answer, self.metadata))
        derived = self.adapter.derive_a(answer, self.metadata)
        ids = derived["scopeSubjects"][scope_ref]
        self.assertEqual(2, len(ids))
        self.assertEqual(2, len(set(ids)))

    def test_derive_a_assigns_l_ids_in_scope_subject_order_and_preserves_each_name(self):
        answer = _a_answer(self.metadata)
        scope_ref = _first_business_scope(self.metadata)
        answer["scopeObservations"][scope_ref]["subjects"][0]["businessLabel"] = "本scope唯一名称"
        derived = self.adapter.derive_a(answer, self.metadata)
        expected_subjects = [
            subject
            for scope in self.metadata["sourceScopes"]
            for subject in answer["scopeObservations"][scope["scopeRef"]]["subjects"]
        ]
        self.assertEqual(
            [f"L{index}" for index in range(1, len(expected_subjects) + 1)],
            [entity["localId"] for entity in derived["entities"]],
        )
        for entity, subject in zip(derived["entities"], expected_subjects):
            self.assertEqual(subject["businessLabel"], entity["name"])
            self.assertEqual(subject["meaning"], entity["definition"]["meaning"])
        self.assertEqual(
            [derived["entities"][0]["localId"]],
            derived["scopeSubjects"][scope_ref],
        )

    def test_b_has_five_ontology_classes_and_source_assertions_without_program_ids(self):
        a = _a_answer(self.metadata)
        derived_a = self.adapter.derive_a(a, self.metadata)
        b = _b_answer(self.metadata, derived_a)
        self.assertEqual(set(B_ONTOLOGY), set(b["ontology"]))
        self.assertEqual(set(B_ONTOLOGY), set(b["categoryDisposition"]))
        self.assertEqual([], self.adapter.check("B", b, self.metadata, prior=a))
        for result in b["handoffResults"].values():
            for assertion in result["assertions"]:
                self.assertNotIn("localId", assertion)
                self.assertNotIn("fromEntityRef", assertion)
                self.assertNotIn("toEntityRef", assertion)
                self.assertIn(assertion["direction"], {"CURRENT_TO_SOURCE", "SOURCE_TO_CURRENT"})

    def test_b_established_assertion_without_fact_indices_is_rejected(self):
        a = _a_answer(self.metadata)
        derived_a = self.adapter.derive_a(a, self.metadata)
        b = _b_answer(self.metadata, derived_a)
        task = _first_handoff(self.metadata)
        b["handoffResults"][task["sourceScopeRef"]]["assertions"][0]["factIndices"] = []
        kinds = _error_kinds(self, self.adapter.check("B", b, self.metadata, prior=a))
        self.assertTrue(
            kinds
            & {
                "ESTABLISHED_ASSERTION_WITHOUT_FACTS",
                "HANDOFF_ASSERTION_WITHOUT_FACTS",
                "ASSERTION_FACT_INDICES_REQUIRED",
            },
            kinds,
        )

    def test_derive_b_appends_additional_entities_after_the_complete_a_directory(self):
        a = _a_answer(self.metadata)
        derived_a = self.adapter.derive_a(a, self.metadata)
        b = _b_answer(self.metadata, derived_a)
        additional = {
            "localId": "L_PARENT",
            "name": "公共父层候选",
            "definition": {
                "meaning": "仅由真实来源事实支持的公共父层。",
                "modelingKind": "GENERAL",
                "factIndices": [0],
            },
            "sourceScopeRefs": [_first_business_scope(self.metadata)],
        }
        b["additionalEntities"].append(additional)
        derived_b = self.adapter.derive_b(a, b, self.metadata)
        self.assertEqual(derived_a["entities"], derived_b["entities"][: len(derived_a["entities"])])
        self.assertEqual(additional, derived_b["entities"][-1])
        self.assertEqual(derived_a["scopeSubjects"], derived_b["scopeSubjects"])

    def test_same_type_correspondence_cannot_merge_or_forward_local_definitions(self):
        a = _a_answer(self.metadata)
        derived_a = self.adapter.derive_a(a, self.metadata)
        b = _b_answer(self.metadata, derived_a)
        first_two = [entity["localId"] for entity in derived_a["entities"][:2]]
        b["sameTypeCorrespondences"] = [
            {
                "leftEntityRef": first_two[0],
                "rightEntityRef": first_two[1],
                "reason": "两个用途中的直接同型建议。",
                "factIndices": [0],
            }
        ]
        self.assertEqual([], self.adapter.check("B", b, self.metadata, prior=a))
        derived_b = self.adapter.derive_b(a, b, self.metadata)
        self.assertEqual(derived_a["entities"], derived_b["entities"][: len(derived_a["entities"])])

        forwarded = copy.deepcopy(b)
        forwarded["sameTypeCorrespondences"][0]["decision"] = "SAME_ENTITY"
        kinds = _error_kinds(self, self.adapter.check("B", forwarded, self.metadata, prior=a))
        self.assertTrue(kinds & {"SAME_ENTITY_FORWARDING", "INVALID_CORRESPONDENCE"}, kinds)

    def test_b_rejects_undefined_ids_and_parent_entity_as_concrete_handoff_endpoint(self):
        a = _a_answer(self.metadata)
        derived_a = self.adapter.derive_a(a, self.metadata)
        b = _b_answer(self.metadata, derived_a)

        unknown_relation = copy.deepcopy(b)
        unknown_relation["ontology"]["relations"][0]["fromEntityRef"] = "L_MISSING"
        kinds = _error_kinds(self, self.adapter.check("B", unknown_relation, self.metadata, prior=a))
        self.assertTrue(kinds & {"UNKNOWN_ENTITY_REF", "UNDEFINED_ENTITY_ID"}, kinds)

        parent_endpoint = copy.deepcopy(b)
        task = _first_handoff(self.metadata)
        parent_endpoint["additionalEntities"].append(
            {
                "localId": "L_PARENT",
                "name": "父型替代",
                "definition": {"meaning": "公共父型", "modelingKind": "GENERAL", "factIndices": [0]},
                "sourceScopeRefs": [task["currentScopeRef"]],
            }
        )
        parent_endpoint["handoffResults"][task["sourceScopeRef"]]["assertions"][0][
            "currentSubjectRef"
        ] = "L_PARENT"
        kinds = _error_kinds(self, self.adapter.check("B", parent_endpoint, self.metadata, prior=a))
        self.assertTrue(
            kinds & {"HANDOFF_ENDPOINT_NOT_LOCAL", "INVALID_HANDOFF_ENDPOINT", "UNKNOWN_HANDOFF_SUBJECT"},
            kinds,
        )

    def test_unique_source_task_gets_fixed_endpoints_and_automatic_relation_id(self):
        a = _a_answer(self.metadata)
        derived_a = self.adapter.derive_a(a, self.metadata)
        b = _b_answer(self.metadata, derived_a)
        derived_b = self.adapter.derive_b(a, b, self.metadata)
        task = _first_handoff(self.metadata)
        current_id = derived_a["scopeSubjects"][task["currentScopeRef"]][0]
        source_id = derived_a["scopeSubjects"][task["sourceScopeRef"]][0]
        model_ids = {record["localId"] for record in b["ontology"]["relations"]}
        generated = [
            relation
            for relation in derived_b["relations"]
            if relation["localId"] not in model_ids
            and {relation.get("fromEntityRef"), relation.get("toEntityRef")} == {current_id, source_id}
        ]
        self.assertEqual(1, len(generated))
        self.assertTrue(generated[0]["localId"])
        self.assertEqual(current_id, generated[0]["fromEntityRef"])
        self.assertEqual(source_id, generated[0]["toEntityRef"])

    def test_source_to_current_direction_reverses_automatic_relation_endpoints(self):
        a = _a_answer(self.metadata)
        derived_a = self.adapter.derive_a(a, self.metadata)
        b = _b_answer(self.metadata, derived_a)
        task = _first_handoff(self.metadata)
        b["handoffResults"][task["sourceScopeRef"]]["assertions"][0]["direction"] = "SOURCE_TO_CURRENT"
        derived_b = self.adapter.derive_b(a, b, self.metadata)
        current_id = derived_a["scopeSubjects"][task["currentScopeRef"]][0]
        source_id = derived_a["scopeSubjects"][task["sourceScopeRef"]][0]
        generated = [
            relation
            for relation in derived_b["relations"]
            if relation.get("fromEntityRef") == source_id and relation.get("toEntityRef") == current_id
        ]
        self.assertTrue(generated, derived_b["relations"])

    def test_multi_subject_handoff_requires_explicit_current_and_source_selection(self):
        a = _a_answer(self.metadata)
        task = _first_handoff(self.metadata)
        current_scope = task["currentScopeRef"]
        first_subject = a["scopeObservations"][current_scope]["subjects"][0]
        a["scopeObservations"][current_scope]["subjects"].append(
            _subject(current_scope, first_subject["factIndices"], "#2")
        )
        derived_a = self.adapter.derive_a(a, self.metadata)
        b = _b_answer(self.metadata, derived_a)
        assertion = b["handoffResults"][task["sourceScopeRef"]]["assertions"][0]
        kinds = _error_kinds(self, self.adapter.check("B", b, self.metadata, prior=a))
        self.assertTrue(kinds & {"AMBIGUOUS_HANDOFF_ENDPOINT", "HANDOFF_SUBJECT_SELECTION_REQUIRED"}, kinds)

        derived_without_choice = self.adapter.derive_b(a, b, self.metadata)
        source_id = derived_a["scopeSubjects"][task["sourceScopeRef"]][0]
        current_ids = set(derived_a["scopeSubjects"][current_scope])
        self.assertFalse(
            any(
                relation.get("fromEntityRef") in current_ids
                and relation.get("toEntityRef") == source_id
                for relation in derived_without_choice["relations"]
                if relation["localId"] not in {"REL_MODEL"}
            )
        )

        assertion["currentSubjectRef"] = derived_a["scopeSubjects"][current_scope][1]
        self.assertEqual([], self.adapter.check("B", b, self.metadata, prior=a))
        derived_with_choice = self.adapter.derive_b(a, b, self.metadata)
        self.assertTrue(
            any(
                relation.get("fromEntityRef") == assertion["currentSubjectRef"]
                and relation.get("toEntityRef") == source_id
                for relation in derived_with_choice["relations"]
            )
        )

    def test_c_root_reuses_four_classes_and_seven_auxiliary_contracts(self):
        a = _a_answer(self.metadata)
        b = _b_answer(self.metadata, self.adapter.derive_a(a, self.metadata))
        c = _c_answer(self.metadata)
        schema = self.adapter.schema_for("C", self.metadata, prior={"A": a, "B": b})
        self.assertEqual(C_REQUIRED, set(schema["required"]))
        self.assertEqual(set(C_ONTOLOGY), set(c["ontology"]))
        self.assertEqual(
            {
                "conditions",
                "sourceBindings",
                "valueStages",
                "quantityComparisons",
                "valueSummaries",
                "orderingClaims",
                "unknowns",
                "correctionRequests",
            },
            set(c) - {"taskRef", "stage", "ontology", "categoryDisposition"},
        )
        self.assertEqual([], self.adapter.check("C", c, self.metadata, prior={"A": a, "B": b}))

    def test_c_requires_actual_a_and_b_prior_records(self):
        a = _a_answer(self.metadata)
        b = _b_answer(self.metadata, self.adapter.derive_a(a, self.metadata))
        c = _c_answer(self.metadata)
        kinds = _error_kinds(self, self.adapter.check("C", c, self.metadata))
        self.assertTrue(kinds & {"MISSING_PRIOR_STAGE", "PRIOR_STAGE_REQUIRED"}, kinds)
        self.assertEqual([], self.adapter.check("C", c, self.metadata, prior={"A": a, "B": b}))

    def test_c_rejects_a_reference_to_the_wrong_category(self):
        a = _a_answer(self.metadata)
        b = _b_answer(self.metadata, self.adapter.derive_a(a, self.metadata))
        c = _c_with_measure(self.metadata)
        c["ontology"]["rules"] = [{"localId": "RULE1", "conditionRefs": ["M1"]}]
        c["categoryDisposition"]["rules"] = {
            "status": "PROVIDED",
            "reason": "本测试故意提交错误类型引用。",
        }
        kinds = _error_kinds(self, self.adapter.check("C", c, self.metadata, prior={"A": a, "B": b}))
        self.assertTrue(kinds & {"WRONG_TYPED_REF", "UNDEFINED_TYPED_REF", "WRONG_REFERENCE_CATEGORY"}, kinds)

    def test_c_requires_exactly_one_value_summary_for_each_measure(self):
        a = _a_answer(self.metadata)
        b = _b_answer(self.metadata, self.adapter.derive_a(a, self.metadata))
        c = _c_with_measure(self.metadata)
        c["valueSummaries"] = []
        kinds = _error_kinds(self, self.adapter.check("C", c, self.metadata, prior={"A": a, "B": b}))
        self.assertTrue(kinds & {"VALUE_SUMMARY_COVERAGE", "MISSING_VALUE_SUMMARY"}, kinds)

        c["valueSummaries"] = [
            {
                "quantityRef": "M1",
                "sourceFactIndices": [0],
                "stageRefs": [],
                "staticGaps": [],
                "staticStatus": "COMPLETE_WITHIN_PROVIDED_SCOPE",
                "summary": "重复摘要。",
            },
            copy.deepcopy(c["valueSummaries"][0]) if c["valueSummaries"] else {
                "quantityRef": "M1",
                "sourceFactIndices": [0],
                "stageRefs": [],
                "staticGaps": [],
                "staticStatus": "COMPLETE_WITHIN_PROVIDED_SCOPE",
                "summary": "重复摘要。",
            },
        ]
        kinds = _error_kinds(self, self.adapter.check("C", c, self.metadata, prior={"A": a, "B": b}))
        self.assertTrue(kinds & {"VALUE_SUMMARY_COVERAGE", "DUPLICATE_VALUE_SUMMARY"}, kinds)

    def test_check_returns_typed_error_for_unknown_stage(self):
        kinds = _error_kinds(self, self.adapter.check("D", {}, self.metadata))
        self.assertIn("UNKNOWN_STAGE", kinds)

    def test_verify_frozen_stage_rejects_dependency_sha_drift(self):
        with tempfile.TemporaryDirectory() as temporary:
            directory = Path(temporary)
            _write_frozen_stage_fixture(directory)
            request = directory / "request.txt"
            request.write_bytes(request.read_bytes() + b"drift")
            _assert_rejected(
                self,
                lambda: self.adapter.verify_frozen_stage(directory),
            )

    def test_verify_frozen_stage_rejects_each_preflight_sha_drift(self):
        for field in ("freezeSHA256", "requestSHA256", "schemaSHA256"):
            with self.subTest(field=field):
                with tempfile.TemporaryDirectory() as temporary:
                    directory = Path(temporary)
                    preflight = _write_frozen_stage_fixture(directory)
                    preflight[field] = "0" * 64
                    (directory / "preflight.json").write_text(
                        json.dumps(preflight, ensure_ascii=False, sort_keys=True),
                        encoding="utf-8",
                    )
                    _assert_rejected(
                        self,
                        lambda: self.adapter.verify_frozen_stage(directory),
                    )


if __name__ == "__main__":
    unittest.main()
