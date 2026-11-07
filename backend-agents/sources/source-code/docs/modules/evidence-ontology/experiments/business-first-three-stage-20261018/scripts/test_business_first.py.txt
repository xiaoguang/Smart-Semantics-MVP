"""RED contract tests for the private business-first three-stage experiment."""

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
SOURCE_ROOT = HERE.parents[1]
ADAPTER_PATH = HERE / "adapter.py"
OLD_TEST_PATH = SOURCE_ROOT / ".workspace" / "local-first-three-stage-20261018" / "test_local_first.py"


def _load_module(test_case: unittest.TestCase, name: str, path: Path):
    test_case.assertTrue(path.is_file(), f"RED: missing {name}: {path}")
    spec = importlib.util.spec_from_file_location(name, path)
    test_case.assertIsNotNone(spec)
    assert spec is not None
    test_case.assertIsNotNone(spec.loader)
    assert spec.loader is not None
    module = importlib.util.module_from_spec(spec)
    try:
        spec.loader.exec_module(module)
    except Exception as exc:  # pragma: no cover - target RED diagnostic
        test_case.fail(f"RED: {name} could not initialize: {exc!r}")
    return module


def _load_adapter(test_case: unittest.TestCase):
    adapter = _load_module(test_case, "business-first adapter.py", ADAPTER_PATH)
    for name in (
        "assemble",
        "visible",
        "legacy",
        "schema_for",
        "derive_a",
        "check",
        "work_tasks",
        "verify_frozen_stage",
    ):
        test_case.assertTrue(callable(getattr(adapter, name, None)), "RED: missing API " + name)
    return adapter


def _sha256(path: Path) -> str:
    return hashlib.sha256(path.read_bytes()).hexdigest()


def _source_sections(raw: bytes) -> dict[str, bytes]:
    """Split frozen source without decoding or normalizing line endings."""

    headings = list(re.finditer(rb"(?m)^\r?\n## ([A-Za-z0-9_]+) \[", raw))
    return {
        match.group(1).decode("ascii"): raw[
            match.start() : headings[index + 1].start()
            if index + 1 < len(headings)
            else len(raw)
        ]
        for index, match in enumerate(headings)
    }


def _first_handoff(metadata: dict) -> dict:
    return metadata["handoffTasks"][0]


def _legacy_a(old_tests, metadata: dict, with_skeleton: bool = True) -> dict:
    answer = old_tests._a_answer(metadata)
    if not with_skeleton:
        return answer
    task = _first_handoff(metadata)
    current_scope = task["currentScopeRef"]
    source_scope = task["sourceScopeRef"]
    current_observation = answer["scopeObservations"][current_scope]
    source_observation = answer["scopeObservations"][source_scope]
    current_facts = current_observation["subjects"][0]["factIndices"]
    source_facts = source_observation["subjects"][0]["factIndices"]
    answer["businessProcessSkeletons"] = [
        {
            "name": "当前用途到来源用途的业务流程",
            "goal": "在当前用途完成选择并由真实来源用途承接保存。",
            "steps": [
                {
                    "action": "当前用途选择业务主体",
                    "result": "得到当前用途的具体局部结果",
                    "subjectUse": {"scopeRef": current_scope, "subjectIndex": 0},
                    "factIndices": current_facts[:1],
                },
                {
                    "action": "来源用途承接业务数据",
                    "result": "得到来源用途的具体局部结果",
                    "subjectUse": {"scopeRef": source_scope, "subjectIndex": 0},
                    "factIndices": source_facts[:1],
                },
            ],
            "handoffs": [
                {
                    "handoffTaskRef": source_scope,
                    "sourceStepIndex": 1,
                    "currentStepIndex": 0,
                    "optionality": "REQUIRED",
                    "meaning": "当前用途把真实业务结果交给来源用途。",
                    "factIndices": sorted(set(current_facts[:1] + source_facts[:1])),
                }
            ],
            "bridges": [],
            "boundaries": ["流程边界由当前用途和来源用途的真实 scope 保持。"],
            "unresolved": [],
        }
    ]
    return answer


