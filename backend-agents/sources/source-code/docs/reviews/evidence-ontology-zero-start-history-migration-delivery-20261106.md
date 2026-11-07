# 已采用依据的零启动迁移：正式验收

按[详细设计](../plans/evidence-ontology-zero-start-history-migration-design-20261106.md)完成指定真实记录的迁移。正式运行 `analysis-run:42c605ae832bdbaf4e7a5c938d0676c0b6657f8724fd89495fd62532ad83db42`，producer-v32、recipe-v7，正式收据 SHA-256 为 `8b5ede3fa39a3116216fa2cefc6440194aea11e2931b3b75c1d0cd053e76bd1d`。原 v31 和旧合同保持。输出为[新 JVM 实际导出的单文件 HTML](../../.workspace/zero-start-evidence-history-20261106/business-ontology-v32-20261106.html)，SHA-256 为 `4d1c8660da219398df5f894b1d7513c1eedb50cfcf85742a777b40e08d0d8f90`。

两代正式 v31 先按原 Reader 重算并验证。两次已采用原答的 `r25.meaning` 前后值逐值接通；两次原提案、独立 CHECK、原答指针及物理源码位置均核实。迁移将旧更新方法 45–54 行移入历史，原新增方法 20–29 行仍为当前，后继更新方法 1–103 行为当前。当前规则内容、条件、全部原答及非目标引文不变。迁移由正式冻结计划指定引文槽，未改写原答，也未新增业务接受决定。

- **业务数据**：完整业务目录逐值相同。付款明细最终欠款回写、调拨明细商品／调出仓／调入仓四条修复保持；三对互补采用和七条组成事实连同 13 条来源条件保持；67 个图保持。
- **来源与额度**：76 个有序正式来源位置、1,692 条成员来源保持。按签署清单重查 3,654 份归档文件及 42 份旧历史，核验 719 个冻结路径与 718 个唯一 blob。发布前后共享账本的文件集合与摘要相同，本次任务列表为空、启动为 0。未重跑 395 项。语义状态沿原件为 `CONTRACT_INVALID`，准入仍为 `WITHHELD`。
- **界面**：Chromium 实际鼠标打开规则、两次采用及各依据分组，核对原提案和 CHECK 定位。旧引用没有混入当前分组，正确兄弟仍可点开。见[浏览器回执](../../.workspace/zero-start-evidence-history-20261106/browser-receipt.json)和[历史依据截图](../../.workspace/zero-start-evidence-history-20261106/v32-historical-evidence-click.png)。
- **查询和测试**：普通与具名计划的 CLI 查询均显示零启动迁移，改动引文槽后的计划被拒绝。72 项定向检查通过。Maven 通用 test 生命周期在既有 JDT 测试编译处受阻，采用 Java 17 定向编译和 Surefire 运行本次相关测试，没有执行全仓测试。

| 正式步骤 | 耗时 | 峰值 RSS（字节） | 实测 |
| --- | ---: | ---: | --- |
| 正式准备 | 476.528 秒 | 2,483,703,808 | [start 回执](../../.workspace/zero-start-evidence-history-20261106/start-receipt.json) |
| 执行并发布 | 373.355 秒 | 2,752,475,136 | [execute 回执](../../.workspace/zero-start-evidence-history-20261106/execute-receipt.json) |
| 独立 JVM 重开、导出 | 357.558 秒 | 2,740,338,688 | [html 回执](../../.workspace/zero-start-evidence-history-20261106/html-receipt.json) |

逐项业务、原答、来源及归档证明见[守恒回执](../../.workspace/zero-start-evidence-history-20261106/conservation-receipt.json)，测试分组见[定向测试回执](../../.workspace/zero-start-evidence-history-20261106/direct-tests-receipt.json)。本交付只覆盖经认证的相邻两代 v31 和一个引文槽；多代迁移、缺独立接受、跨源替代及 v39 作为后继实时阅读前置均未扩展。
