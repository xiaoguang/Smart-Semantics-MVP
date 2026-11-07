package org.sourceanalysis.app.analysis.knowledge;

import com.fasterxml.jackson.databind.node.ObjectNode;

/** Adds adopted composition details to the unchanged v6 template and its structured reading. */
public final class OntologyReviewedCompositionPresentation {
  private OntologyReviewedCompositionPresentation() {}

  public static ObjectNode scopedReading(ObjectNode catalog) {
    ObjectNode data = reading(catalog);
    ObjectNode scoped = scopedLayer(catalog);
    data.set("scopedRelations", scoped.deepCopy());
    ObjectNode index = data.putObject("itemIndex");
    for (String kind : java.util.List.of("objects", "relations", "records"))
      for (var row : data.path(kind)) {
        String ref = row.path("id").asText(row.path("key").asText());
        if (!ref.isBlank()) index.putObject("base:" + kind + ":" + ref).put("category", kind)
            .put("recordRef", ref).put("origin", "BASE_CATALOG");
      }
    for (String bucket : java.util.List.of("adoptedItems", "candidateItems", "isolatedItems", "facets", "identityAssessments", "displaySuggestions", "boundaryDecisions", "explanationSupplements"))
      for (var item : scoped.path(bucket)) {
        String ref = item.path("itemRef").asText();
        if (ref.isBlank() || index.has(ref)) throw new IllegalArgumentException("SCOPED_ITEM_IDENTITY");
        index.putObject(ref).put("origin", "SCOPED_RELATION").put("bucket", bucket)
            .put("disposition", item.path("disposition").asText());
      }
    for (var item : scoped.path("liveAmendments")) {
      String ref = "live:" + item.path("atomRef").asText();
      if (ref.equals("live:") || index.has(ref)) throw new IllegalArgumentException("SCOPED_LIVE_ITEM_IDENTITY");
      index.putObject(ref).put("origin", "SCOPED_LIVE_READING").put("bucket", "liveAmendments")
          .put("recordRef", item.path("recordRef").asText()).put("disposition", "ADOPTED");
      if(hasQuestionDispositions(scoped) && item.path("itemRef").isTextual())
        index.putObject(item.path("itemRef").asText()).put("origin","SCOPED_LIVE_READING")
            .put("bucket","liveAmendments").put("recordRef",item.path("recordRef").asText()).put("disposition","ADOPTED");
    }
    if(hasQuestionDispositions(scoped)) for(var item:scoped.path(hasCitationLifecycleIndex(scoped)?"currentQuestionDispositions":"liveQuestionDispositions"))
      index.putObject("question:"+item.path("proposalTaskRef").asText()+":"+item.path("questionRef").asText())
          .put("origin","SCOPED_LIVE_QUESTION").put("bucket","liveQuestionDispositions").put("questionRef",item.path("questionRef").asText());
    if (hasCitationLifecycleIndex(scoped)) for (var entry : scoped.path("evidenceIndex")) {
      String ref = entry.path("itemRef").asText();
      if (!index.has(ref)) throw new IllegalArgumentException("SCOPED_EVIDENCE_ITEM_IDENTITY");
      ((ObjectNode) index.path(ref)).withArray("evidence").add(entry.deepCopy());
    }
    return data;
  }

