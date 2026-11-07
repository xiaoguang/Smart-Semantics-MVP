/* Static-only literal assignment extractor for the private flow experiment. */
"use strict";

const parser = require("../../tools/frontend-syntax-helper/node_modules/vue-eslint-parser");

function walk(value, visit, conditional = false) {
  if (!value || typeof value !== "object") return;
  if (Array.isArray(value)) {
    for (const item of value) walk(item, visit, conditional);
    return;
  }
  if (typeof value.type !== "string") return;
  visit(value, conditional);
  const nestedConditional = conditional || [
    "IfStatement", "ConditionalExpression", "LogicalExpression", "SwitchCase",
    "ForStatement", "ForInStatement", "ForOfStatement", "WhileStatement", "DoWhileStatement",
  ].includes(value.type);
  for (const key of Object.keys(value)) {
    if (["parent", "tokens", "comments", "errors", "loc", "range"].includes(key)) continue;
    walk(value[key], visit, nestedConditional);
  }
}

function literal(node) {
  if (node && node.type === "Literal") return { ok: true, value: node.value };
  if (node && node.type === "TemplateLiteral" && node.expressions.length === 0) {
    return { ok: true, value: node.quasis[0].value.cooked };
  }
  return { ok: false };
}

function parse(text) {
  if (/<(?:template|script|style)(?:\s|>)/i.test(text)) {
    return { ast: parser.parseForESLint(text, { ecmaVersion: 2022, sourceType: "module", range: true }).ast, offset: 0 };
  }
  const leadingAnonymous = /^\s*\(\)\s*\{/.exec(text);
  if (leadingAnonymous) {
    const name = "__source_distinction_method";
    const prefixLength = leadingAnonymous[0].indexOf("(");
    const code = "({" + text.slice(0, prefixLength) + name + text.slice(prefixLength) + "})";
    return { ast: parser.parseForESLint(code, { ecmaVersion: 2022, sourceType: "module", range: true }).ast, offset: 2 + name.length };
  }
  try {
    return { ast: parser.parseForESLint("({" + text + "})", { ecmaVersion: 2022, sourceType: "module", range: true }).ast, offset: 2 };
  } catch (methodError) {
    try {
      return { ast: parser.parseForESLint("(" + text + ")", { ecmaVersion: 2022, sourceType: "module", range: true }).ast, offset: 1 };
    } catch (expressionError) {
      return { ast: parser.parseForESLint(text, { ecmaVersion: 2022, sourceType: "module", range: true }).ast, offset: 0 };
    }
  }
}

function extract(row) {
  try {
    const text = row.exactText;
    const parsed = parse(text);
    const records = new Set();
    walk(parsed.ast, (node) => {
      const assignInit = node.init && node.init.type === "CallExpression" && node.init.callee &&
        node.init.callee.type === "MemberExpression" && !node.init.callee.computed &&
        node.init.callee.object && node.init.callee.object.name === "Object" &&
        node.init.callee.property && node.init.callee.property.name === "assign";
      if (node.type === "VariableDeclarator" && node.id && node.id.type === "Identifier" && node.init && (node.init.type === "ObjectExpression" || assignInit)) {
        records.add(node.id.name);
      }
    });
    const assignments = [];
    const unsupported = [];
    walk(parsed.ast, (node, conditional) => {
      if (node.type !== "AssignmentExpression" || !node.left || node.left.type !== "MemberExpression") return;
      const left = node.left;
      if (left.computed || !left.object || left.object.type !== "Identifier" || !records.has(left.object.name) || !left.property || left.property.type !== "Identifier") return;
      const start = node.range[0] - parsed.offset;
      const end = node.range[1] - parsed.offset;
      if (start < 0 || end > text.length || start >= end) return;
      const base = { target: left.object.name + "." + left.property.name, quote: text.slice(start, end), start, end };
      const value = literal(node.right);
      if (value.ok) {
        const found = { ...base, value: value.value };
        if (conditional) found.conditional = true;
        assignments.push(found);
      } else {
        unsupported.push({ ...base, reason: "NON_LITERAL_ASSIGNMENT", conditional });
      }
    });
    assignments.sort((left, right) => left.start - right.start || left.end - right.end);
    unsupported.sort((left, right) => left.start - right.start || left.end - right.end);
    return { bodyRef: row.bodyRef, assignments, unsupported };
  } catch (error) {
    return { bodyRef: row.bodyRef, assignments: [], unsupported: [], error: String(error && error.message ? error.message : error) };
  }
}

let input;
try {
  input = JSON.parse(require("fs").readFileSync(0, "utf8"));
  if (!input || !Array.isArray(input.bodies)) throw new Error("expected bodies array");
  process.stdout.write(JSON.stringify({ rows: input.bodies.map(extract) }));
} catch (error) {
  process.stdout.write(JSON.stringify({ error: String(error && error.message ? error.message : error), rows: [] }));
}
