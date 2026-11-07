const assert = require('node:assert/strict')
const { spawnSync } = require('node:child_process')
const { createHash } = require('node:crypto')
const path = require('node:path')
const test = require('node:test')

const helperPath = path.resolve(__dirname, '../../main.cjs')

function sha256(sourceText) {
  return createHash('sha256').update(sourceText, 'utf8').digest('hex')
}

function body(bodyRef, exactText, language = 'JAVASCRIPT') {
  return {
    bodyRef,
    language,
    exactText,
    bodyDigest: sha256(exactText),
  }
}

function request(bodies) {
  return {
    schemaVersion: 'frontend-source-projection-request-v1',
    operation: 'PROJECT_SOURCE',
    bodies,
  }
}

function invoke(requestValue) {
  return spawnSync(process.execPath, [helperPath], {
    input: `${JSON.stringify(requestValue)}\n`,
    encoding: 'utf8',
    timeout: 10_000,
    maxBuffer: 2 * 1024 * 1024,
  })
}

function project(bodies) {
  const result = invoke(request(bodies))
  assert.ifError(result.error)
  assert.equal(result.status, 0, `projection helper failed; stderr:\n${result.stderr}`)
  assert.equal(result.signal, null)
  const response = JSON.parse(result.stdout)
  assert.equal(response.schemaVersion, 'frontend-source-projection-v1')
  assert.ok(Array.isArray(response.bodies))
  return response
}

function rejected(requestValue) {
  const result = invoke(requestValue)
  assert.ifError(result.error)
  assert.notEqual(result.status, 0, 'invalid projection input must be rejected')
  assert.doesNotMatch(result.stdout, /frontend-syntax-v1|HTTP_REQUEST/)
}

function sourceAt(sourceText, span) {
  assert.equal(Number.isInteger(span.startOffsetUtf16), true)
  assert.equal(Number.isInteger(span.lengthUtf16), true)
  assert.ok(span.startOffsetUtf16 >= 0)
  assert.ok(span.lengthUtf16 > 0)
  const end = span.startOffsetUtf16 + span.lengthUtf16
  assert.ok(end <= sourceText.length)
  assertUtf16Boundary(sourceText, span.startOffsetUtf16)
  assertUtf16Boundary(sourceText, end)
  return sourceText.slice(span.startOffsetUtf16, end)
}

function assertUtf16Boundary(sourceText, offset) {
  if (offset <= 0 || offset >= sourceText.length) return
  const previous = sourceText.charCodeAt(offset - 1)
  const next = sourceText.charCodeAt(offset)
  assert.equal(
    previous >= 0xd800 && previous <= 0xdbff && next >= 0xdc00 && next <= 0xdfff,
    false,
    'a projection span must not split a UTF-16 surrogate pair',
  )
}

function assertPartition(sourceText, bodyResult) {
  const spans = [...bodyResult.retainedSpans, ...bodyResult.movedSpans]
  assert.ok(spans.length > 0)
  spans.sort((left, right) => left.startOffsetUtf16 - right.startOffsetUtf16)
  let cursor = 0
  for (const span of spans) {
    assert.equal(span.kind.length > 0, true)
    assert.equal(span.startOffsetUtf16, cursor)
    sourceAt(sourceText, span)
    cursor += span.lengthUtf16
  }
  assert.equal(cursor, sourceText.length, 'retained and moved spans partition the exact body')
}

function assertNestedSourceSpans(sourceText, bodyResult) {
  for (const assignment of bodyResult.assignments) {
    const sourceSpan = assignment.sourceSpan
    assert.ok(sourceSpan)
    sourceAt(sourceText, sourceSpan)
  }
  for (const unsupported of bodyResult.unsupported) {
    assert.ok(unsupported.code)
    assert.ok(unsupported.detail)
    sourceAt(sourceText, unsupported.span)
  }
}

function retainedText(sourceText, bodyResult) {
  return [...bodyResult.retainedSpans]
    .sort((left, right) => left.startOffsetUtf16 - right.startOffsetUtf16)
    .map((span) => sourceAt(sourceText, span))
    .join('')
}

function movedText(sourceText, bodyResult) {
  return [...bodyResult.movedSpans]
    .sort((left, right) => left.startOffsetUtf16 - right.startOffsetUtf16)
    .map((span) => sourceAt(sourceText, span))
    .join('')
}

