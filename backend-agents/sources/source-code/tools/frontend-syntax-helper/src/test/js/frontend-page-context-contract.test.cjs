const assert = require('node:assert/strict')
const { spawnSync } = require('node:child_process')
const { createHash } = require('node:crypto')
const fs = require('node:fs')
const path = require('node:path')
const test = require('node:test')

const fixtureRoot = path.resolve(__dirname, '../resources/ontology-page-context')
const helperPath = path.resolve(__dirname, '../../main.cjs')
const fixtureNames = [
  'AlphaPage.vue',
  'BetaPage.vue',
  'RecordPicker.vue',
  'QueryMixin.js',
  'client.js',
  'request.js',
]
const pagePaths = {
  alpha: 'frontend/pages/AlphaPage.vue',
  beta: 'frontend/pages/BetaPage.vue',
  picker: 'frontend/components/RecordPicker.vue',
  queryMixin: 'frontend/mixins/QueryMixin.js',
  client: 'frontend/api/client.js',
  request: 'frontend/utils/request.js',
}
const fixturePaths = {
  'AlphaPage.vue': pagePaths.alpha,
  'BetaPage.vue': pagePaths.beta,
  'RecordPicker.vue': pagePaths.picker,
  'QueryMixin.js': pagePaths.queryMixin,
  'client.js': pagePaths.client,
  'request.js': pagePaths.request,
}

function sha256(sourceText) {
  return createHash('sha256').update(sourceText, 'utf8').digest('hex')
}

function fixtureRequest() {
  const files = fixtureNames.map((name) => {
    const sourceText = fs.readFileSync(path.join(fixtureRoot, name), 'utf8')
    return { path: fixturePaths[name], sourceHash: sha256(sourceText), sourceText }
  })
  return {
    schemaVersion: 'frontend-syntax-request-v1',
    requestId: 'ontology-page-context-contract',
    selectedRoots: ['frontend'],
    aliases: {},
    files,
  }
}

function invokeHelper(request) {
  const processResult = spawnSync(process.execPath, [helperPath], {
    input: `${JSON.stringify(request)}\n`,
    encoding: 'utf8',
    timeout: 15_000,
  })
  assert.ifError(processResult.error)
  assert.equal(processResult.status, 0, `helper exits successfully: ${processResult.stderr}`)
  assert.equal(processResult.signal, null, 'helper is not terminated by a signal')
  return processResult.stdout
    .split(/\r?\n/)
    .filter(Boolean)
    .map((line) => JSON.parse(line))
}

function recordsOf(records, recordType) {
  return records.filter((record) => record.recordType === recordType).map((record) => record.payload)
}

function sourceFor(filesByPath, sourcePath, range) {
  const file = filesByPath.get(sourcePath)
  assert.ok(file, `context source unit points at an admitted file: ${sourcePath}`)
  assert.ok(Number.isInteger(range.startOffsetUtf16))
  assert.ok(Number.isInteger(range.lengthUtf16))
  assert.ok(range.lengthUtf16 > 0)
  const end = range.startOffsetUtf16 + range.lengthUtf16
  assert.ok(end <= file.sourceText.length, `${sourcePath} unit range stays in its source`)
  return file.sourceText.slice(range.startOffsetUtf16, end)
}

function contextFor(contexts, pagePath) {
  const matches = contexts.filter((context) => context.pagePath === pagePath)
  assert.equal(matches.length, 1, `one PAGE_CONTEXT record exists for ${pagePath}`)
  return matches[0]
}

function observationOf(context, kind) {
  const matches = context.observations.filter((observation) => observation.kind === kind)
  assert.equal(matches.length, 1, `${kind} is observed once in ${context.pagePath}`)
  return matches[0]
}

function assertCompleteUnits(context, filesByPath, expectedFragments) {
  assert.ok(Array.isArray(context.sourceUnits) && context.sourceUnits.length > 0)
  const sourceUnitTexts = context.sourceUnits.map((unit) => {
    assert.equal(typeof unit.unitRef, 'string')
    assert.ok(unit.unitRef.length > 0)
    assert.equal(typeof unit.sourcePath, 'string')
    assert.equal(typeof unit.sourceHash, 'string')
    assert.ok(unit.sourceUnitRange, 'each context unit carries a complete sourceUnitRange')
    return sourceFor(filesByPath, unit.sourcePath, unit.sourceUnitRange)
  })
  for (const fragment of expectedFragments) {
    assert.ok(
      sourceUnitTexts.some((text) => text.includes(fragment)),
      `${context.pagePath} retains a complete unit containing ${fragment}`,
    )
  }
}