  public static String scopedMarkdown(ObjectNode catalog) {
    if(atomicLayer(scopedLayer(catalog))){
      StringBuilder out=new StringBuilder(markdown(catalog)).append("\n## 已采用关联及分项\n\n");
      for(String bucket:java.util.List.of("adoptedItems","facets","boundaryDecisions","explanationSupplements","candidateItems","isolatedItems"))
        for(var item:scopedLayer(catalog).path(bucket))out.append("- ").append(item.path("itemRef").asText()).append(" / ")
            .append(item.path("disposition").asText()).append(" / ").append(item.path("facet").asText(item.path("kind").asText()))
            .append("：").append(scopedExplanation((ObjectNode)item).replace('\n',' ')).append('\n');
      if (liveLayer(scopedLayer(catalog))) {
        out.append(evidenceHistory(catalog) ? "\n## 已采用阅读历史\n\n" : "\n## 本次阅读确认\n\n");
        for (var item : scopedLayer(catalog).path("liveAmendments"))
          out.append("- ").append(item.path("recordRef").asText()).append(" / ").append(item.path("field").asText())
              .append("：").append(item.path("after").isTextual() ? item.path("after").asText() : item.path("after").toString()).append('\n');
      }
      if(hasQuestionDispositions(scopedLayer(catalog))) {
        out.append(evidenceHistory(catalog) ? "\n## 继承的问题处置\n\n" : "\n## 本次问题处置\n\n");
        for(var question:scopedLayer(catalog).path(hasCitationLifecycleIndex(scopedLayer(catalog))?"currentQuestionDispositions":"liveQuestionDispositions"))
          out.append("- ").append(question.path("questionRef").asText()).append(" / ").append(question.path("status").asText())
              .append("：").append(question.toString()).append('\n');
        for(var item:scopedLayer(catalog).path("displaySuggestions"))
          out.append("- 查看方式建议 / ").append(item.path("itemRef").asText()).append(" / ")
              .append(item.path("disposition").asText()).append("：").append(scopedExplanation((ObjectNode)item)).append('\n');
        if (hasCitationLifecycleIndex(scopedLayer(catalog))) {
          out.append("\n## 当前与历史依据\n\n");
          for (var evidence : scopedLayer(catalog).path("evidenceIndex"))
            out.append("- ").append("CURRENT".equals(evidence.path("status").asText()) ? "当前" : "历史")
                .append(" / ").append(evidence.path("itemRef").asText()).append(" / ")
                .append(evidence.path("citationIndex").asInt()).append("：")
                .append(evidence.path("citation").toString()).append('\n');
        }
      }
      return out.toString();
    }
    StringBuilder out = new StringBuilder(markdown(catalog)).append("\n## 已采用的关联\n\n");
    for (var item : scopedLayer(catalog).path("adoptedItems"))
      out.append("- ").append(item.path("fromRef").asText()).append("PART_WHOLE".equals(item.path("kind").asText()) ? " → " : " ↔ ")
          .append(item.path("toRef").asText()).append("（").append(item.path("itemRef").asText()).append("）\n")
          .append("  ").append(scopedExplanation((ObjectNode)item).replace('\n', ' ')).append('\n');
    out.append("\n## 候选分项与隔离\n\n");
    for (String bucket : java.util.List.of("candidateItems", "isolatedItems", "facets", "identityAssessments", "displaySuggestions"))
      for (var item : scopedLayer(catalog).path(bucket))
        out.append("- ").append(item.path("itemRef").asText()).append("：")
            .append(item.path("kind").asText()).append(" / ").append(item.path("disposition").asText())
            .append(" / ").append(item.path("sourceCheck").asText()).append("；没有据此改动已采用业务。\n");
    return out.toString();
  }

  private static String scopedExplanation(ObjectNode item) {
    String pointer=item.at("/sourcePositions/0/pointer").asText();
    for (var q:item.path("qualifiedFacets"))
      if ((pointer+"/reason").equals(q.path("pointer").asText())) return "原解释已隔离；关联两端及原出处保留。";
    for (String field:java.util.List.of("text","reason","meaning","businessMeaning"))
      if (item.path("originalClaim").path(field).isTextual()) return item.path("originalClaim").path(field).asText();
    return "";
  }