test('extracts only bounded literal assignments for the owning lexical object', () => {
  const source = [
    'function initialized(ready) {',
    '  const settings = {}',
    "  settings.mode = 'fixed'",
    '  if (ready) settings.limit = 3',
    "  settings.mode += 'later'",
    '  settings.dynamic = makeValue()',
    "  settings[key] = 'computed'",
    '  settings.pattern = /x+/',
    '  settings.big = 1n',
    '}',
    'function notInitialized() {',
    '  const settings = createSettings()',
    "  settings.mode = 'other'",
    '}',
    'function shadowed() {',
    '  const settings = {}',
    '  {',
    '    const settings = createSettings()',
    "    settings.mode = 'ambiguous'",
    '  }',
    '}',
  ].join('\r\n')

  const result = project([body('literal-body', source)]).bodies[0]
  assertPartition(source, result)
  assertNestedSourceSpans(source, result)

  const assignments = new Map(result.assignments.map((assignment) => [assignment.target, assignment]))
  const mode = assignments.get('settings.mode')
  const limit = assignments.get('settings.limit')
  assert.ok(mode)
  assert.ok(limit)
  assert.equal(mode.value, 'fixed')
  assert.equal(mode.conditional, false)
  assert.equal(sourceAt(source, mode.sourceSpan), "settings.mode = 'fixed'")
  assert.equal(limit.value, 3)
  assert.equal(limit.conditional, true)
  assert.equal(sourceAt(source, limit.sourceSpan), 'settings.limit = 3')
  assert.equal(mode.ownerKey.length > 0, true)
  assert.equal(mode.ownerKey, limit.ownerKey)
  for (const target of [
    'settings.mode +=',
    'settings.dynamic',
    'settings[key]',
    'settings.pattern',
    'settings.big',
    'settings.mode = \'other\'',
    'settings.mode = \'ambiguous\'',
  ]) {
    assert.equal(
      [...assignments.keys()].some((assignmentTarget) => assignmentTarget.includes(target)),
      false,
      `non-definite syntax is not a literal assignment: ${target}`,
    )
  }
  assert.ok(result.unsupported.length >= 3)
  const unsupportedSource = result.unsupported.map((item) => sourceAt(source, item.span)).join('\n')
  assert.match(unsupportedSource, /settings\.mode \+=/)
  assert.match(unsupportedSource, /settings\.dynamic/)
  assert.match(unsupportedSource, /ambiguous/)
  assert.equal(retainedText(source, result), source, 'unsupported JavaScript is never silently dropped')
})

test('maps full Vue and method or anonymous-method fragments without wrapper offsets', () => {
  const fullVue = [
    '<template>\r\n',
    '  <section class="static" :title="title" @click="run">😀</section>\r\n',
    '</template>\r\n',
    '<script>\r\n',
    "export default { methods: { run() { return { label: 'full' } } } }\r\n",
    '</script>\r\n',
    '<style scoped>\r\n.static { color: red; }\r\n</style>',
  ].join('')
  const method = "submit(value) {\r\n  return { value, label: '😀' }\r\n}"
  const anonymous = "() {\r\n  return { label: 'anonymous' }\r\n}"
  const bodies = [body('vue-body', fullVue), body('method-body', method), body('anonymous-body', anonymous)]
  const response = project(bodies)
  assert.deepEqual(
    response.bodies.map((item) => item.bodyRef),
    ['vue-body', 'method-body', 'anonymous-body'],
  )
  for (const [index, sourceText] of [fullVue, method, anonymous].entries()) {
    const bodyResult = response.bodies[index]
    assert.equal(bodyResult.bodyDigest, sha256(sourceText))
    assertPartition(sourceText, bodyResult)
    assertNestedSourceSpans(sourceText, bodyResult)
  }
})

test('moves only AST-proved static decoration while retaining business and dynamic source', () => {
  const source = [
    '<template>\r\n',
    '  <form ref="entryForm" class="static" style="color: red"',
    ' :class="className" :title="title" :data-extra="dynamic"',
    ' @submit.prevent="submit" v-if="ready" v-decorator="[\'field\', rules.field]">',
    '办理名称</form>\r\n',
    '</template>\r\n',
    '<script>\r\n',
    "const ChildWidget = {}\r\n",
    "export default { name: 'NeutralPage', components: { ChildWidget }, methods: {",
    ' submit() { const formValue = { field: this.form.field }; return JSON.stringify(formValue) }',
    ' } }\r\n',
    '</script>\r\n',
    '<style>\r\n.static { color: red; }\r\n</style>\r\n',
  ].join('')
  const result = project([body('layout-body', source)]).bodies[0]
  assertPartition(source, result)
  assertNestedSourceSpans(source, result)
  const retained = retainedText(source, result)
  const moved = movedText(source, result)

  for (const retainedMarker of [
    '办理名称',
    'ref="entryForm"',
    ':class="className"',
    ':title="title"',
    ':data-extra="dynamic"',
    '@submit.prevent="submit"',
    'v-if="ready"',
    'v-decorator=',
    'components: { ChildWidget }',
    'JSON.stringify(formValue)',
  ]) {
    assert.ok(retained.includes(retainedMarker), `business/dynamic source remains: ${retainedMarker}`)
  }
  assert.ok(moved.includes('class="static"'))
  assert.ok(moved.includes('style="color: red"'))
  assert.ok(moved.includes('<style>'))
  assert.ok(moved.includes('.static { color: red; }'))
})

