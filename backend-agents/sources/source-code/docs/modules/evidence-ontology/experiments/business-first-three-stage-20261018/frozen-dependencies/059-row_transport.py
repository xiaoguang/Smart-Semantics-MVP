"""Private lossless row transport for frozen source-first packets."""

from __future__ import annotations

import copy
import importlib.util
from pathlib import Path
from typing import Any


_TABLE_FIELDS = ("sourceUnits", "uses", "contextLinks")
_TABLE_KEYS = {"format", "rowPrefixColumns", "groups"}
_GROUP_KEYS = {"common", "columns", "rows"}


def _existing_row_encoder():
    adapter_path = Path(__file__).with_name("adapter.py")
    specification = importlib.util.spec_from_file_location(
        "source_first_existing_adapter", adapter_path
    )
    if specification is None or specification.loader is None:
        raise ImportError("private source-first adapter is unavailable")
    adapter = importlib.util.module_from_spec(specification)
    specification.loader.exec_module(adapter)
    return adapter._encode_lossless_grouped_rows


_encode_lossless_grouped_rows = _existing_row_encoder()


def encode_packet(packet: dict[str, Any]) -> dict[str, Any]:
    """Return a deep-copied packet with only the three row arrays transported."""
    if not isinstance(packet, dict):
        raise ValueError("packet must be an object")
    wire = copy.deepcopy(packet)
    for field in _TABLE_FIELDS:
        records = wire.get(field)
        if not isinstance(records, list):
            continue
        if not all(isinstance(record, dict) for record in records):
            raise ValueError(f"{field} rows must be objects")
        table = _encode_lossless_grouped_rows(records)
        table["rowPrefixColumns"] = ["ordinal"]
        wire[field] = table
    return wire


def decode_packet(wire: dict[str, Any]) -> dict[str, Any]:
    """Return a deep-copied logical packet, rejecting malformed row tables."""
    if not isinstance(wire, dict):
        raise ValueError("packet must be an object")
    logical = copy.deepcopy(wire)
    for field in _TABLE_FIELDS:
        table = logical.get(field)
        if isinstance(table, dict):
            logical[field] = _decode_table(table)
    return logical


def _decode_table(table: dict[str, Any]) -> list[dict[str, Any]]:
    if set(table) != _TABLE_KEYS:
        raise ValueError("row table keys are invalid")
    if table["format"] != "LOSSLESS_GROUPED_ROWS":
        raise ValueError("row table format is invalid")
    if table["rowPrefixColumns"] != ["ordinal"]:
        raise ValueError("row table prefix is invalid")
    groups = table["groups"]
    if not isinstance(groups, list):
        raise ValueError("row table groups must be an array")

    rows_by_ordinal: dict[int, dict[str, Any]] = {}
    for group in groups:
        if not isinstance(group, dict) or set(group) != _GROUP_KEYS:
            raise ValueError("row group keys are invalid")
        common = group["common"]
        columns = group["columns"]
        rows = group["rows"]
        if not isinstance(common, dict):
            raise ValueError("row group common values must be an object")
        if (
            not isinstance(columns, list)
            or any(not isinstance(column, str) for column in columns)
            or len(columns) != len(set(columns))
            or not set(common).isdisjoint(columns)
        ):
            raise ValueError("row group columns are invalid")
        if not isinstance(rows, list):
            raise ValueError("row group rows must be an array")
        for row in rows:
            if not isinstance(row, list) or len(row) != len(columns) + 1:
                raise ValueError("row values are invalid")
            ordinal = row[0]
            if (
                not isinstance(ordinal, int)
                or isinstance(ordinal, bool)
                or ordinal < 0
                or ordinal in rows_by_ordinal
            ):
                raise ValueError("row ordinal is invalid")
            decoded = copy.deepcopy(common)
            decoded.update(
                (column, copy.deepcopy(value)) for column, value in zip(columns, row[1:])
            )
            rows_by_ordinal[ordinal] = decoded

    if set(rows_by_ordinal) != set(range(len(rows_by_ordinal))):
        raise ValueError("row ordinals must be contiguous")
    return [rows_by_ordinal[ordinal] for ordinal in range(len(rows_by_ordinal))]