  public static String scopedHtml(ObjectNode catalog) {
    String html = html(catalog);
    String json = scopedLayer(catalog).toString().replace("<", "\\u003c");
    int end = html.lastIndexOf("</body>");
    if (end < 0) throw new IllegalArgumentException("SCOPED_TEMPLATE_BODY_MISSING");
    boolean migration = evidenceHistory(catalog);
    return html.substring(0, end) + (migration ? "<p id=\"evidence-history-migration\">沿用已采用原答，仅迁移指定依据；本次未启动模型。</p>" : "") + "<script id=\"scoped-relation-data\" type=\"application/json\">"
        + json + "</script>" + (atomicLayer(scopedLayer(catalog))?atomicScript():SCOPED_SCRIPT)
        + (liveLayer(scopedLayer(catalog)) ? LIVE_SCRIPT : "")
        + (hasQuestionDispositions(scopedLayer(catalog)) ? QUESTION_SCRIPT : "")
        + html.substring(end);
  }

  private static boolean evidenceHistory(ObjectNode catalog) {
    return java.util.Set.of(OntologyReviewedComposition.EVIDENCE_HISTORY_RECIPE,
        OntologyCitationLifecycleContract.recipe(true)).contains(catalog.path("recipeVersion").asText());
  }

  private static boolean atomicLayer(ObjectNode layer) {
    return java.util.Set.of(OntologyReviewedComposition.SCOPED_REPAIR_VIEW_VERSION,
        OntologyReviewedComposition.SCOPED_LIVE_VIEW_VERSION,OntologyReviewedComposition.SCOPED_LIVE_FULL_VIEW_VERSION,OntologyReviewedComposition.SCOPED_LIVE_V3_VIEW_VERSION).contains(layer.path("schemaVersion").asText());
  }

  private static boolean liveLayer(ObjectNode layer) {
    return OntologyReviewedComposition.SCOPED_LIVE_VIEW_VERSION.equals(layer.path("schemaVersion").asText())||hasQuestionDispositions(layer);
  }
  private static boolean hasQuestionDispositions(ObjectNode layer) {
    return OntologyReviewedComposition.SCOPED_LIVE_FULL_VIEW_VERSION.equals(layer.path("schemaVersion").asText()) || hasCitationLifecycleIndex(layer);
  }

  private static boolean hasCitationLifecycleIndex(ObjectNode layer) {
    return OntologyReviewedComposition.SCOPED_LIVE_V3_VIEW_VERSION.equals(layer.path("schemaVersion").asText());
  }

  private static ObjectNode scopedLayer(ObjectNode catalog) {
    var layer = catalog.path("derivedView").path("scopedRelations");
    if (!(layer instanceof ObjectNode value)
        || !java.util.Set.of(OntologyReviewedComposition.SCOPED_VIEW_VERSION,OntologyReviewedComposition.SCOPED_REPAIR_VIEW_VERSION,
            OntologyReviewedComposition.SCOPED_LIVE_VIEW_VERSION,OntologyReviewedComposition.SCOPED_LIVE_FULL_VIEW_VERSION,OntologyReviewedComposition.SCOPED_LIVE_V3_VIEW_VERSION).contains(value.path("schemaVersion").asText()))
      throw new IllegalArgumentException("SCOPED_RELATION_VIEW_REQUIRED");
    OntologyCatalogPublisher.requireCurrentPublicSafety(value, "/scopedRelations");
    return value;
  }

