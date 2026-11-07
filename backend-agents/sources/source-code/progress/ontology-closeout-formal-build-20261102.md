# 本体收尾：正式构建工作单

父计划：[evidence-ontology-current-thin-production-implementation](../docs/plans/evidence-ontology-current-thin-production-implementation.md)；本工作单仅覆盖其已批准五步中的正式构建、资源与 launcher。设计依据：[production-closeout-design 第三节](../docs/modules/evidence-ontology/production-closeout-design.md#三先建立正式可复现运行产物)。

主代理已记录 G0 三份正式源码受限编译的 outer class 摘要匹配、主源码编译通过及资源与 launcher 反例 RED。保留历史源码、配置、SHA 和已有工作区；本工作单不运行模型、395、客户源码分析或重型构建。构建与相关验证由主代理串行执行。

## 实施与待验证

- 四份备份字节已进入 `src/main/resources/org/sourceanalysis/app/artifact/policies/`；源资源 SHA 与设计表四项一致。Maven Resources 3.4.0 的 `default-resources` 和兼容目录复制均启用覆盖，后三份复制来源明确禁止过滤，v25 不复制回 workspace。
- Ruling：Maven Compiler 3.15.0 的两种增量模式都可能跳过；采用已缓存的 Exec Maven Plugin 3.6.3 在 `compile` 阶段调用 toolchain 选定的 `javac`，总是仅显式编译三份受摘要绑定源码到正式 classes，不复制旧 class。工具元数据确认 `executable` 支持 toolchain 查找、默认 toolchain 为 `jdk`、`classpathScope` 可选。第二次执行名为 `compile-historical-ontology-identities`，并非新增 Compiler execution。`-sourcepath` 使用正式输出目录，避免 Maven 空参数歧义；其产生相同 SHA 必须实测。全局普通主编译的 `parameters=true` 未变。
- launcher 校验真实路径，仅接受正式应用 classes 或 target 直接下的应用 jar，以及默认 Maven 本地仓库/JDK runtime jar；空项和临时、workspace class 覆盖层拒绝。它仍调用同一 main，不构建、不运行客户工具。
- 已完成轻量静态核验：`bash -n bin/source-analysis`、POM XML 解析通过；四份源资源 SHA 匹配。尚未执行完整构建或功能测试；主代理串行验证 G0 三个 outer SHA、重复 `compile`、四份 classpath 资源及三份兼容目录覆盖（包含比源更新的错误文件）、launcher 正反例与 symlink 绕过、正式 code source 和 runtime 依赖范围。无业务模型调用、395 派发或客户源码分析。

## 正式输出目录 Ruling

主代理的 `formal-main-compile-01.log` 在 05:31:36 报告完整主编译成功；05:34:54 共享 `target/classes` 三个摘要绑定类出现非 G0 的 MethodParameters/LocalVariableTable。只读进程检查发现 VS Code Red Hat Java 进程工作目录为本模块，高度符合并发写入线索，但因果未证实。为隔离正式构建，POM 新增唯一 `sourceanalysis.build.directory` 属性，默认仍为模块 `target`；本轮选择 `-Dsourceanalysis.build.directory=target/ontology-runtime`，由同一 Maven 生命周期在该处直接编译，不复制 class。兼容资源仍固定恢复到 `${project.basedir}/target/ontology-codegen`。launcher 明确允许两个正式 classes 目录及两个构建目录直接下的模块 jar，实路径检查不放宽其他位置。不更改 IDE 设置、不终止其他进程、不新增运行框架。独立目录的构建、历史摘要和 launcher 正反例由主代理串行验证。

主代理的隔离目录正式 clean compile 日志已记录 BUILD SUCCESS（35.750s）；`formal-historical-sha-01.json` 中三份 outer class 的实际 SHA 均等于原历史摘要。此结果不等于整个收尾已完成；重复构建、实际 code source 和其他接线验证仍由父计划控制。

主代理以 fake Java 取得双正式classes根两种顺序及同根重复均错误启动的 RED。launcher 现将 classes／应用jar视为应用项并限制恰好一项，重复同一实路径亦拒绝；三个反例及 classes+jar 由主代理复测，单根接口不变。

主代理 compile-04 成功（631 主源码、36.748 秒）。launcher 13 个正反例通过，包括三个双根／重复根 RED→GREEN；旧v25正式产物独立 inspect 为 1.483 秒／约94 MB，v3 摘要与保存状态一致。正式 HTML 独立导出 34.511 秒／775,557,120 字节流读，其 5,551,217 字节 HTML SHA 与原件一致；Provider/Importer 在该二层路径未实例化。6类实际 code source 和最终编译后三类历史摘要仍由主代理复核。