def _b_answer(metadata: dict, tasks: list[dict]) -> dict:
    """Minimal legacy-shaped B answer for owner/provenance negative checks."""

    owner = tasks[0]["taskRef"]
    handoff = _first_handoff(metadata)
    assertion = {
        "referenceOwnerRole": "SOURCE",
        "optionality": "UNKNOWN",
        "selectionFactIndices": [0],
        "assignmentFactIndices": [0],
        "persistenceFactIndices": [0],
        "meaning": "来源用途持有保存引用。",
        "factIndices": [0],
    }
    record = {
        "localId": "B1",
        "ownerTaskRef": owner,
        "targetObjectRef": None,
        "factIndices": [0],
    }
    relation = {
        "localId": "B_REL1",
        "ownerTaskRef": owner,
        "fromEntityRef": "L1",
        "toEntityRef": "L1",
        "factIndices": [0],
    }
    process = {
        "localId": "B_PROC1",
        "ownerTaskRef": owner,
        "skeletonRef": "P1",
        "factIndices": [0],
    }
    return {
        "taskRef": metadata["task"]["taskRef"],
        "stage": "BUSINESS_AND_HANDOFFS",
        "ontology": {
            "identityCandidates": [copy.deepcopy(record)],
            "properties": [copy.deepcopy(record)],
            "relations": [relation],
            "actions": [copy.deepcopy(record)],
            "processes": [process],
            "rules": [copy.deepcopy(record)],
        },
        "handoffResults": {
            handoff["sourceScopeRef"]: {
                "decision": "ESTABLISHED",
                "assertions": [assertion],
                "reason": "真实来源任务的保存引用。",
                "factIndices": [0],
            }
        },
        "businessProcessSkeletons": [],
        "unknowns": [],
        "correctionRequests": [],
        "categoryDisposition": {
            category: {"status": "PROVIDED", "reason": "本测试提供最小合同记录。"}
            for category in (
                "identityCandidates",
                "properties",
                "relations",
                "actions",
                "processes",
                "rules",
            )
        },
    }


def _c_answer(metadata: dict) -> dict:
    return {
        "taskRef": metadata["task"]["taskRef"],
        "stage": "RULES_AND_CALCULATIONS",
        "ontology": {category: [] for category in ("dimensions", "measures", "metrics")},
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
            for category in ("dimensions", "measures", "metrics")
        },
    }


def _find_property_schemas(value, property_name: str):
    found = []
    if isinstance(value, dict):
        properties = value.get("properties")
        if isinstance(properties, dict) and property_name in properties:
            found.append(value)
        for child in value.values():
            found.extend(_find_property_schemas(child, property_name))
    elif isinstance(value, list):
        for child in value:
            found.extend(_find_property_schemas(child, property_name))
    return found


def _write_reopen_fixture(directory: Path) -> tuple[Path, Path]:
    stage = directory / "A"
    stage.mkdir()
    request = stage / "request.txt"
    schema = stage / "response-schema.json"
    response = stage / "response.txt"
    events = stage / "events.jsonl"
    request.write_bytes(b"frozen request\r\n")
    schema.write_bytes(b'{"type":"object"}\n')
    response.write_bytes(b'{"stage":"A"}\n')
    events.write_text(
        json.dumps(
            {
                "type": "item.completed",
                "item": {
                    "type": "agent_message",
                    "text": response.read_bytes().decode().strip(),
                },
            },
            ensure_ascii=False,
        )
        + "\n",
        encoding="utf-8",
    )
    freeze = stage / "freeze.json"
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
    (stage / "preflight.json").write_text(
        json.dumps(preflight, sort_keys=True), encoding="utf-8"
    )
    (stage / "run.json").write_text(
        json.dumps(
            {
                "stage": "A",
                "state": "COMPLETED",
                "status": "COMPLETED",
                "exitCode": 0,
                "responseSHA256": _sha256(response),
                "rawResponseSHA256": _sha256(response),
                "eventsSHA256": _sha256(events),
                "eventsSeal": _sha256(events),
            },
            sort_keys=True,
        ),
        encoding="utf-8",
    )
    return stage, response


def _assert_rejected(test_case: unittest.TestCase, operation) -> None:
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
    test_case.fail(f"expected rejection, got {result!r}")