  private static final String QUESTION_SCRIPT="""
      <script>
      (()=>{
        const layer=JSON.parse(document.getElementById('scoped-relation-data').textContent);
        const questions=layer.currentQuestionDispositions||layer.liveQuestionDispositions||[],holder=document.getElementById('detail');
        if(!questions.length||!holder)return;
        const section=document.createElement('section');section.id='live-question-status';section.className='card';
        const title=document.createElement('h3');title.textContent=document.getElementById('evidence-history-migration')?'继承的问题处置':'本次阅读的问题处置';section.append(title);
        const labels={RESOLVED:'本题已核对',PARTIAL:'部分成立，仍有边界',UNRESOLVED:'仍需依据或判断'};
        questions.forEach((q,i)=>{const b=document.createElement('button');b.type='button';b.dataset.liveQuestion=String(i);b.dataset.open='live-question:'+i;b.textContent=(q.problem||q.questionRef)+' · '+(labels[q.status]||q.status);section.append(b);});
        document.body.insertBefore(section,document.querySelector('footer'));
        const raw=JSON.parse(document.getElementById('business-view-data').textContent),data=raw.effectiveCatalog||raw;
        const names=new Map((data.objects||raw.objects||[]).map(o=>[o.id||o.key,o.name]));
        const items=['adoptedItems','facets','boundaryDecisions','displaySuggestions'].flatMap(k=>layer[k]||[]);
        function enhance(){for(const box of holder.querySelectorAll('[data-scoped-detail]')){
          const item=items.find(x=>x.itemRef===box.dataset.scopedDetail);
          if(!item||!item.itemRef.startsWith('native:')||box.querySelector('[data-live-typed-fields]'))continue;
          const extra=document.createElement('section');extra.dataset.liveTypedFields=item.itemRef;
          const add=(name,text)=>{const p=document.createElement('p');p.textContent=name+'：'+text;extra.append(p);};
          if(item.partRef&&item.wholeRef)add('部分与整体',(names.get(item.partRef)||item.partRef)+' 属于 '+(names.get(item.wholeRef)||item.wholeRef));
          if(item.fromRef&&item.toRef)add('联系两端',(names.get(item.fromRef)||item.fromRef)+' → '+(names.get(item.toRef)||item.toRef));
          for(const c of item.connections||[])add('连接字段',c.sourceField+' → '+c.targetField+'；'+c.meaning);
          if((item.operationRefs||[]).length)add('适用操作',item.operationRefs.join('、'));
          if(item.fieldBindingCheck==='MODEL_REVIEWED_NOT_MACHINE_PROVEN')add('依据边界','字段联系经本次阅读和独立核对支持；未声明数据库外键或全局唯一');
          if(item.mode)add('查看方式建议',({RELATED_PANEL:'在相关对象中提供入口',SEPARATE:'保留独立查看入口',NEST:'按已采用的组成事实提供内嵌查看'}[item.mode]||item.mode)+'；展示建议不改变业务身份');
          box.append(extra);
        }}
        new MutationObserver(enhance).observe(holder,{childList:true,subtree:true});enhance();
        document.addEventListener('click',event=>{
          const button=event.target.closest('[data-live-question]');if(!button)return;
          const q=questions[Number(button.dataset.liveQuestion)];if(!q)return;
          event.preventDefault();event.stopImmediatePropagation();holder.replaceChildren();
          const h=document.createElement('h3');h.textContent=q.problem||q.questionRef;holder.append(h);
          const add=(label,value)=>{const line=document.createElement('p');line.textContent=label+'：'+value;holder.append(line);};
          add('结果',labels[q.status]||q.status);add('已采用或保留',(q.acceptedItemRefs||[]).join('、')||'本题没有新增成立项');
          for(const v of q.missingSources||[])add('还缺的材料',v);
          for(const v of q.unansweredRequirements||[])add('未覆盖',v.originalFragment+'；'+v.explanation);
          for(const v of q.reasons||[])add('分项原因',v.code||v.reason||'未通过');
          const dialog=document.getElementById('record-dialog');if(dialog&&!dialog.open)dialog.showModal();
        },true);
      })();
      </script>
      """;