test('recognizesSameOwnerObjectAssignInitializerAndRejectsUnrelatedFactories', () => {
  const source = [
    'function owner(values) {',
    '  let record = Object.assign(this.model, values.formValue)',
    "  record.kind = 'alpha'",
    "  record.category = 'beta'",
    "  record.note = '😀'",
    '  record.total += 1',
    "  record['computed'] = 'no'",
    '}',
    'function factory() {',
    '  let record = makeRecord()',
    "  record.kind = 'factory'",
    '}',
    'function other() {',
    "  record.category = 'cross'",
    '}',
    'function shadowed(values) {',
    '  let record = Object.assign(this.model, values.formValue)',
    '  {',
    '    let record = makeRecord()',
    "    record.kind = 'shadow'",
    '  }',
    '}',
    'function objectShadow(values) {',
    '  let Object = localObject',
    '  let record = Object.assign(this.model, values.formValue)',
    "  record.kind = 'object-shadow'",
    '}',
  ].join('\r\n')

  const result = project([body('object-assign-body', source)]).bodies[0]
  assertPartition(source, result)
  assertNestedSourceSpans(source, result)
  assert.equal(retainedText(source, result), source, 'unsupported JavaScript is never silently dropped')

  const assignments = new Map(result.assignments.map((assignment) => [assignment.target, assignment]))
  const ownerAssignments = [
    ['record.kind', "record.kind = 'alpha'"],
    ['record.category', "record.category = 'beta'"],
    ['record.note', "record.note = '😀'"],
  ]
  const ownerKeys = new Set()
  for (const [target, exactSource] of ownerAssignments) {
    const assignment = assignments.get(target)
    assert.ok(assignment, `same-owner Object.assign literal candidate is retained: ${target}`)
    ownerKeys.add(assignment.ownerKey)
    assert.equal(assignment.conditional, false)
    assert.equal(sourceAt(source, assignment.sourceSpan), exactSource)
  }
  assert.equal(ownerKeys.size, 1, 'same lexical owner is preserved for all positive assignments')
  assert.equal(assignments.has('record.total'), false)
  assert.equal(assignments.has('record.computed'), false)
  assert.equal([...assignments.keys()].some((target) => target.includes('cross')), false)
  assert.equal([...assignments.keys()].some((target) => target.includes('shadow')), false)

  for (const exactUnsupported of [
    'record.total += 1',
    "record['computed'] = 'no'",
    "record.kind = 'factory'",
    "record.category = 'cross'",
    "record.kind = 'shadow'",
    "record.kind = 'object-shadow'",
  ]) {
    const unsupported = result.unsupported.find((item) => sourceAt(source, item.span) === exactUnsupported)
    assert.ok(unsupported, `unsupported syntax has an exact UTF-16 span: ${exactUnsupported}`)
    assert.equal(unsupported.code.length > 0, true)
    assert.equal(unsupported.detail.length > 0, true)
  }
})

test('rejects projection protocol deviations instead of routing them to legacy scan', () => {
  const validBody = body('body', 'const value = 1;')
  const validRequest = request([validBody])
  const cases = [
    { ...validRequest, schemaVersion: 'frontend-syntax-request-v1' },
    { ...validRequest, operation: 'SCAN' },
    { ...validRequest, bodies: [{ ...validBody, bodyDigest: '0'.repeat(64) }] },
    { ...validRequest, extra: true },
    { ...validRequest, bodies: [validBody, { ...validBody }] },
  ]
  for (const invalid of cases) rejected(invalid)

  const duplicateKey =
    '{"schemaVersion":"frontend-source-projection-request-v1","schemaVersion":"frontend-source-projection-request-v1","operation":"PROJECT_SOURCE","bodies":[]}'
  const result = spawnSync(process.execPath, [helperPath], {
    input: `${duplicateKey}\n`,
    encoding: 'utf8',
    timeout: 10_000,
    maxBuffer: 2 * 1024 * 1024,
  })
  assert.ifError(result.error)
  assert.notEqual(result.status, 0)
  assert.doesNotMatch(result.stdout, /frontend-syntax-v1|HTTP_REQUEST/)
})