class BusinessFirstThreeStageContractTests(unittest.TestCase):
    def setUp(self) -> None:
        self.adapter = _load_adapter(self)
        old_tests = _load_module(self, "old local-first test fixture", OLD_TEST_PATH)
        self.legacy_meta, self.source, self.coverage = self.adapter.assemble()
        self.legacy_answer = _legacy_a(old_tests, self.legacy_meta)

    def test_assemble_returns_legacy_navigation_and_exact_source_bytes(self):
        self.assertIsInstance(self.legacy_meta["navigation"]["rows"], list)
        self.assertTrue(self.legacy_meta["navigation"]["rows"])
        self.assertIsInstance(self.source, str)
        self.assertTrue(self.coverage)
        baseline = (
            SOURCE_ROOT
            / ".workspace"
            / "local-first-three-stage-20261018"
            / "business"
            / "A"
            / "source-text.txt"
        ).read_bytes()
        self.assertEqual(baseline, self.source.encode("utf-8"))
        static_source = (
            SOURCE_ROOT
            / ".workspace"
            / "static-semantics-thin-20261018"
            / "prepared"
            / "A"
            / "source-text.txt"
        ).read_bytes()
        self.assertEqual(_source_sections(baseline), _source_sections(static_source))

    def test_visible_fact_refs_and_navigation_namespace_round_trip_to_legacy(self):
        visible_meta = self.adapter.visible(self.legacy_meta)
        rows = visible_meta["navigation"]["rows"]
        self.assertIsInstance(rows, dict)
        self.assertEqual([f"F{i}" for i in range(len(rows))], list(rows))
        self.assertEqual(self.legacy_meta, self.adapter.legacy(visible_meta))

        probe = {
            "factIndices": [0, 3],
            "anchorFactIndex": 4,
            "observationExitFactIndices": [5],
            "nested": {"toFactIndices": [6]},
        }
        visible = self.adapter.visible(probe)
        self.assertEqual(["F0", "F3"], visible["factRefs"])
        self.assertEqual("F4", visible["anchorFactRef"])
        self.assertEqual(["F5"], visible["observationExitFactRefs"])
        self.assertEqual(["F6"], visible["nested"]["toFactRefs"])
        self.assertNotIn("factIndices", visible)
        self.assertEqual(probe, self.adapter.legacy(visible))

    def test_visible_preserves_body_b_numbers_and_has_one_global_fact_namespace(self):
        visible_meta = self.adapter.visible(self.legacy_meta)
        body_refs = set(self.coverage)
        self.assertTrue(body_refs)
        self.assertTrue(all(ref.startswith("B") for ref in body_refs))
        self.assertEqual(len(body_refs), len(set(body_refs)))
        fact_keys = list(visible_meta["navigation"]["rows"])
        self.assertEqual(len(fact_keys), len(set(fact_keys)))
        self.assertEqual(fact_keys, [f"F{i}" for i in range(len(fact_keys))])

    def test_a_schema_keeps_old_scope_contract_and_adds_process_skeletons(self):
        schema = self.adapter.schema_for("A", self.legacy_meta)
        self.assertIn("scopeObservations", schema["properties"])
        self.assertIn("readingReviews", schema["properties"])
        self.assertIn("unknowns", schema["properties"])
        self.assertIn("businessProcessSkeletons", schema["properties"])
        encoded_schema = json.dumps(schema, ensure_ascii=False)
        self.assertIn("factRefs", encoded_schema)
        self.assertNotIn('"factIndices"', encoded_schema)

    def test_derive_a_preserves_old_local_observations_and_adds_one_real_process_skeleton(self):
        derived = self.adapter.derive_a(self.legacy_answer, self.legacy_meta)
        self.assertEqual(
            set(self.legacy_answer["scopeObservations"]),
            set(derived["scopeObservations"]),
        )
        self.assertEqual(
            set(self.legacy_answer["readingReviews"]),
            set(derived["readingReviews"]),
        )
        self.assertTrue(derived["businessProcessSkeletons"])
        skeleton = derived["businessProcessSkeletons"][0]
        self.assertEqual(
            {"name", "goal", "steps", "handoffs", "bridges", "boundaries", "unresolved"},
            set(skeleton),
        )
        self.assertTrue(all(step["subjectUse"]["scopeRef"] for step in skeleton["steps"]))
        self.assertEqual(
            skeleton["steps"][0]["subjectUse"],
            self.legacy_answer["businessProcessSkeletons"][0]["steps"][0]["subjectUse"],
        )
        program_skeletons = derived.get("skeletons")
        self.assertTrue(program_skeletons)
        program_skeleton = program_skeletons[0]
        self.assertEqual("P1", program_skeleton.get("localId", program_skeleton.get("skeletonRef")))
        self.assertTrue(
            any(
                isinstance(value, str) and re.fullmatch(r"L\d+", value)
                for step in program_skeleton.get("steps", [])
                for value in step.values()
            )
        )

    def test_a_process_handoff_uses_only_a_real_source_scope_and_matching_steps(self):
        derived = self.adapter.derive_a(self.legacy_answer, self.legacy_meta)
        task = _first_handoff(self.legacy_meta)
        skeleton = derived["businessProcessSkeletons"][0]
        handoff = skeleton["handoffs"][0]
        self.assertEqual(task["sourceScopeRef"], handoff["handoffTaskRef"])
        self.assertEqual(1, handoff["sourceStepIndex"])
        self.assertEqual(0, handoff["currentStepIndex"])
        self.assertIn(handoff["optionality"], {"OPTIONAL", "REQUIRED", "UNKNOWN"})
        self.assertTrue(handoff.get("factIndices") or handoff.get("factRefs"))

    def test_a_does_not_infer_a_bridge_when_scope_subjects_are_not_explicitly_merged(self):
        answer = copy.deepcopy(self.legacy_answer)
        answer["businessProcessSkeletons"][0]["bridges"] = []
        derived = self.adapter.derive_a(answer, self.legacy_meta)
        self.assertEqual([], derived["businessProcessSkeletons"][0]["bridges"])

    def test_a_check_rejects_unknown_skeleton_subject_index(self):
        answer = copy.deepcopy(self.legacy_answer)
        answer["businessProcessSkeletons"][0]["steps"][0]["subjectUse"]["subjectIndex"] = 999
        issues = self.adapter.check("A", answer, self.legacy_meta)
        self.assertTrue(issues)
        self.assertIn("UNKNOWN_SKELETON_SUBJECT", {issue.get("kind") for issue in issues})

    def test_a_check_rejects_handoff_step_pointing_at_wrong_scope(self):
        answer = copy.deepcopy(self.legacy_answer)
        answer["businessProcessSkeletons"][0]["handoffs"][0]["sourceStepIndex"] = 0
        issues = self.adapter.check("A", answer, self.legacy_meta)
        self.assertTrue(issues)
        self.assertIn("HANDOFF_SKELETON_ENDPOINT", {issue.get("kind") for issue in issues})

    def test_work_tasks_only_selects_current_and_source_business_type_subjects(self):
        tasks = self.adapter.work_tasks(self.legacy_answer, self.legacy_meta)
        self.assertTrue(tasks)
        derived = self.adapter.derive_a(self.legacy_answer, self.legacy_meta)
        entities = {entity["localId"]: entity for entity in derived["entities"]}
        for task in tasks:
            self.assertEqual({"taskRef", "entityRef", "originScopeRef"}, set(task))
            scope = next(s for s in self.legacy_meta["sourceScopes"] if s["scopeRef"] == task["originScopeRef"])
            self.assertIn(scope["role"], {"CURRENT", "SOURCE"})
            self.assertRegex(task["taskRef"], r"^D\d+$")
            entity = entities[task["entityRef"]]
            self.assertEqual(task["originScopeRef"], entity["originScopeRef"])
            subject = self.legacy_answer["scopeObservations"][task["originScopeRef"]]["subjects"][entity["subjectIndex"]]
            self.assertEqual("BUSINESS_TYPE", subject["scopeLevel"])

    def test_b_schema_requires_owner_task_and_excludes_global_object_owner_refs(self):
        tasks = self.adapter.work_tasks(self.legacy_answer, self.legacy_meta)
        schema = self.adapter.schema_for("B", self.legacy_meta, prior=self.legacy_answer)
        for category in (
            "identityCandidates",
            "properties",
            "relations",
            "actions",
            "processes",
            "rules",
        ):
            candidates = _find_property_schemas(schema, category)
            self.assertTrue(candidates, category)
        owner_schemas = _find_property_schemas(schema, "ownerTaskRef")
        self.assertTrue(owner_schemas)
        schema_text = json.dumps(schema, ensure_ascii=False)
        self.assertIn('"selectionFactRefs"', schema_text)
        self.assertIn('"assignmentFactRefs"', schema_text)
        self.assertIn('"persistenceFactRefs"', schema_text)
        self.assertNotIn('"direction"', schema_text)
        self.assertNotIn('"objectRef"', schema_text)
        self.assertNotIn('"ownerObjectRef"', schema_text)
        self.assertNotIn('"objectRefs"', schema_text)
        self.assertTrue(tasks)

    def test_c_schema_requires_actual_a_and_b_prior_and_excludes_rules(self):
        tasks = self.adapter.work_tasks(self.legacy_answer, self.legacy_meta)
        b_answer = _b_answer(self.legacy_meta, tasks)
        schema = self.adapter.schema_for(
            "C",
            self.legacy_meta,
            prior={"A": self.legacy_answer, "B": b_answer},
        )
        schema_text = json.dumps(schema, ensure_ascii=False)
        self.assertIn("dimensions", schema_text)
        self.assertIn("measures", schema_text)
        self.assertIn("metrics", schema_text)
        self.assertNotIn("rules", schema["properties"]["ontology"]["properties"])
        self.assertNotIn("rules", schema["properties"]["ontology"].get("required", []))
        self.assertNotIn("rules", schema["properties"]["categoryDisposition"]["properties"])
        _assert_rejected(
            self,
            lambda: self.adapter.schema_for(
                "C", self.legacy_meta, prior={"A": self.legacy_answer}
            ),
        )

    def test_b_check_rejects_identity_or_action_without_real_owner_task(self):
        tasks = self.adapter.work_tasks(self.legacy_answer, self.legacy_meta)
        answer = _b_answer(self.legacy_meta, tasks)
        answer["ontology"]["actions"][0].pop("ownerTaskRef")
        issues = self.adapter.check("B", answer, self.legacy_meta, prior=self.legacy_answer)
        self.assertTrue(issues)
        self.assertTrue(any(issue.get("kind") in {"OWNER_TASK_REQUIRED", "UNKNOWN_OWNER_TASK"} for issue in issues), issues)

    def test_b_check_rejects_global_object_reference_on_local_record(self):
        tasks = self.adapter.work_tasks(self.legacy_answer, self.legacy_meta)
        answer = _b_answer(self.legacy_meta, tasks)
        answer["ontology"]["properties"][0]["objectRef"] = "PARENT"
        issues = self.adapter.check("B", answer, self.legacy_meta, prior=self.legacy_answer)
        self.assertTrue(issues)
        self.assertTrue(any(issue.get("kind") in {"GLOBAL_OBJECT_REF", "OBJECT_OWNER_REF_FORBIDDEN"} for issue in issues), issues)

    def test_b_check_rejects_target_object_owned_by_a_different_task(self):
        tasks = self.adapter.work_tasks(self.legacy_answer, self.legacy_meta)
        self.assertGreaterEqual(len(tasks), 2)
        answer = _b_answer(self.legacy_meta, tasks)
        owner = tasks[0]["taskRef"]
        other_owner = tasks[1]["taskRef"]
        answer["additionalEntities"] = [
            {
                "localId": "DOBJ1",
                "ownerTaskRef": other_owner,
                "name": "另一任务附加对象",
                "definition": {"meaning": "只属于另一局部任务。", "factIndices": [0]},
            }
        ]
        answer["ontology"]["properties"][0]["targetObjectRef"] = "DOBJ1"
        answer["ontology"]["properties"][0]["ownerTaskRef"] = owner
        issues = self.adapter.check("B", answer, self.legacy_meta, prior=self.legacy_answer)
        self.assertTrue(issues)
        self.assertIn("INVALID_DETAIL_OWNER", {issue.get("kind") for issue in issues}, issues)

    def test_b_source_assertion_uses_reference_owner_role_and_three_nonempty_fact_sets(self):
        tasks = self.adapter.work_tasks(self.legacy_answer, self.legacy_meta)
        answer = _b_answer(self.legacy_meta, tasks)
        assertion = answer["handoffResults"][_first_handoff(self.legacy_meta)["sourceScopeRef"]]["assertions"][0]
        self.assertIn(assertion["referenceOwnerRole"], {"CURRENT", "SOURCE"})
        self.assertTrue(assertion["selectionFactIndices"])
        self.assertTrue(assertion["assignmentFactIndices"])
        self.assertTrue(assertion["persistenceFactIndices"])
        self.assertNotIn("direction", assertion)

    def test_b_check_rejects_direction_and_empty_selection_assignment_or_persistence_facts(self):
        tasks = self.adapter.work_tasks(self.legacy_answer, self.legacy_meta)
        answer = _b_answer(self.legacy_meta, tasks)
        assertion = answer["handoffResults"][_first_handoff(self.legacy_meta)["sourceScopeRef"]]["assertions"][0]
        assertion["direction"] = "CURRENT_TO_SOURCE"
        assertion["selectionFactIndices"] = []
        assertion["assignmentFactIndices"] = []
        assertion["persistenceFactIndices"] = []
        issues = self.adapter.check("B", answer, self.legacy_meta, prior=self.legacy_answer)
        self.assertTrue(issues)
        kinds = {issue.get("kind") for issue in issues}
        self.assertTrue(
            kinds
            & {
                "DIRECTION_NOT_ALLOWED",
                "REFERENCE_OWNER_ROLE_REQUIRED",
                "HANDOFF_FACT_REFS_REQUIRED",
                "PERSISTENCE_FACT_REFS_REQUIRED",
            },
            kinds,
        )

    def test_verify_frozen_stage_rejects_raw_response_sha_drift_after_send(self):
        with tempfile.TemporaryDirectory() as temporary:
            stage, response = _write_reopen_fixture(Path(temporary))
            response.write_bytes(response.read_bytes() + b"changed")
            _assert_rejected(self, lambda: self.adapter.verify_frozen_stage(stage))

    def test_verify_frozen_stage_rejects_events_seal_drift_after_send(self):
        with tempfile.TemporaryDirectory() as temporary:
            stage, _ = _write_reopen_fixture(Path(temporary))
            events = stage / "events.jsonl"
            events.write_bytes(events.read_bytes() + b'{"event":"changed"}\n')
            _assert_rejected(self, lambda: self.adapter.verify_frozen_stage(stage))

    def test_verify_frozen_stage_accepts_completed_zero_exit_with_matching_terminal_event(self):
        with tempfile.TemporaryDirectory() as temporary:
            stage, _ = _write_reopen_fixture(Path(temporary))
            result = self.adapter.verify_frozen_stage(stage)
            self.assertIn(result, (None, True))

    def test_verify_frozen_stage_rejects_completed_run_when_events_are_missing(self):
        with tempfile.TemporaryDirectory() as temporary:
            stage, _ = _write_reopen_fixture(Path(temporary))
            (stage / "events.jsonl").unlink()
            _assert_rejected(self, lambda: self.adapter.verify_frozen_stage(stage))

    def test_verify_frozen_stage_rejects_failed_nonzero_run_even_with_response(self):
        with tempfile.TemporaryDirectory() as temporary:
            stage, _ = _write_reopen_fixture(Path(temporary))
            run_path = stage / "run.json"
            run = json.loads(run_path.read_text(encoding="utf-8"))
            run["state"] = "FAILED"
            run["status"] = "FAILED"
            run["exitCode"] = 1
            run_path.write_text(json.dumps(run, sort_keys=True), encoding="utf-8")
            _assert_rejected(self, lambda: self.adapter.verify_frozen_stage(stage))


if __name__ == "__main__":
    unittest.main()