  private static final String LIVE_SCRIPT = """
      <script>
      (()=>{
        const layer=JSON.parse(document.getElementById('scoped-relation-data').textContent);
        const raw=JSON.parse(document.getElementById('business-view-data').textContent),data=raw.effectiveCatalog||raw;
        const migration=!!document.getElementById('evidence-history-migration');
        const changes=layer.liveAmendments||[], records=[...(data.objects||[]),...(data.records||[]),...(data.relations||[])];
        const names={name:'名称',meaning:'业务含义',identity:'业务标识',businessUnit:'业务单位',valueType:'值类型',owners:'所属对象'};
        let active='';const holder=document.getElementById('detail');if(!holder)return;
        function detail(ref){
          const change=changes.find(c=>c.atomRef===ref);if(!change)return;
          const record=records.find(r=>(r.id||r.key)===change.recordRef);
          const box=document.createElement('section');box.dataset.scopedDetail='live:'+ref;box.dataset.liveAmendmentDetail=ref;
          const title=document.createElement('h3');title.textContent=(record?.name||change.recordRef)+' · '+(names[change.field]||change.field);box.append(title);
          const text=document.createElement('p');const value=migration&&record&&Object.hasOwn(record,change.field)?record[change.field]:change.after;
          text.textContent=typeof value==='string'?value:JSON.stringify(value);box.append(text);
          const sources=document.createElement('details'),summary=document.createElement('summary');summary.textContent=migration?'查看原阅读与独立核对来源':'查看本次阅读与独立核对来源';sources.append(summary);
          const evidence=(layer.evidenceIndex||[]).filter(e=>e.itemRef===change.itemRef);
          if(migration) for(const [status,label] of [['CURRENT','当前依据'],['HISTORICAL','历史依据']]){
            const entries=evidence.filter(e=>e.status===status);if(!entries.length)continue;
            const group=document.createElement('details');group.dataset.evidenceStatus=status;
            const heading=document.createElement('summary');heading.textContent=label;group.append(heading);
            for(const entry of entries){const line=document.createElement('p');const c=entry.citation;
              line.dataset.citationIndex=String(entry.citationIndex);
              line.textContent=c.unitRef+' · '+c.startLine+'–'+c.endLine+' 行';group.append(line);}
            box.append(group);
          }
          const pre=document.createElement('pre');pre.textContent=JSON.stringify({proposalTaskRef:change.proposalTaskRef,checkTaskRef:change.checkTaskRef,sourcePositions:change.sourcePositions,evidence},null,2);sources.append(pre);box.append(sources);
          holder.replaceChildren(box);
        }
        function append(){
          if(!active||holder.querySelector('[data-live-notes],[data-live-amendment-detail]'))return;
          const selected=changes.filter(c=>c.recordRef===active||records.some(r=>(r.id||r.key)===c.recordRef&&(r.owners||[]).includes(active)));
          if(!selected.length)return;const box=document.createElement('section');box.dataset.liveNotes=active;
          const title=document.createElement('h4');title.textContent=migration?'已采用阅读及依据':'本次阅读确认';box.append(title);
          for(const item of selected){const b=document.createElement('button');b.type='button';b.dataset.liveAmendment=item.atomRef;
            const evidence=(layer.evidenceIndex||[]).filter(e=>e.itemRef===item.itemRef);
            const history=evidence.length>0&&evidence.every(e=>e.status==='HISTORICAL');
            b.textContent='查看'+(names[item.field]||item.field)+(history?'的历史依据':'及来源');box.append(b);}holder.append(box);
        }
        document.addEventListener('click',event=>{
          const button=event.target.closest('[data-live-amendment]');if(button){event.preventDefault();event.stopImmediatePropagation();detail(button.dataset.liveAmendment);return;}
          const node=event.target.closest('[data-open],[data-type],[data-node-key],[data-relation-key]');
          if(node){active=node.dataset.open||node.dataset.type||node.dataset.nodeKey||node.dataset.relationKey||'';queueMicrotask(append);}
        },true);
        new MutationObserver(append).observe(holder,{childList:true});
      })();
      </script>
      """;

