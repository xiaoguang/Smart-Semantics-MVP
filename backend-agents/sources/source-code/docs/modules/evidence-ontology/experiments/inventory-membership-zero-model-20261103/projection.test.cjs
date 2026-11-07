const {test}=require('node:test');
const assert=require('node:assert/strict');
const fs=require('node:fs');
const path=require('node:path');
const root=process.env.EXPERIMENT_DIR||__dirname;
const original=JSON.parse(fs.readFileSync(path.join(root,'source-catalog.json')));
const candidate=JSON.parse(fs.readFileSync(path.join(root,'candidate-view.json')));
const candidateSource=candidate.sourceCatalog||candidate;
const layer=candidate.zeroModelInventoryReview;
const objects=new Map(original.derivedView.effectiveCatalog.objects.map(o=>[o.id||o.key,o]));
const relations=new Map(original.derivedView.effectiveCatalog.relations.map(r=>[r.id||r.key,r]));
test('produces a separate experimental review without changing the published business dataset',()=>{
 assert.equal(layer?.schemaVersion,'inventory-membership-zero-model-review-v1');
 assert.deepEqual(candidateSource,original);assert.equal(layer.officiallyPublished,false);assert.equal(layer.newModelStarts,0);
});
test('identity, unresolved composition and display role are separate for both actual targets',()=>{
 assert.equal(layer?.targets.length,2);
 for(const t of layer.targets){
  assert.equal(objects.get(t.objectRef).displayRole,'SUPPORT');
  assert.equal(t.identity,objects.get(t.objectRef).identity);
  assert.equal(t.contentParent,null);assert.equal(t.membershipState,'NO_NEW_ADOPTED_COMPOSITION');
  assert.equal(t.presentationRole,'SUPPORT');assert.equal(t.oldBoundaryClaim,'INDEPENDENT');
  assert.equal(t.oldBoundaryClaimAcceptedAsNoComposition,false);
  const originalSlot=original.derivedView.reviewedComposition.unresolvedSlots.find(s=>s.slotRef===t.unresolvedSlot.slotRef);
  assert.deepEqual(t.unresolvedSlot,originalSlot);
 }
});
test('source-operation conditions keep their original arrays and never become composition conditions',()=>{
 assert.ok(layer?.conditionContexts.length>0);
 for(const row of layer.conditionContexts){
  const rel=relations.get(row.sourceRecordRef);assert.ok(rel);
  assert.deepEqual(row.originalCondition,rel.conditions[row.sourceConditionIndex]);
  assert.deepEqual(row.originalActions,rel.actions||[]);
  assert.equal(row.compositionApplicability,'UNRESOLVED');
  assert.equal(row.originalConditionUse,'SOURCE_LINK_CONDITIONS_NOT_ADOPTED_AS_COMPOSITION_CONSTRAINTS');
 }
 for(const ref of ['l11/condition/0','l291/condition/0'])assert.ok(layer.conditionContexts.some(x=>x.conditionRef===ref));
});
test('every relation-panel entry has actual published endpoints and preserves the complete relation',()=>{
 assert.ok(layer?.associationPanels.length>0);
 for(const p of layer.associationPanels){
  assert.equal(p.mode,'RELATED_PANEL');assert.equal(p.claimsComposition,false);
  assert.ok(p.relations.length>0);
  for(const r of p.relations){
   assert.deepEqual(r,relations.get(r.id||r.key));
   assert.deepEqual(new Set([r.from,r.to]),new Set([p.entryObjectRef,p.supportObjectRef]));
  }
 }
});
test('a raw display proposal without a published relation is held, not silently made into an edge',()=>{
 assert.ok(layer?.heldPanelProposals.length>0);
 for(const p of layer.heldPanelProposals){
  assert.equal(p.reasonCode,'NO_DIRECT_PUBLISHED_RELATION');
  assert.ok(![...relations.values()].some(r=>new Set([r.from,r.to]).size===2&&[r.from,r.to].includes(p.entryObjectRef)&&[r.from,r.to].includes(p.supportObjectRef)));
 }
});
test('the later exact explanation quarantine overrides broad whole-object acceptance',()=>{
 assert.ok(layer?.leafQualifications.some(x=>x.action==='OMIT_THIS_EXPLANATION_ONLY_FROM_NEW_VIEW'));
 for(const x of layer.leafQualifications){assert.equal(x.originalRawUnchanged,true);assert.ok(x.pointer.endsWith('/reason'));}
});
test('seven facts, four repairs, three operation pairs, all graphs and their order remain unchanged',()=>{
 assert.equal(candidateSource.derivedView.reviewedComposition.facts.length,7);
 assert.deepEqual(candidateSource.derivedView,original.derivedView);
 assert.deepEqual(candidateSource.derivedView.semanticCorrespondenceResolution.operationPairDecisions,
  original.derivedView.semanticCorrespondenceResolution.operationPairDecisions);
});
test('the existing production HTML dataset and template remain intact below the experimental extension',()=>{
 const html=fs.readFileSync(path.join(root,'public/业务本体全景-库存零模型核对-20261103.html'),'utf8');
 const baseline=fs.readFileSync(path.join(root,'baseline-production.html'),'utf8');
 const embedded=(text,id)=>JSON.parse(text.match(new RegExp('<script id="'+id+'" type="application/json">([\\s\\S]*?)</script>'))[1]);
 assert.deepEqual(embedded(html,'business-view-data'),embedded(baseline,'business-view-data'));
 assert.deepEqual(embedded(html,'reviewed-composition-data'),embedded(baseline,'reviewed-composition-data'));
 assert.deepEqual(embedded(html,'inventory-review-data'),layer);
 assert.ok(html.includes(baseline.slice(0,baseline.lastIndexOf('</body>'))));
});
test('condition strings and old operation context match without inventing a normalized operation code',()=>{
 for(const c of layer.conditionContexts){
  assert.equal(c.originalTextMatchesCurrentCondition,true);
  assert.deepEqual(c.sourceOperation,relations.get(c.sourceRecordRef).operation||null);
 }
});
test('quarantine digests keep the original canonical JSON value encoding',()=>{
 const crypto=require('node:crypto');
 for(const q of layer.leafQualifications){
  assert.equal(q.valueHashRepresentation,'CANONICAL_JSON_VALUE');
  assert.equal(crypto.createHash('sha256').update(JSON.stringify(q.originalValue)).digest('hex'),q.valueSha256);
 }
});
