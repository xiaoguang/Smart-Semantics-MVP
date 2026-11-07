const fs=require('node:fs');
const path=require('node:path');
const assert=require('node:assert/strict');
const {chromium}=require(process.env.PLAYWRIGHT_MODULE||'playwright');
const w=process.env.EXPERIMENT_DIR||__dirname;
const base=process.env.PREVIEW_BASE_URL||'http://127.0.0.1:50818';
assert(['127.0.0.1','localhost'].includes(new URL(base).hostname),'local preview only');
let browser;
(async()=>{
 browser=await chromium.launch({headless:true});
 const page=await browser.newPage({viewport:{width:1440,height:1000}});
 const control=await browser.newPage({viewport:{width:1440,height:1000}});
 const errors=[];page.on('pageerror',e=>errors.push(e.message));
 await page.goto(base+'/'+encodeURIComponent('业务本体全景-库存零模型核对-20261103.html'),{waitUntil:'networkidle'});
 await control.goto(base+'/baseline-production.html',{waitUntil:'networkidle'});
 const layer=JSON.parse(await page.locator('#inventory-review-data').textContent());
 const data=JSON.parse(await page.locator('#business-view-data').textContent());
 const objects=new Map(data.objects.map(o=>[o.id||o.key,o]));
 assert(await page.locator('#zero-model-experiment-notice').isVisible());
 const snapshot=async p=>({
  nodes:await p.locator('#graph [data-node-key]').evaluateAll(ns=>ns.map(n=>({
   key:n.dataset.nodeKey,transform:n.getAttribute('transform'),
   rectangle:n.querySelector('rect')?.outerHTML,
   labels:[...n.querySelectorAll('text:not([data-support-badge])')].map(t=>t.textContent)}))),
  edges:await p.locator('#graph [data-relation-key]').evaluateAll(ns=>ns.map(n=>n.outerHTML))
 });
 const scopeRefs=await page.locator('[data-scope-id]').evaluateAll(ns=>ns.map(n=>n.dataset.scopeId));
 assert.deepEqual(scopeRefs,await control.locator('[data-scope-id]').evaluateAll(ns=>ns.map(n=>n.dataset.scopeId)));
 const graphChecks=[];
 for(const ref of [null,...scopeRefs]){
  for(const p of [page,control]){
   if(ref===null)await p.locator('#overview').click();
   else{
    const target=p.locator('[data-scope-id="'+ref+'"]');
    if(!await target.isVisible())await p.locator('details.scope-menu > summary').click();
    await target.click();
   }
  }
  const current=await snapshot(page),old=await snapshot(control);assert.deepEqual(current,old,'graph changed: '+ref);
  const badges=await page.locator('#graph [data-support-object]').evaluateAll(ns=>ns.map(n=>({ref:n.dataset.supportObject,badges:n.querySelectorAll('[data-support-badge]').length})));
  for(const t of layer.targets){
   const present=current.nodes.some(n=>n.key===t.objectRef);
   assert.equal(badges.filter(b=>b.ref===t.objectRef).length,present?1:0);
  }
  for(const b of badges)assert.equal(b.badges,1);
  graphChecks.push({scopeRef:ref||'OVERVIEW',nodes:current.nodes.length,edges:current.edges.length,identical:true,badges:badges.length});
 }
 await page.locator('#overview').click();
 const category=ref=>({BUSINESS:'objects',CONTENT:'contents',OBSERVATION:'observations'})[objects.get(ref)?.displayRole]||'supporting';
 async function close(){if(await page.locator('#record-dialog').isVisible())await page.locator('#close-detail').click();}
 async function openObject(ref){await close();await page.locator('[data-cat="'+category(ref)+'"]').click();await page.locator('#search').fill('');await page.locator('#list [data-open="'+ref+'"]').click();}
 const panelClicks=[];
 for(const panel of layer.associationPanels){
  await openObject(panel.entryObjectRef);
  await page.locator('#detail [data-support-link="'+panel.supportObjectRef+'"]').click();
  assert.equal(await page.locator('#detail h2').textContent(),objects.get(panel.supportObjectRef).name);
  assert((await page.locator('#detail').innerText()).includes('本次没有新增父子归属'));
  panelClicks.push({entryObjectRef:panel.entryObjectRef,supportObjectRef:panel.supportObjectRef,clicked:true});
 }
 const heldChecks=[];
 for(const held of layer.heldPanelProposals){
  await openObject(held.entryObjectRef);
  assert.equal(await page.locator('#detail [data-support-link="'+held.supportObjectRef+'"]').count(),0);
  assert.equal(await page.locator('#detail [data-held-support="'+held.supportObjectRef+'"]').count(),1);
  heldChecks.push({entryObjectRef:held.entryObjectRef,supportObjectRef:held.supportObjectRef,newEntryInvented:false});
 }
 const conditionClicks=[];
 for(const row of layer.conditionContexts){
  await openObject(row.wholeRef);
  const item=page.locator('#detail [data-condition-ref="'+row.conditionRef+'"]').first();
  await item.locator('summary').click();
  assert((await item.innerText()).includes(row.originalCondition));
  assert((await item.innerText()).includes('未新增组成条件判断'));
  await item.locator('[data-open="'+row.sourceRecordRef+'"]').click();
  conditionClicks.push({conditionRef:row.conditionRef,originalRecordRef:row.sourceRecordRef,clicked:true});
 }
 const old=JSON.parse(fs.readFileSync(path.join(w,'inputs.json')));
 const protection=JSON.parse(fs.readFileSync(path.join(old.priorHandoff,'protected-before.json')));
 const repaired=[];
 for(const ref of Object.keys(protection.fourRepairs)){
  await close();await page.locator('[data-cat="relations"]').click();
  const group=(data.semanticCorrespondenceResolution.displayGroups||[]).find(g=>g.applied&&g.memberRefs.includes(ref));
  const visible=group?.primaryRef||ref;
  await page.locator('#list [data-open="'+visible+'"]').click();
  if(visible!==ref)await page.locator('#detail [data-open="'+ref+'"]').first().click();
  const text=await page.locator('#detail').innerText();
  for(const label of ['连接字段','条件','动作','结果'])assert(text.includes(label));
  repaired.push({recordRef:ref,clicked:true,fieldsConditionsActionsResultsVisible:true});
 }
 await openObject(layer.targets[0].objectRef);
 await page.locator('#detail [data-inventory-review]').screenshot({path:path.join(w,'inventory-review-section.png')});
 await page.screenshot({path:path.join(w,'inventory-detail.png'),fullPage:false});
 await close();await page.locator('#overview').click();
 await page.screenshot({path:path.join(w,'overview-with-support-labels.png'),fullPage:false});
 assert.equal(errors.length,0);
 const result={status:'PASS_REAL_BROWSER_CLICK',browser:'Playwright Chromium headless',graphChecks,panelClicks,heldChecks,conditionClicks,repaired,pageErrors:errors};
 fs.writeFileSync(path.join(w,'browser-receipt.json'),JSON.stringify(result,null,2)+'\n');
 console.log(JSON.stringify({status:result.status,graphs:graphChecks.length,panels:panelClicks.length,held:heldChecks.length,conditions:conditionClicks.length,repaired:repaired.length,pageErrors:errors.length}));
 await browser.close();
})().catch(async e=>{console.error(e);if(browser)await browser.close();process.exitCode=1});