  private static final String SCOPED_SCRIPT = """
      <script>
      (()=>{
        const root=document.getElementById('scoped-relation-data'),base=document.getElementById('business-view-data');
        if(!root||!base)return;
        const layer=JSON.parse(root.textContent),data=JSON.parse(base.textContent);
        const names=new Map((data.objects||[]).map(o=>[o.id||o.key,o.name]));
        const facts=layer.adoptedItems||[];
        const proposals=['candidateItems','isolatedItems','facets','identityAssessments','displaySuggestions'].flatMap(k=>layer[k]||[]);
        const allItems=[...facts,...proposals];let active='';
        function paragraph(holder,value){const p=document.createElement('p');p.textContent=value;holder.append(p);}
        function detail(ref){
          const fact=allItems.find(f=>f.itemRef===ref),holder=document.getElementById('detail');
          if(!fact||!holder)return;
          const box=document.createElement('section');box.dataset.scopedDetail=ref;
          const h=document.createElement('h3');h.textContent=(names.get(fact.fromRef)||fact.fromRef||'原答分项')+(fact.kind==='PART_WHOLE'?' → ':' ↔ ')+(names.get(fact.toRef)||fact.toRef||fact.kind);box.append(h);
          const pointer=fact.sourcePositions?.[0]?.pointer;
          const qualified=(fact.qualifiedFacets||[]).some(q=>q.pointer===pointer+'/reason');
          paragraph(box,qualified?'原解释已隔离；关联两端及原出处保留。':fact.originalClaim.reason||fact.originalClaim.meaning||fact.originalClaim.businessMeaning||'');
          paragraph(box,fact.disposition!=='ADOPTED'?'这是原答中的候选分项，尚未采用为业务结论。':
            fact.kind==='ASSOCIATION'?'这是一条普通关联；没有据此认定组成归属或全生命周期位置。':
            fact.kind==='PART_WHOLE'?'这是一条限定范围的部分—整体事实，不自动声明排他或完整生命周期依附。':'这个分项已有单独接受决定，不扩大为完整关系或组成。');
          paragraph(box,'来源检查：'+fact.sourceCheck+'；语义审阅：'+fact.semanticReview+'；处置：'+fact.disposition);
          paragraph(box,'范围：'+(fact.scopeRef==='ORIGINAL_READING_SCOPE_NOT_REINTERPRETED'?'沿用原阅读范围，本次未扩展':fact.scopeRef));
          paragraph(box,'新增连接、约束、条件、动作和结果尚无本次采用；原答和原操作条件完整保留。');
          const d=document.createElement('details'),s=document.createElement('summary');s.textContent='查看原关联和出处';d.append(s);
          const pre=document.createElement('pre');pre.textContent=JSON.stringify({itemRef:fact.itemRef,originalClaim:fact.originalClaim,sourcePositions:fact.sourcePositions,qualifiedFacets:fact.qualifiedFacets},null,2);d.append(pre);box.append(d);
          holder.replaceChildren(box);
        }
        function append(){
          const holder=document.getElementById('detail');if(!holder||!active||holder.querySelector('[data-scoped-relations]')||holder.querySelector('[data-scoped-detail]'))return;
          const selected=facts.filter(f=>f.fromRef===active||f.toRef===active);
          const pending=proposals.filter(f=>f.fromRef===active||f.toRef===active);if(!selected.length&&!pending.length)return;
          const box=document.createElement('section');box.dataset.scopedRelations=active;
          const h=document.createElement('h4');h.textContent='相关业务对象';box.append(h);
          for(const fact of selected){const b=document.createElement('button');b.type='button';b.dataset.scopedRelation=fact.itemRef;
            const other=fact.fromRef===active?fact.toRef:fact.fromRef;b.textContent='查看与'+(names.get(other)||other)+'的关联';box.append(b);}
          if(pending.length){const more=document.createElement('details'),summary=document.createElement('summary');
            summary.textContent=(pending.some(x=>x.disposition==='ADOPTED')?'分项详情（':'候选分项（')+pending.length+'）';more.append(summary);
            for(const item of pending){const b=document.createElement('button');b.type='button';b.dataset.scopedRelation=item.itemRef;
              b.textContent=(item.facet||item.kind)+' · '+item.disposition;more.append(b);}box.append(more);}
          holder.append(box);
        }
        document.addEventListener('click',event=>{
          const relation=event.target.closest('[data-scoped-relation]');
          if(relation){event.preventDefault();event.stopImmediatePropagation();detail(relation.dataset.scopedRelation);return;}
          const target=event.target.closest('[data-open],[data-type],[data-node-key],[data-relation-key]');
          if(target){active=target.dataset.open||target.dataset.type||target.dataset.nodeKey||'';queueMicrotask(append);}
        },true);
        const holder=document.getElementById('detail');if(holder)new MutationObserver(append).observe(holder,{childList:true});
      })();
      </script>
      """;

