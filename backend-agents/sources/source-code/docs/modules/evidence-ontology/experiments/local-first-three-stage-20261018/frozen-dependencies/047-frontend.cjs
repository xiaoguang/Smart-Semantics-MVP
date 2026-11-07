// Experiment-only projection of frozen text using the already installed parser.
const fs = require('node:fs');
const parser = require('../../tools/frontend-syntax-helper/node_modules/vue-eslint-parser');
const packet = JSON.parse(fs.readFileSync(process.argv[2], 'utf8'));
const units = new Map(packet.sourceUnits.map(u => [u.bodyRef, u]));
const layout = new Set(['class','style','width','height','size','gutter','span','lg','md','sm','xs','xl','xxl','align','bordered','loading','confirmLoading','visible','forceRender','keyboard','fullscreen','switchFullscreen','labelCol','wrapperCol','scroll']);
const result = {};
for (const body of packet.bodies) {
  const unit = units.get(body.bodyRef);
  if (!unit || unit.kind !== 'RECOVERED_PAGE_SOURCE') continue;
  const source = body.exactText;
  const parsed = parser.parseForESLint(source, {filePath:'Frozen.vue',sourceType:'module',ecmaVersion:'latest',ecmaFeatures:{jsx:true}});
  const segments = [];
  function add(node, kind, owner, depth) {
    const [start,end] = node.range;
    segments.push({start,end,kind,owner,depth,text:source.slice(start,end)});
  }
  // Retain the entire existing script: requests, callbacks, defaults, validation,
  // quantity labels and configuration overrides must not be guessed away.
  add(parsed.ast, 'script', null, 0);
  function visit(node, depth=0) {
    if (node.type === 'VElement') {
      for (const a of node.startTag.attributes) {
        const key = a.key;
        let name = typeof key.name === 'string' ? key.name : key.name?.name;
        if (a.directive && name === 'bind') name = key.argument?.name || '';
        if (!layout.has(name)) add(a, 'templateAttribute', node.range[0], depth);
      }
      for (const child of node.children) visit(child, depth+1);
    } else if (node.type === 'VText' && node.value.trim()) {
      add(node, 'businessText', node.parent?.range?.[0] ?? null, depth);
    } else if (node.type === 'VExpressionContainer') {
      add(node, 'templateExpression', node.parent?.range?.[0] ?? null, depth);
    }
  }
  visit(parsed.ast.templateBody);
  segments.sort((a,b)=>a.start-b.start);
  for (const s of segments) {
    if (source.slice(s.start,s.end) !== s.text) throw Error('Range drift');
  }
  result[body.bodyRef] = {segments, originalUtf8Bytes:Buffer.byteLength(source), retainedUtf8Bytes:segments.reduce((n,s)=>n+Buffer.byteLength(s.text),0), parser:'vue-eslint-parser@10.4.1', rangeEncoding:'UTF16'};
}
process.stdout.write(JSON.stringify(result));
