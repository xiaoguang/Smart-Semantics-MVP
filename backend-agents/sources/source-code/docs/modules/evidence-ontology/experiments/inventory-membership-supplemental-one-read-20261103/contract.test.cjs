const {test}=require('node:test');const a=require('node:assert/strict');
const c=require('./contract.cjs');
const grant={stableIdentity:'old-stock',oldHistorySha256:'old-history',maxAdditionalStarts:1,originalUsed:3};
test('same target may use explicit supplementary one without resetting old history',()=>a.equal(c.checkGrant(grant,'old-stock','old-history',false),true));
test('missing or drifted grant cannot dispatch',()=>{for(const g of [null,{...grant,maxAdditionalStarts:2},{...grant,originalUsed:0},{...grant,stableIdentity:'renamed'}])a.throws(()=>c.checkGrant(g,'old-stock','old-history',false));});
test('reserved or unknown supplementary start cannot dispatch again',()=>a.throws(()=>c.checkGrant(grant,'old-stock','old-history',true)));
const src=[{ref:'S1',text:'alpha\nbeta\ngamma'}];
test('continuous source citation is validated, invented splice refused',()=>{a.equal(c.citation({sourceRef:'S1',quote:'alpha\nbeta'},src),true);a.throws(()=>c.citation({sourceRef:'S1',quote:'alpha\ngamma'},src));a.throws(()=>c.citation({sourceRef:'S2',quote:'beta'},src));});
test('only model PART_OF with precise scope can authorize experimental nesting',()=>{
 const p={parentRef:'parent',decision:'PART_OF',scope:'operation range',reason:'model interpretation',evidence:[{sourceRef:'S1',quote:'beta'}],conditions:[],limitations:[]};
 a.equal(c.canNest(p,src,['parent']),true);a.equal(c.canNest({...p,decision:'ASSOCIATION'},src,['parent']),false);a.equal(c.canNest({...p,decision:'UNRESOLVED'},src,['parent']),false);a.throws(()=>c.canNest({...p,parentRef:'unknown'},src,['parent']));
});
test('line-ending recovery returns the exact source, never a stitched citation',()=>{
 const units=[{ref:'S1',text:'alpha\r\nbeta\r\ngamma'}];
 a.equal(c.recoverCitation({sourceRef:'S1',quote:'alpha\nbeta'},units).exactQuote,'alpha\r\nbeta');
 a.throws(()=>c.recoverCitation({sourceRef:'S1',quote:'alpha\ngamma'},units));
});
