# 源码快照交接

本次按用户指令交接`ontology-from-source`当前工作树，范围包括既有Java源码和测试、正式资源/提示词、构建文件、工具源码、CLI/Skill、设计与当前交接记录。保留现有`codex/source-analysis-import`分支，不合并主分支、不强推、不改写历史。

阿里云目标沿用已配置的[ontology-builder/ontology-from-source](https://codeup.aliyun.com/634e0c6267fa83af64bd0235/ontology-builder/ontology-from-source)，模块根直接保存源码，分支为`codex/source-analysis-import`。用户随后明确GitHub目标为[Smart-Semantics-MVP](https://github.com/xiaoguang/Smart-Semantics-MVP)，在其原目录`backend-agents/sources/source-code/`同步同一源码快照，使用独立`codex/ontology-framework-sync-20261107`分支，不修改main或其他目录。因仓库根和历史不同，以模块子树哈希相等核内容，不要求提交号相同。使用现有SSH/gh登录认证，不复制、输出或提交SSH私钥。

用户明确目标之前，曾建立[私有ontology-from-source快照](https://github.com/xiaoguang/ontology-from-source)。该仓库保留，不冒充用户最终指定目标，也不自动删除。

`.workspace`、业务原答、冻结源码运行档案、target、node_modules及本机toolchain保持本地。先前导入的正式源码、小型回归fixture和实验设计按既有版本保留，不因为源码交接扩大或删除业务数据范围。

本次检查包括工作树差异格式、待交接文件的凭据标记、超大文件及二进制检查、忽略项和远端分支头。源码快照扫描未发现凭据标记、超过5MB的单文件或二进制。完整暂存差异另报5处Markdown双空格换行和1处文档末尾空行，保留原格式，没有为上传重写既有文档。没有重新执行全部测试、客户构建、JDT或395项识别，也没有新增模型调用。本次上传不构成新的业务正确性或全仓验收声明，既有验证仍按原交付范围解释。

技术可移植性薄整改已经获准，但本次用户优先要求源码上传时尚处于实施开始前的接点阅读，尚未修改对应生产逻辑。后续从[薄整改计划](../plans/technical-analysis-portability-thin-remediation.md)的P0继续，不把该设计误写为已实现。

初始源码快照提交为`8f86c69c0261c459beb9bab200688046f1a2449c`，其后继提交只补交接报告，不修改生产逻辑。本次正式同步不包含后来新增、尚未完成的P1反例测试。最终源码commit、GitHub父仓库commit、模块子树哈希、推送结果和main/其他目录保持检查保存到本地`.workspace/repository-sync-20261107/`，以实际远端核验为准。
