# 独立Codeup源码交接

本次按用户指令将当前`source-code`模块作为独立源码仓库提交到`ontology-builder/ontology-from-source`。使用已有SSH认证，不拷贝、不输出或提交私钥。原Smart-Semantics父仓库的Git索引、分支、远端和未提交内容保持。

提交范围包括Java源码与测试、正式资源/提示词、前端语法与JDT工具源码、Maven/Node构建文件、CLI/Skill、设计/实验结论和当前工作交接。独立仓库根目录就是原模块根目录，不嵌套整个ErpMock或前端项目。

以下仅留在本地：运行`.workspace`、`target`、`node_modules`、本机toolchain、临时编译产物/日志、自动化工具运行目录，以及文档实验归档中的完整请求、原答、对象blob、运行事件和实发源码快照。实验设计与薄适配源码仍保留。现有源码内的小型回归fixture随测试保留。排除不表示删除原件，也不把缺本地业务数据的独立克隆声称能重现全部历史大数据验收。

源码快照与原文件逐项比SHA；发布前检查凭据标记与二进制/运行目录、正式Java17构建和直接相关测试。只运行直接检查，不调用模型或395阅读。私有SSH/凭据管理器和本机JDK/Maven缓存属于环境配置，不随源码发布。

构建及运行说明沿用`tools/repository-run/README.md`。克隆后需按`.mvn/toolchains.example.xml`配置本机Java17；JDT、Node依赖及业务冻结数据按现有设计准备，不提交机器相关路径或密钥。

本轮只交接现有源码，不额外修改本体识别逻辑、补业务答案或关闭父计划。具体文件清单、编译和远端提交核验保存于本次独立checkin回执目录。