test('keeps selection contexts separate for two pages sharing one component and preserves the old query request', () => {
  const request = fixtureRequest()
  const records = invokeHelper(request)
  const filesByPath = new Map(request.files.map((file) => [file.path, file]))
  const contexts = recordsOf(records, 'PAGE_CONTEXT')
  assert.equal(contexts.length, 2, 'each page instance publishes one typed PAGE_CONTEXT')

  const alpha = contextFor(contexts, pagePaths.alpha)
  const beta = contextFor(contexts, pagePaths.beta)
  assert.notEqual(alpha.contextId, beta.contextId, 'shared component uses distinct context identities')
  assert.equal(alpha.instanceKey, `${pagePaths.alpha}#picker`)
  assert.equal(beta.instanceKey, `${pagePaths.beta}#picker`)
  assert.equal(alpha.sourceSha256, filesByPath.get(pagePaths.alpha).sourceHash)
  assert.equal(beta.sourceSha256, filesByPath.get(pagePaths.beta).sourceHash)
  assert.deepEqual(
    [alpha.pagePath, beta.pagePath].sort(),
    [pagePaths.alpha, pagePaths.beta].sort(),
    'the shared picker is recorded once per page context',
  )

  for (const context of [alpha, beta]) {
    const templateBinding = observationOf(context, 'TEMPLATE_EVENT_BINDING')
    assert.equal(templateBinding.eventName, 'chosen')
    assert.ok(templateBinding.fromUnitRef)
    assert.ok(templateBinding.toUnitRef)

    const emit = observationOf(context, 'COMPONENT_EMIT')
    assert.equal(emit.eventName, 'chosen')
    assert.deepEqual(emit.actualArguments, ['selectedRows', 'selectedId', "'fixture-source'"])
    assert.ok(emit.fromUnitRef)
    assert.ok(emit.callRange)

    const callback = observationOf(context, 'EVENT_CALLBACK_BINDING')
    assert.equal(callback.eventName, 'chosen')
    assert.deepEqual(callback.actualArguments, ['selectedRows', 'selectedId', "'fixture-source'"])
    assert.equal(callback.formalParameters.length, 2, 'the parent callback retains its two formal parameters')
    assert.deepEqual(
      callback.formalParameters,
      context.pagePath === pagePaths.alpha ? ['rows', 'selectedId'] : ['entries', 'betaId'],
    )
    assert.equal(callback.argumentBindings.length, 2)
    assert.equal(callback.argumentBindings[0].disposition, 'PASSED')
    assert.equal(callback.argumentBindings[1].expression, 'selectedId')

    assertCompleteUnits(context, filesByPath, [
      'this.$emit(\'chosen\', selectedRows, selectedId, \'fixture-source\')',
      'onChosen(rows, selectedId)',
    ])

    const queryRequests = recordsOf(records, 'HTTP_REQUEST').filter(
      (requestRecord) => requestRecord.pagePath === context.pagePath && requestRecord.httpMethod === 'GET',
    )
    assert.equal(queryRequests.length, 1, 'the pre-existing GET HTTP_REQUEST remains published')
    assert.equal(queryRequests[0].resolvedPath, '/records/list')
    assert.deepEqual(
      queryRequests[0].argumentBindings.map((binding) => binding.disposition),
      ['PASSED', 'NOT_PASSED'],
      'the unpassed child-call argument remains explicit',
    )
    assert.ok(context.requestIds.includes(queryRequests[0].requestId))
  }
})

test('records page-local Promise save callbacks and both conditional save branches without merging URLs', () => {
  const request = fixtureRequest()
  const records = invokeHelper(request)
  const contexts = recordsOf(records, 'PAGE_CONTEXT')
  assert.equal(contexts.length, 2)

  for (const context of contexts) {
    const promise = observationOf(context, 'PROMISE_CALLBACK')
    assert.ok(promise.fromUnitRef)
    assert.ok(promise.toUnitRef)
    assert.deepEqual(promise.formalParameters, ['value'])

    const conditions = context.requestConditions.filter(
      (condition) => condition.expression === 'this.form.id',
    )
    assert.deepEqual(
      conditions.map((condition) => condition.branch).sort(),
      ['FALSE', 'TRUE'],
      `${context.pagePath} retains both source-controlled save branches`,
    )
    for (const condition of conditions) {
      assert.ok(context.requestIds.includes(condition.requestId))
      assert.ok(condition.unitRef)
      assert.ok(condition.range)
      assert.equal(typeof condition.range.startOffsetUtf16, 'number')
    }

    const pageSpecificFragment = context.pagePath === pagePaths.alpha
      ? '/records/alpha/create'
      : '/records/beta/create'
    assertCompleteUnits(context, new Map(request.files.map((file) => [file.path, file])), [
      'Promise.resolve(payload).then((value) => this.persistRecord(value))',
      pageSpecificFragment,
    ])

    const pageRequests = recordsOf(records, 'HTTP_REQUEST').filter(
      (requestRecord) => requestRecord.pagePath === context.pagePath,
    )
    assert.ok(
      pageRequests.some((requestRecord) => requestRecord.httpMethod === 'POST'),
      `${context.pagePath} retains its POST save request`,
    )
    assert.ok(
      pageRequests.some((requestRecord) => requestRecord.httpMethod === 'PUT'),
      `${context.pagePath} retains its PUT save request`,
    )
    assert.ok(
      pageRequests.every((requestRecord) => requestRecord.resolvedPath?.includes(
        context.pagePath === pagePaths.alpha ? '/alpha/' : '/beta/',
      ) || requestRecord.httpMethod === 'GET'),
      `${context.pagePath} does not borrow another page's save URL`,
    )
  }
})
