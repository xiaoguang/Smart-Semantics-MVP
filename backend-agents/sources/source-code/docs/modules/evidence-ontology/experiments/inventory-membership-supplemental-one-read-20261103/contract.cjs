const a=require('node:assert/strict');
exports.checkGrant=(grant,stable,history,alreadyReserved)=>{
 a.ok(grant&&!alreadyReserved,'ADDITIONAL_START_NOT_AVAILABLE');
 a.equal(grant.stableIdentity,stable,'STABLE_TARGET');a.equal(grant.oldHistorySha256,history,'OLD_HISTORY');
 a.equal(grant.originalUsed,3,'ORIGINAL_THREE_MUST_REMAIN');a.equal(grant.maxAdditionalStarts,1,'ONE_EXTRA_ONLY');return true;
};
exports.citation=(c,src)=>{const u=src.find(u=>u.ref===c.sourceRef);a.ok(u&&typeof c.quote==='string'&&c.quote.trim().length>=4&&u.text.includes(c.quote),'CONTINUOUS_SOURCE');return true;};
exports.recoverCitation=(c,src)=>{
 const u=src.find(u=>u.ref===c.sourceRef);a.ok(u&&typeof c.quote==='string'&&c.quote.trim().length>=4,'SOURCE_REQUIRED');
 const normalized=u.text.replace(/\r\n/g,'\n'),quote=c.quote.replace(/\r\n/g,'\n');const at=normalized.indexOf(quote);
 a.ok(at>=0,'SOURCE_NOT_CONTINUOUS');a.ok(normalized.indexOf(quote,at+1)<0,'AMBIGUOUS_CONTINUOUS_SOURCE');
 const offsets=[];for(let i=0;i<u.text.length;i++){if(u.text[i]==='\r'&&u.text[i+1]==='\n')continue;offsets.push(i);}offsets.push(u.text.length);
 const start=offsets[at],end=offsets[at+quote.length-1]+1;const exactQuote=u.text.slice(start,end);
 a.equal(exactQuote.replace(/\r\n/g,'\n'),quote);return{...c,exactQuote,lineEndingRecovered:exactQuote!==c.quote};
};
exports.canNest=(p,src,allowed)=>{
 a.ok(allowed.includes(p.parentRef),'PARENT_REF');a.ok(p.scope.trim()&&p.reason.trim(),'SCOPE_REQUIRED');
 a.ok(p.evidence.length,'EVIDENCE_REQUIRED');p.evidence.forEach(c=>exports.citation(c,src));
 return p.decision==='PART_OF';
};
