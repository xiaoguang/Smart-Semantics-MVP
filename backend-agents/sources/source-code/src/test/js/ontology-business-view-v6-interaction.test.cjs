'use strict';
// Directly execute the shipped V6 script against a minimal DOM and a synthetic graph.
// No source scanner, provider, customer data, or external browser is involved.
const assert = require('node:assert/strict');
const fs = require('node:fs');
const vm = require('node:vm');
const template = fs.readFileSync('src/main/resources/org/sourceanalysis/app/analysis/knowledge/business-view-v6.html', 'utf8');
const script = template.slice(template.indexOf('<script>') + 8, template.lastIndexOf('</script>'));
const dataset = {
  schemaVersion: 'ontology-derived-view-v1',
  objects: [{key: 'doc', name: 'Document', displayRole: 'BUSINESS'},
    {key: 'line', name: 'Detail line', displayRole: 'CONTENT'}],
  relations: [{key: 'relation', name: 'Movement', from: 'doc', to: 'doc',
    connections: [{holderField: 'common-holder', targetIdentityField: 'common-target'}],
    conditions: [{text: 'common-condition'}], actions: [{name: 'common-action'}],
    results: [{name: 'common-result'}], intermediateRefs: ['line', 'line']}],
  typeViews: [], typeRelations: [], normalizedRecords: {}, scopes: [], scenarios: [],
  effectiveCatalog: {records: []},
  graph: {nodes: [{key: 'doc', name: 'Document'}], edges: [
    {key: 'edge-a', relationKey: 'relation', from: 'doc', to: 'doc', role: 'source role', path: ['doc', 'line', 'doc', 'line', 'doc'], fieldConnections: [{source: 'Line.ownerField', target: 'Document.identityField'}, {source: 'source-field', target: 'source-id'}]},
    {key: 'edge-b', relationKey: 'relation', from: 'doc', to: 'doc', role: 'target role', fieldConnections: [{source: 'target-field', target: 'target-id'}]}
  ]}
};
const reviewedTexts = [
  'review-01', 'review-02', 'review-03', 'review-04', 'review-05', 'review-06',
  'review-07', 'review-08', 'review-09', 'review-10', 'review-11', 'review-12',
  'review-13', 'review-14', 'review-15', 'review-16', 'review-17', 'review-18',
  'review-19', 'review-20', 'review-21', 'review-22', 'review-23'
];
dataset.latestReviewed = reviewedTexts.map(statement => ({
  scopeKey: 'scope-reviewed', scopeLabel: 'Fixture scope', recordRef: 'opaque/links/relation',
  facet: 'conditions', statement, operationScope: 'SAVE_PERMISSION', kind: 'condition',
  author: 'fixture-author', authority: 'REAL_MODEL_ANSWER',
  sourceRefs: [{unitRef: 'unit-fixture', sourceRef: 'source-fixture', symbol: 'fixture-symbol', bodySha256: 'a'.repeat(64)}],
  raw: 'PRIVATE_RAW', path: '/Users/fixture/private-source'
}));
const handlers = {};
const elements = new Map();
function element(id) {
  if (!elements.has(id)) elements.set(id, {id, innerHTML: '', textContent: '', hidden: false,
    dataset: {}, classList: {toggle() {}}, addEventListener() {}, showModal() {this.open = true;}});
  return elements.get(id);
}
element('business-view-data').textContent = JSON.stringify(dataset);
const document = {getElementById: element, querySelectorAll: () => [],
  addEventListener: (type, callback) => {handlers[type] = callback;}};
vm.runInNewContext(script, {document, Set, Map, JSON, Array, String, Math, Object});
function activateEdge(edgeKey) {
  const target = {dataset: {relationKey: 'relation', edgeKey}, closest() {return this;},
    hasAttribute() {return false;}};
  handlers.click({target});
  return element('detail').innerHTML;
}
const source = activateEdge('edge-a');
assert.match(source, /source role/);
assert.match(source, /source-field/);
assert.match(source, /Line\.ownerField/);
assert.match(source, /Document\.identityField/);
const pathSection = source.match(/<h3>本条连线记录的路径（保留原顺序）<\/h3><p>(.*?)<\/p>/);
assert.ok(pathSection, 'selected edge exposes its saved ordered path');
assert.deepEqual([...pathSection[1].matchAll(/data-open="([^"]+)"/g)].map(m => m[1]), ['doc', 'line', 'doc', 'line', 'doc']);
const intermediateSection = source.match(/<h3>经由对象<\/h3><p>(.*?)<\/p>/);
assert.ok(intermediateSection, 'relation exposes saved intermediate refs');
assert.deepEqual([...intermediateSection[1].matchAll(/data-open="([^"]+)"/g)].map(m => m[1]), ['line', 'line']);
for (const retained of ['common-holder', 'common-target', 'common-condition', 'common-action', 'common-result']) {
  assert.ok(source.includes(retained), 'relation-level detail remains visible: ' + retained);
}
assert.doesNotMatch(source, /target-field/);
const target = activateEdge('edge-b');
assert.match(target, /target role/);
assert.match(target, /target-field/);
assert.ok(target.includes('common-holder'), 'relation-level field remains visible for the second edge');
assert.doesNotMatch(target, /source-field/);
assert.doesNotMatch(target, /本条连线记录的路径（保留原顺序）/, 'no path is invented for an edge without one');
const reviewedMarkup = element('reviewed-list').innerHTML;
assert.equal((reviewedMarkup.match(/data-reviewed-index=/g) || []).length, 23,
  'all saved statements are independently clickable');
for (const literal of reviewedTexts) assert.ok(reviewedMarkup.includes(literal), `literal retained: ${literal}`);
reviewedTexts.forEach((literal, index) => {
  const button = {dataset: {reviewedIndex: String(index)}, closest() {return this;}, hasAttribute() {return false;}};
  handlers.click({target: button});
  assert.ok(element('detail').innerHTML.includes(literal), `clicked literal retained: ${literal}`);
});
const reviewedButton = {dataset: {reviewedIndex: '4'}, closest() {return this;}, hasAttribute() {return false;}};
handlers.click({target: reviewedButton});
const reviewDetail = element('detail').innerHTML;
for (const literal of ['Fixture scope', 'review-05', 'SAVE_PERMISSION', 'fixture-author', 'source-fixture']) {
  assert.ok(reviewDetail.includes(literal), `selected reviewed detail retains: ${literal}`);
}
assert.doesNotMatch(reviewDetail, /PRIVATE_RAW|\/Users\/fixture\/private-source/);
assert.doesNotMatch(reviewDetail, /data-open="relation"/, 'opaque ref is not guessed as a relation');
console.log('edge-specific details and reviewed statements preserved');
