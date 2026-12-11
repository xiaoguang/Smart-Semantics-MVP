# 正式构建与Skill整轮启动执行清单

用户已批准实施；依据[详细设计](../modules/source-analysis-runtime-selection.md)，继续归属[源码端到端父计划](source-to-final-real-e2e-implementation.md)及[固定模板计划](approved-template-and-cli-cleanup.md)，不覆盖原状态。

- [x] R0：核实际启动器/Skill/模板分派，冻结JAR/资源与原保护清单。确定不修改页面或阅读合同。
- [x] R1-RED：新增启动器及构建声明直接反例，旧启动器/缺失producer时失败已观察。
- [x] R1：Maven正式构建产出声明、runtime依赖及内容寻址JAR；失败保持旧声明；新旧资源身份保持。
- [x] R2：启动器核声明和JAR/依赖，拒旧classpath/漂移/pin变化；原白名单保持。
- [x] R3：Skill从capabilities到最终四项artifact固定同一构建和动态返回的run；无需额外页面生成脚本。
- [x] R4：隔离模拟Provider经真实启动器执行普通两层、正式保存、独立重开和指定模板HTML；保原答/来源，实际请求不是回填。
- [x] R5：定向测试、历史读取及原件/预算/模板守恒，交付实际模拟CLI文件及准确边界，更新原plan。

边界：无真实模型调用、不重跑395/407或已完成新识别，不操作浏览器。正式构建和小型模拟验证串行；不自动启动真实数据大Java读取，不加堆，不建立新执行/预算/发布框架。只改本设计列明接点；确定性薄接线同步设计后继续。

## 完成回执

[正式交付](../reviews/source-analysis-runtime-selection-delivery-20261117.md)：30项直接检查通过；正式构建、已安装入口检查及十条模拟CLI命令均通过；6391旧原件、785本次Store文件、530预算JSON及模板保持。无真实模型调用或识别重跑。未改页面，未关闭原业务父计划。

当前本机默认声明已切换到验收过的 Java 17 精读构建。历史读兼容、旧声明回退和真实 U110 聚焦请求的零派发重建见[默认构建验收](java17-default-and-full-e2e.md#默认构建验收)。本次全链改造按同一计划另行记录。