  /** The v6 geometry is unchanged; this adapter only reads formal v2 records into existing detail panels. */
  private static String atomicScript(){
    return SCOPED_SCRIPT
        .replace("'facets','identityAssessments','displaySuggestions'", "'facets','identityAssessments','displaySuggestions','boundaryDecisions','explanationSupplements'")
        .replace("const h=document.createElement('h3');h.textContent=", "const h=document.createElement('h3');h.textContent=fact.kind==='OBJECT_BOUNDARY'?(names.get(fact.objectRef)||fact.objectRef)+' · 对象边界':")
        .replace("fact.originalClaim.reason||", "fact.originalClaim.text||fact.originalClaim.reason||")
        .replace("fact.scopeRef==='ORIGINAL_READING_SCOPE_NOT_REINTERPRETED'?'沿用原阅读范围，本次未扩展':fact.scopeRef", "fact.scopeRef==='ORIGINAL_READING_SCOPE_NOT_REINTERPRETED'?'沿用原阅读范围，本次未扩展':(fact.scopeRef||fact.scope)")
        .replace("paragraph(box,'新增连接、约束、条件、动作和结果尚无本次采用；原答和原操作条件完整保留。');", """
            if(fact.ownerRelationRef)paragraph(box,'所属关联：'+fact.ownerRelationRef);
            if(fact.boundaryDecision)paragraph(box,'限定结论：'+fact.boundaryDecision+'；此结论不自动改变父对象或展示归组。');
            for(const supplement of layer.explanationSupplements||[])if(supplement.ownerRelationRef===fact.itemRef){
              paragraph(box,'已采用补充解释：'+(supplement.originalClaim.text||supplement.originalClaim.meaning||supplement.originalClaim.reason||''));
              const b=document.createElement('button');b.type='button';b.dataset.scopedRelation=supplement.itemRef;b.textContent='查看补充解释和依据';box.append(b);
            }
            """)
        .replace("f.fromRef===active||f.toRef===active);if(!selected.length", "f.fromRef===active||f.toRef===active||f.objectRef===active);if(!selected.length")
        .replace("b.textContent=(item.facet||item.kind)+' · '+item.disposition;", "b.textContent=({conditions:'条件',actions:'动作',results:'结果',constraints:'约束',limitations:'边界限制',OBJECT_BOUNDARY:'对象边界'}[item.facet||item.kind]||item.facet||item.kind)+' · '+item.disposition+' · '+(item.originalClaim.text||item.originalClaim.reason||item.originalClaim.meaning||'').slice(0,36);");
  }

  public static ObjectNode reading(ObjectNode catalog) {
    ObjectNode data = OntologyBusinessReadingProjection.project(catalog);
    data.set("reviewedComposition", layer(catalog).deepCopy());
    return data;
  }

  public static String markdown(ObjectNode catalog) {
    StringBuilder out = new StringBuilder(new OntologyCatalogRenderer().markdownBusinessView(catalog));
    out.append("\n## 已核的组成归属\n\n");
    for (var fact : layer(catalog).path("facts")) {
      for (var label : fact.path("presentations")) out.append("- ").append(label.path("text").asText().replace('\n', ' ')).append('\n');
      out.append("  原关联条件仍保留，未自动认定为组成本身的约束。\n");
    }
    return out.toString();
  }

