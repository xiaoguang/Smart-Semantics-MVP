"""RED contract tests for the private entity/use two-stage experiment.

The experiment adapter is intentionally private and is expected to live beside
this file.  These tests use only a small neutral contract fixture: no frozen
source body, business answer, model call, network access, or customer data is
part of the input.  The fixture is deliberately smaller than the historical
Schema; ``check_contract`` must enforce the explicit cross-record rules while
remaining usable with this minimum dictionary shape.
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
TARGET_PATH = HERE / "experiment.py"

STAGE_A = "A"
STAGE_B = "B"
A_CATEGORIES = (
    "entities",
    "identityCandidates",
    "properties",
    "relations",
    "actions",
    "processes",
)
B_CATEGORIES = ("rules", "dimensions", "measures", "metrics")
B_AUXILIARY = (
    "conditions",
    "sourceBindings",
    "valueStages",
    "quantityComparisons",
    "valueSummaries",
    "orderingClaims",
    "unknowns",
)
OLD_SOURCE_PATH = HERE.parent / "static-semantics-thin-20261018" / "prepared" / "A" / "source-text.txt"


def _source_sections(raw: bytes) -> dict[str, bytes]:
    """Split a source packet without normalizing its newline bytes."""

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


def _write_preflight_fixture(directory: Path) -> None:
    request = directory / "request.txt"
    schema = directory / "response-schema.json"
    freeze = directory / "freeze.json"
    request.write_bytes(b"neutral frozen request\r\n")
    schema.write_bytes(b'{"type":"object"}\n')
    freeze.write_bytes(b'{"ready":true,"files":{}}\n')
    preflight = {
        "approvedForOneTask": True,
        "freezeSHA256": _sha256(freeze),
        "requestSHA256": _sha256(request),
        "schemaSHA256": _sha256(schema),
    }
    (directory / "preflight.json").write_text(
        json.dumps(preflight, ensure_ascii=False, sort_keys=True), encoding="utf-8"
    )


def _load_experiment(test_case: unittest.TestCase):
    """Load the private adapter with a useful RED failure while it is absent."""

    test_case.assertTrue(
        TARGET_PATH.is_file(),
        "RED: missing private experiment module .workspace/entity-use-two-stage-20261018/experiment.py",
    )
    specification = importlib.util.spec_from_file_location(
        "entity_use_two_stage_experiment", TARGET_PATH
    )
    test_case.assertIsNotNone(specification)
    assert specification is not None
    test_case.assertIsNotNone(specification.loader)
    assert specification.loader is not None
    module = importlib.util.module_from_spec(specification)
    try:
        specification.loader.exec_module(module)
    except Exception as exc:  # pragma: no cover - target RED diagnostic
        test_case.fail("RED: experiment.py could not initialize: %r" % (exc,))
    for name in ("assemble", "schema_for", "check_contract"):
        test_case.assertTrue(callable(getattr(module, name, None)), "RED: missing API " + name)
    return module


def _metadata() -> dict:
    """A neutral metadata packet with two business roles and one technical read."""

    return {
        "sourceScopes": [
            {
                "scopeRef": "scope.current",
                "role": "CURRENT",
                "readingItemRef": "reading.record",
            },
            {
                "scopeRef": "scope.source",
                "role": "SOURCE",
                "readingItemRef": "reading.record",
            },
            {
                "scopeRef": "scope.technical",
                "role": "READING",
                "readingItemRef": "reading.technical",
            },
        ],
        "handoffTasks": [
            {
                "sourceScopeRef": "scope.source",
                "currentScopeRef": "scope.current",
            }
        ],
        "readingItems": [
            {
                "readingItemRef": "reading.record",
                "kind": "BUSINESS",
            },
            {
                "readingItemRef": "reading.technical",
                "kind": "TECHNICAL",
            },
        ],
        "navigation": {
            "rows": [
                {"rowRef": "row.0"},
                {"rowRef": "row.1"},
                {"rowRef": "row.2"},
                {"rowRef": "row.3"},
                {"rowRef": "row.4"},
                {"rowRef": "row.5"},
            ]
        },
    }


def _a_answer() -> dict:
    """Return a valid minimum A answer using one neutral entity twice."""

    return {
        "entities": [
            {
                "localId": "entity.record",
                "name": "Neutral record",
                "definition": {
                    "modelingKind": "ENTITY",
                    "baseObjectRef": None,
                    "meaning": "a neutral independently handled record",
                },
            }
        ],
        "usageBindings": {
            "scope.current": {
                "decision": "BOUND",
                "entityRefs": ["entity.record"],
                "participantEntityRefs": [],
                "subjectAssertions": [
                    {
                        "entityRef": "entity.record",
                        "typeCondition": "neutral concrete type",
                        "factIndices": [0],
                    }
                ],
                "businessTypeName": "Neutral record",
                "typeLevel": "BUSINESS_TYPE",
                "reason": "the current use has a concrete neutral record",
                "factIndices": [0],
            },
            "scope.source": {
                "decision": "BOUND",
                "entityRefs": ["entity.record"],
                "participantEntityRefs": [],
                "subjectAssertions": [
                    {
                        "entityRef": "entity.record",
                        "typeCondition": "neutral source concrete type",
                        "factIndices": [1],
                    }
                ],
                "businessTypeName": "Neutral record",
                "typeLevel": "BUSINESS_TYPE",
                "reason": "the source use has the same concrete neutral record",
                "factIndices": [1],
            },
            "scope.technical": {
                "decision": "NO_BUSINESS_SUBJECT",
                "entityRefs": [],
                "participantEntityRefs": [],
                "subjectAssertions": [],
                "businessTypeName": "",
                "typeLevel": "COMMON_RECORD",
                "reason": "technical reading has no independent business subject",
                "factIndices": [2],
            },
        },
        "ontology": {
            "identityCandidates": [
                {
                    "localId": "identity.record-code",
                    "entityRef": "entity.record",
                    "factIndices": [0],
                }
            ],
            "properties": [
                {
                    "localId": "property.record-state",
                    "entityRef": "entity.record",
                    "factIndices": [0],
                }
            ],
            "relations": [
                {
                    "localId": "relation.record-link",
                    "fromEntityRef": "entity.record",
                    "toEntityRef": "entity.record",
                    "factIndices": [1],
                }
            ],
            "actions": [
                {
                    "localId": "action.record-save",
                    "entityRef": "entity.record",
                    "factIndices": [1],
                }
            ],
            "processes": [
                {
                    "localId": "process.record-flow",
                    "entityRef": "entity.record",
                    "factIndices": [1],
                }
            ],
        },
        "conditions": [
            {
                "localId": "condition.ready",
                "factIndices": [0],
            }
        ],
        "unknowns": [],
        "handoffResults": {
            "scope.source": {
                "decision": "ESTABLISHED",
                "relationRefs": ["relation.record-link"],
                "reason": "the neutral source handoff is represented by the relation",
                "factIndices": [1],
            }
        },
        "categoryDisposition": {
            category: "PROVIDED" for category in A_CATEGORIES
        },
    }


def _b_answer() -> dict:
    """Return a valid minimum B answer with all four classes and seven auxiliaries."""

    return {
        "ontology": {
            "rules": [
                {
                    "localId": "rule.validate",
                    "conditionRefs": ["condition.ready"],
                    "factIndices": [0],
                }
            ],
            "dimensions": [
                {
                    "localId": "dimension.scope",
                    "entityRefs": ["entity.record"],
                    "factIndices": [0],
                }
            ],
            "measures": [
                {
                    "localId": "measure.volume",
                    "entityRefs": ["entity.record"],
                    "operation": "SUM",
                    "operandRefs": ["property.record-state"],
                    "valueSummaryRef": "summary.volume",
                    "factIndices": [1],
                }
            ],
            "metrics": [
                {
                    "localId": "metric.ratio",
                    "operation": "DIVIDE",
                    "operandRefs": ["measure.volume", "measure.volume"],
                    "formula": {
                        "operation": "DIVIDE",
                        "operandRefs": ["measure.volume", "measure.volume"],
                    },
                    "factIndices": [1],
                }
            ],
        },
        "conditions": [],
        "sourceBindings": [
            {
                "localId": "binding.record",
                "useRef": "scope.current",
                "expression": "neutral input",
                "factIndices": [0],
            }
        ],
        "valueStages": [
            {
                "localId": "stage.record",
                "bindingRef": "binding.record",
                "useRef": "scope.current",
                "factIndices": [0],
            }
        ],
        "quantityComparisons": [
            {
                "localId": "comparison.record",
                "leftQuantityRef": "measure.volume",
                "rightQuantityRef": "measure.volume",
                "factIndices": [1],
            }
        ],
        "valueSummaries": [
            {
                "localId": "summary.volume",
                "quantityRef": "measure.volume",
                "summary": "neutral quantity summary",
                "factIndices": [1],
            }
        ],
        "orderingClaims": [
            {
                "localId": "ordering.record",
                "subjectRef": {
                    "taskRef": "T116",
                    "category": "measures",
                    "localId": "measure.volume",
                },
                "fromFactIndex": 0,
                "toFactIndex": 1,
                "factIndices": [1],
            }
        ],
        "unknowns": [],
        "correctionRequests": [],
    }


def _errors(test_case: unittest.TestCase, operation) -> list[dict]:
    """Call a checker and enforce the common error-dictionary contract."""

    try:
        result = operation()
    except Exception as exc:  # pragma: no cover - implementation diagnostic
        test_case.fail("check_contract raised instead of returning errors: %r" % (exc,))
    test_case.assertIsInstance(result, list)
    assert isinstance(result, list)
    for error in result:
        test_case.assertIsInstance(error, dict)
        test_case.assertIn("kind", error)
    return result


class EntityUseContractTest(unittest.TestCase):
    def setUp(self):
        self.experiment = _load_experiment(self)

    def test_assemble_exposes_minimum_frozen_metadata_shape(self):
        metadata, source_text, coverage = self.experiment.assemble()
        self.assertIsInstance(metadata, dict)
        self.assertIsInstance(source_text, str)
        self.assertTrue(source_text)
        self.assertIsInstance(coverage, (dict, list))
        for key in ("sourceScopes", "handoffTasks", "readingItems"):
            self.assertIn(key, metadata)
            self.assertIsInstance(metadata[key], list)
        for scope in metadata["sourceScopes"]:
            self.assertTrue(
                {"scopeRef", "role", "readingItemRef"}.issubset(scope), scope
            )
        scope_refs = {scope["scopeRef"] for scope in metadata["sourceScopes"]}
        for handoff in metadata["handoffTasks"]:
            self.assertTrue(
                {"sourceScopeRef", "currentScopeRef"}.issubset(handoff), handoff
            )
            self.assertIn(handoff["sourceScopeRef"], scope_refs)
            self.assertIn(handoff["currentScopeRef"], scope_refs)
        for reading in metadata["readingItems"]:
            self.assertIn("readingItemRef", reading)

    def test_assemble_preserves_each_frozen_source_section_bytes(self):
        _metadata, source_text, _coverage = self.experiment.assemble()
        expected = _source_sections(OLD_SOURCE_PATH.read_bytes())
        actual = _source_sections(source_text.encode("utf-8"))
        self.assertEqual(set(actual), set(expected))
        self.assertEqual(len(actual), len(expected))
        for section_ref, expected_bytes in expected.items():
            self.assertEqual(actual[section_ref], expected_bytes, section_ref)

    def test_verify_preflight_requires_approval_and_all_bound_artifact_hashes(self):
        verify = getattr(self.experiment, "verify_preflight", None)
        self.assertTrue(
            callable(verify),
            "RED: experiment.py must expose verify_preflight(directory)",
        )
        with tempfile.TemporaryDirectory(prefix="entity-use-preflight-") as raw:
            directory = Path(raw)
            _write_preflight_fixture(directory)
            self.assertTrue(verify(directory))

        for changed in ("request.txt", "response-schema.json", "freeze.json"):
            with self.subTest(changed=changed), tempfile.TemporaryDirectory(
                prefix="entity-use-preflight-drift-"
            ) as raw:
                directory = Path(raw)
                _write_preflight_fixture(directory)
                path = directory / changed
                path.write_bytes(path.read_bytes() + b"changed")
                self.assertFalse(verify(directory), changed)

        with tempfile.TemporaryDirectory(prefix="entity-use-preflight-missing-") as raw:
            directory = Path(raw)
            _write_preflight_fixture(directory)
            preflight_path = directory / "preflight.json"
            preflight = json.loads(preflight_path.read_text(encoding="utf-8"))
            preflight.pop("schemaSHA256")
            preflight_path.write_text(
                json.dumps(preflight, ensure_ascii=False, sort_keys=True),
                encoding="utf-8",
            )
            self.assertFalse(verify(directory), "missing schema binding")

        with tempfile.TemporaryDirectory(prefix="entity-use-preflight-unapproved-") as raw:
            directory = Path(raw)
            _write_preflight_fixture(directory)
            preflight_path = directory / "preflight.json"
            preflight = json.loads(preflight_path.read_text(encoding="utf-8"))
            preflight["approvedForOneTask"] = False
            preflight_path.write_text(
                json.dumps(preflight, ensure_ascii=False, sort_keys=True),
                encoding="utf-8",
            )
            self.assertFalse(verify(directory), "unapproved preflight")

    def test_schema_for_declares_a_and_b_minimum_roots_without_ajv(self):
        meta = _metadata()
        schema_a = self.experiment.schema_for(STAGE_A, copy.deepcopy(meta))
        schema_b = self.experiment.schema_for(
            STAGE_B, copy.deepcopy(meta), copy.deepcopy(_a_answer())
        )
        self.assertIsInstance(schema_a, dict)
        self.assertIsInstance(schema_b, dict)
        self.assertEqual(schema_a.get("type"), "object")
        self.assertEqual(schema_b.get("type"), "object")
        a_props = schema_a.get("properties", {})
        b_props = schema_b.get("properties", {})
        self.assertIn("entities", a_props)
        a_ontology_props = a_props.get("ontology", {}).get("properties", {})
        self.assertTrue(
            set(A_CATEGORIES) - {"entities"} <= set(a_ontology_props)
        )
        for field in (
            "usageBindings",
            "conditions",
            "unknowns",
            "handoffResults",
            "categoryDisposition",
        ):
            self.assertIn(field, a_props)
        usage_bindings_schema = a_props["usageBindings"]
        self.assertFalse(usage_bindings_schema.get("additionalProperties", True))
        usage_properties = usage_bindings_schema.get("properties", {})
        expected_scope_refs = {
            scope["scopeRef"] for scope in meta["sourceScopes"]
        }
        self.assertEqual(set(usage_properties), expected_scope_refs)
        self.assertTrue(all("$ref" in value for value in usage_properties.values()))
        usage_refs = {
            value["$ref"].split("/")[-1]
            for value in usage_properties.values()
        }
        self.assertEqual(len(usage_refs), 1)
        usage_item_schema = schema_a["$defs"][next(iter(usage_refs))]
        usage_required = set(usage_item_schema.get("required", ()))
        self.assertTrue(
            {"participantEntityRefs", "subjectAssertions"} <= usage_required
        )
        self.assertTrue(set(B_CATEGORIES).issubset(b_props.get("ontology", {}).get("properties", {})))
        for field in B_AUXILIARY + ("correctionRequests",):
            self.assertIn(field, b_props)

    def test_valid_a_is_concentrated_and_two_uses_point_directly_to_one_entity(self):
        meta = _metadata()
        answer = _a_answer()
        before_meta = copy.deepcopy(meta)
        before_answer = copy.deepcopy(answer)
        errors = _errors(
            self,
            lambda: self.experiment.check_contract(
                STAGE_A, answer, meta
            ),
        )
        self.assertEqual(errors, [])
        self.assertEqual(answer, before_answer)
        self.assertEqual(meta, before_meta)
        self.assertEqual(
            answer["usageBindings"]["scope.current"]["entityRefs"],
            answer["usageBindings"]["scope.source"]["entityRefs"],
        )
        self.assertNotIn("sameAs", answer)
        self.assertNotIn("sameAs", repr(answer))
        self.assertEqual(set(answer["categoryDisposition"]), set(A_CATEGORIES))
        self.assertEqual(
            {scope["role"] for scope in meta["sourceScopes"]},
            {"CURRENT", "SOURCE", "READING"},
        )

    def test_valid_b_has_four_concentrated_classes_and_can_reference_a_condition(self):
        meta = _metadata()
        a_answer = _a_answer()
        b_answer = _b_answer()
        errors = _errors(
            self,
            lambda: self.experiment.check_contract(
                STAGE_B, b_answer, meta, a_answer
            ),
        )
        self.assertEqual(errors, [])
        self.assertEqual(
            set(b_answer["ontology"]), set(B_CATEGORIES)
        )
        for field in B_AUXILIARY:
            self.assertIn(field, b_answer)
            self.assertIsInstance(b_answer[field], list)
        self.assertIn("condition.ready", b_answer["ontology"]["rules"][0]["conditionRefs"])

    def test_missing_or_extra_usage_is_rejected(self):
        meta = _metadata()
        missing = _a_answer()
        missing["usageBindings"].pop("scope.source")
        self.assertTrue(
            _errors(self, lambda: self.experiment.check_contract(STAGE_A, missing, meta)),
            "missing scope usage must be rejected",
        )

        extra = _a_answer()
        extra["usageBindings"]["scope.extra"] = copy.deepcopy(
            extra["usageBindings"]["scope.current"]
        )
        self.assertTrue(
            _errors(self, lambda: self.experiment.check_contract(STAGE_A, extra, meta)),
            "extra scope usage must be rejected",
        )

    def test_duplicate_and_cross_category_ids_are_rejected(self):
        meta = _metadata()
        duplicate_entity = _a_answer()
        duplicate_entity["entities"].append(copy.deepcopy(duplicate_entity["entities"][0]))
        self.assertTrue(
            _errors(
                self,
                lambda: self.experiment.check_contract(STAGE_A, duplicate_entity, meta),
            )
        )

        cross_category = _a_answer()
        cross_category["ontology"]["identityCandidates"][0]["localId"] = "entity.record"
        self.assertTrue(
            _errors(
                self,
                lambda: self.experiment.check_contract(STAGE_A, cross_category, meta),
            )
        )

    def test_bound_unknown_entity_and_specific_use_bound_to_general_are_rejected(self):
        meta = _metadata()
        unknown_entity = _a_answer()
        unknown_entity["usageBindings"]["scope.current"]["entityRefs"] = [
            "entity.missing"
        ]
        self.assertTrue(
            _errors(
                self,
                lambda: self.experiment.check_contract(STAGE_A, unknown_entity, meta),
            )
        )

        general = _a_answer()
        general["entities"][0]["definition"]["modelingKind"] = "GENERAL"
        self.assertTrue(
            _errors(
                self,
                lambda: self.experiment.check_contract(STAGE_A, general, meta),
            )
        )

    def test_entity_base_object_ref_must_be_null_or_a_real_entity(self):
        invalid = _a_answer()
        invalid["entities"][0]["definition"]["baseObjectRef"] = "reading.record"
        self.assertTrue(
            _errors(
                self,
                lambda: self.experiment.check_contract(
                    STAGE_A, invalid, _metadata()
                ),
            )
        )

    def test_a_unknown_subject_ref_uses_typed_entity_reference(self):
        valid = _a_answer()
        valid["unknowns"] = [
            {
                "localId": "unknown.entity",
                "subjectRef": {
                    "taskRef": "T116",
                    "category": "entities",
                    "localId": "entity.record",
                },
                "factIndices": [0],
            }
        ]
        self.assertEqual(
            _errors(
                self,
                lambda: self.experiment.check_contract(
                    STAGE_A, valid, _metadata()
                ),
            ),
            [],
        )

        wrong_category = copy.deepcopy(valid)
        wrong_category["unknowns"][0]["subjectRef"]["category"] = "objectTypes"
        self.assertTrue(
            _errors(
                self,
                lambda: self.experiment.check_contract(
                    STAGE_A, wrong_category, _metadata()
                ),
            )
        )

        unknown_entity = copy.deepcopy(valid)
        unknown_entity["unknowns"][0]["subjectRef"]["localId"] = "entity.missing"
        self.assertTrue(
            _errors(
                self,
                lambda: self.experiment.check_contract(
                    STAGE_A, unknown_entity, _metadata()
                ),
            )
        )

    def test_b_ordering_subject_ref_must_point_to_a_real_measure(self):
        valid = _b_answer()
        self.assertEqual(
            _errors(
                self,
                lambda: self.experiment.check_contract(
                    STAGE_B, valid, _metadata(), _a_answer()
                ),
            ),
            [],
        )
        invalid = copy.deepcopy(valid)
        invalid["orderingClaims"][0]["subjectRef"]["localId"] = "missing"
        self.assertTrue(
            _errors(
                self,
                lambda: self.experiment.check_contract(
                    STAGE_B, invalid, _metadata(), _a_answer()
                ),
            )
        )

    def test_role_definition_cannot_be_admitted_as_an_entity(self):
        invalid = _a_answer()
        invalid["entities"][0]["definition"]["modelingKind"] = "ROLE"
        self.assertTrue(
            _errors(
                self,
                lambda: self.experiment.check_contract(
                    STAGE_A, invalid, _metadata()
                ),
            )
        )

    def test_source_role_cannot_be_an_empty_or_no_subject_business_binding(self):
        meta = _metadata()
        isolated_role = _a_answer()
        isolated_role["usageBindings"]["scope.source"]["entityRefs"] = []
        self.assertTrue(
            _errors(
                self,
                lambda: self.experiment.check_contract(STAGE_A, isolated_role, meta),
            )
        )

        source_without_subject = _a_answer()
        source_without_subject["usageBindings"]["scope.source"].update(
            {
                "decision": "NO_BUSINESS_SUBJECT",
                "entityRefs": [],
                "businessTypeName": "",
                "typeLevel": "COMMON_RECORD",
            }
        )
        self.assertTrue(
            _errors(
                self,
                lambda: self.experiment.check_contract(
                    STAGE_A, source_without_subject, meta
                ),
            )
        )

    def test_participants_are_separate_and_subject_assertions_match_subjects(self):
        participant_overlap = _a_answer()
        participant_overlap["usageBindings"]["scope.current"][
            "participantEntityRefs"
        ] = ["entity.record"]
        self.assertTrue(
            _errors(
                self,
                lambda: self.experiment.check_contract(
                    STAGE_A, participant_overlap, _metadata()
                ),
            )
        )

        unknown_asserted_subject = _a_answer()
        unknown_asserted_subject["usageBindings"]["scope.current"][
            "subjectAssertions"
        ][0]["entityRef"] = "entity.missing"
        self.assertTrue(
            _errors(
                self,
                lambda: self.experiment.check_contract(
                    STAGE_A, unknown_asserted_subject, _metadata()
                ),
            )
        )

    def test_technical_reading_without_a_subject_is_allowed(self):
        errors = _errors(
            self,
            lambda: self.experiment.check_contract(STAGE_A, _a_answer(), _metadata()),
        )
        self.assertEqual(errors, [])

    def test_relation_must_use_entities_and_established_handoff_must_match_relation(self):
        meta = _metadata()
        scope_endpoint = _a_answer()
        scope_endpoint["ontology"]["relations"][0]["fromEntityRef"] = "scope.current"
        self.assertTrue(
            _errors(
                self,
                lambda: self.experiment.check_contract(STAGE_A, scope_endpoint, meta),
            )
        )

        missing_relation = _a_answer()
        missing_relation["handoffResults"]["scope.source"]["relationRefs"] = [
            "relation.missing"
        ]
        self.assertTrue(
            _errors(
                self,
                lambda: self.experiment.check_contract(STAGE_A, missing_relation, meta),
            )
        )

        endpoint_mismatch = _a_answer()
        endpoint_mismatch["entities"].append(
            {
                "localId": "entity.other",
                "name": "Another neutral record",
                "definition": {
                    "modelingKind": "ENTITY",
                    "baseObjectRef": None,
                },
            }
        )
        endpoint_mismatch["ontology"]["relations"][0]["fromEntityRef"] = "entity.other"
        self.assertTrue(
            _errors(
                self,
                lambda: self.experiment.check_contract(
                    STAGE_A, endpoint_mismatch, meta
                ),
            )
        )

    def test_fact_indices_must_be_in_navigation_row_range(self):
        meta = _metadata()
        invalid = _a_answer()
        invalid["usageBindings"]["scope.current"]["factIndices"] = [
            len(meta["navigation"]["rows"])
        ]
        self.assertTrue(
            _errors(
                self,
                lambda: self.experiment.check_contract(STAGE_A, invalid, meta),
            )
        )
        negative = _a_answer()
        negative["ontology"]["actions"][0]["factIndices"] = [-1]
        self.assertTrue(
            _errors(
                self,
                lambda: self.experiment.check_contract(STAGE_A, negative, meta),
            )
        )

    def test_provided_category_must_have_content(self):
        invalid = _a_answer()
        invalid["ontology"]["actions"] = []
        invalid["categoryDisposition"]["actions"] = "PROVIDED"
        self.assertTrue(
            _errors(
                self,
                lambda: self.experiment.check_contract(STAGE_A, invalid, _metadata()),
            )
        )

    def test_b_rejects_wrong_class_quantity_operand(self):
        invalid = _b_answer()
        invalid["ontology"]["measures"][0]["operandRefs"] = ["rule.validate"]
        invalid["ontology"]["metrics"][0]["operandRefs"] = ["rule.validate"]
        invalid["ontology"]["metrics"][0]["formula"]["operandRefs"] = [
            "rule.validate"
        ]
        self.assertTrue(
            _errors(
                self,
                lambda: self.experiment.check_contract(
                    STAGE_B, invalid, _metadata(), _a_answer()
                ),
            )
        )

    def test_b_requires_one_value_summary_per_measure(self):
        invalid = _b_answer()
        invalid["valueSummaries"] = []
        invalid["ontology"]["measures"][0].pop("valueSummaryRef")
        self.assertTrue(
            _errors(
                self,
                lambda: self.experiment.check_contract(
                    STAGE_B, invalid, _metadata(), _a_answer()
                ),
            )
        )

    def test_unknown_stage_is_returned_as_a_typed_contract_error(self):
        errors = _errors(
            self,
            lambda: self.experiment.check_contract("C", {}, _metadata()),
        )
        self.assertTrue(errors)


if __name__ == "__main__":
    unittest.main()
