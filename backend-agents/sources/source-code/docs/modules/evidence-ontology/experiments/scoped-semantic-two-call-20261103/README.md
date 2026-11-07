# 定向纠正与独立核对：两次真实Luna薄实验

状态：真实纠正和独立核对均已完成，2/2新启动用尽；实验采用、重读及HTML已验证，剩余7个问题位置如实保留。生产代码及正式publication未修改。

## 解决的问题

验证新业务结论能否从实际Luna原答和独立核对生成受保护采用结果，而不是开发者补答案或只保留候选。输入来自已有v28、一次旧补读及相同冻结源码；不重跑395项，不预设库存归商品或仓库。

## 实际流程与代码

- `prepare.mjs`：冻结13个问题位置、4个既有对象、25个完整原源码单元、紧凑共享Schema及保护清单；不预填改后业务答案。
- `run-stage.mjs` / `TwoCallBudget.java`：同登录Provider、Luna/low/fast，依次纠正和核对；使用既有共享495预算，原3+1只读，新追加上限2，CREATE_NEW防重复。
- `helpers/ThinModelCall.java`、`helpers/BudgetBridge.java`：与已用历史实验同字节的真实Provider与预算薄Adapter，未改生产Provider或预算存储。
- `review.mjs`：程序逐叶核连续原文与准确typed引用；第二次核对同时看原源码和实际第一答。添加逐target核对是为了保住正确兄弟，没有额外模型调用。
- `adopt.mjs`：认证两次真实request/raw/response/terminal及授权；分项采用、准确旧新映射、前像与保护，原错误保留历史。孤立新分项不能因看起来正确就越过固定问题范围。
- `CheckExistingAdoption.java`：程序从真实核对生成精确接受包装，10个实际新分项通过现有Java叶采用函数。真实模型审阅来源认证仍在实验Adapter，不冒称正式Reader已支持。
- `ExportRepairHtml.java` / `detail-adapter.html`：沿生产v6模板导出，补实际采用内容的字段展示；不创新布局、不改原图几何、不写业务文字。
- `verify.mjs`：新进程重新认证并重算采用，核源码、历史、预算、保护值、HTML及点击回执，不启动模型。

## 安全复验

在仓库根目录执行：

```bash
node docs/modules/evidence-ontology/experiments/scoped-semantic-two-call-20261103/verify.mjs
```

**不要重启run-stage来获得新阅读。** 两次额度已用完；所有request/raw/response和预占/终态位于`.workspace/scoped-semantic-two-call-20261103/`，不得改写、删掉或换目录重发。

## 实际结论

新增采用3条普通关联、10条条件/动作/限制及1条旧关联补充解释；6/13问题完整闭合，7项仍有引用缺口、错引或审阅矛盾。原四修复、三采用、七组成事实及13原条件保持。当前库存有经核对的独立状态及关联结论；序列号普通关联和分操作陈述有正确新增，但整体边界尚未完整通过。

实验数据与正式数据明确分开：新保存结果使用独立experiment合同，没有写回旧v28。当前scope实际生产迁入仍待实施；不能把这份HTML称新生产发布。