  public static String html(ObjectNode catalog) {
    String html = new OntologyCatalogRenderer().htmlBusinessView(catalog);
    String json = layer(catalog).toString().replace("<", "\\u003c");
    String addon = "<script id=\"reviewed-composition-data\" type=\"application/json\">" + json + "</script>" + SCRIPT;
    int end = html.lastIndexOf("</body>");
    if (end < 0) throw new IllegalArgumentException("COMPOSITION_TEMPLATE_BODY_MISSING");
    return html.substring(0, end) + addon + html.substring(end);
  }

  private static ObjectNode layer(ObjectNode catalog) {
    var value = catalog.path("derivedView").path("reviewedComposition");
    if (!(value instanceof ObjectNode result)
        || !OntologyReviewedComposition.VIEW_VERSION.equals(result.path("schemaVersion").asText()))
      throw new IllegalArgumentException("REVIEWED_COMPOSITION_VIEW_REQUIRED");
    OntologyCatalogPublisher.requireCurrentPublicSafety(result, "/reviewedComposition");
    return result;
  }

  private static final String SCRIPT = """
      <script>
      (()=>{
        const root=document.getElementById('reviewed-composition-data');
        const base=document.getElementById('business-view-data');
        if(!root||!base)return;
        const layer=JSON.parse(root.textContent),data=JSON.parse(base.textContent);
        const names=new Map((data.objects||[]).map(o=>[o.id||o.key,o.name]));
        let active='';
        const paragraph=(box,text)=>{const p=document.createElement('p');p.textContent=text;box.append(p);return p;};
        const objectLink=(box,ref)=>{const b=document.createElement('button');b.type='button';b.dataset.open=ref;b.textContent=names.get(ref)||ref;box.append(b);};
        function append(){
          const holder=document.getElementById('detail');
          if(!holder||!active||holder.querySelector('[data-reviewed-composition]'))return;
          const facts=(layer.facts||[]).filter(f=>f.partRef===active||f.wholeRef===active);
          const pending=(layer.unresolvedSlots||[]).filter(q=>q.members.includes(active));
          if(!facts.length&&!pending.length)return;
          const box=document.createElement('section');box.dataset.reviewedComposition=active;
          const h=document.createElement('h4');h.textContent='组成归属';box.append(h);
          for(const f of facts){
            const p=document.createElement('p');p.dataset.compositionFact=f.slotRef;
            if(f.partRef===active){objectLink(p,f.partRef);p.append(' 属于 ');objectLink(p,f.wholeRef);}
            else{objectLink(p,f.wholeRef);p.append(' 包含 ');objectLink(p,f.partRef);}
            box.append(p);
            for(const explanation of f.explanations||[])paragraph(box,explanation);
            paragraph(box,'原关联条件保留，尚未确认为组成本身的适用约束。');
            const detail=document.createElement('details'),summary=document.createElement('summary');
            summary.textContent='查看范围、原关联条件和出处';detail.append(summary);
            paragraph(detail,'范围：'+f.scopeRef);
            for(const condition of f.sourceConditions||[])paragraph(detail,condition.text||condition.ref);
            const pre=document.createElement('pre');pre.textContent=JSON.stringify({factRef:f.slotRef,sourcePositions:f.sourcePositions},null,2);
            detail.append(pre);box.append(detail);
          }
          for(const q of pending){
            const p=paragraph(box,'尚未认定组成归属；已有普通联系保持。');p.dataset.compositionQuestion=q.slotRef;
            for(const ref of q.members)objectLink(p,ref);
          }
          holder.append(box);
        }
        document.addEventListener('click',event=>{
          const target=event.target.closest('[data-open],[data-type],[data-node-key],[data-relation-key]');
          if(target){active=target.dataset.open||target.dataset.type||target.dataset.nodeKey||'';queueMicrotask(append);}
        },true);
        const detail=document.getElementById('detail');
        if(detail)new MutationObserver(append).observe(detail,{childList:true});
      })();
      </script>
      """;
}
