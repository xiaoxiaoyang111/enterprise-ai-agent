# 企业知识库问答 Agent

Java 17、Spring Boot 3、Spring AI 和 Redis Stack 的本地练习项目。PDFBox 提取与切分制度文档，Redis Stack 检索向量片段，ChatClient 通过 SSE 返回文本流。业务工具提供报销、API 配额和设备配置的模拟结果。

## 两个问答入口

| POST 接口 | 表单参数 | 行为 |
| --- | --- | --- |
| /api/chat/ask-knowledge | question、sessionId（可选） | 检索最多三个片段并提供来源。检索为空时直接提示。 |
| /api/chat/ask-tools | question、sessionId | 跳过向量检索，开放三个模拟工具。 |

制度问答与模拟业务查询使用各自的内存会话前缀，每个会话向模型提供最近十条历史消息。演示时给每个会话传不同的 sessionId。内存随进程重启清空，项目未实现基于账号的会话授权。

知识库相似度下限由 agent.rag.similarity-threshold 配置，有效范围 0 到 1，默认 0。选择阈值需要用自己标注的问题校准。记忆按消息条数读取。

## 验证与运行

在 agent 目录运行 Maven Wrapper 的定向测试，无需 Redis、MySQL 或模型密钥。

    .\mvnw.cmd -Dtest=RagServiceTest test

覆盖空库兜底、命中后携带来源、业务工具入口绕过检索和拒绝无效阈值。测试替换向量库和模型客户端，验证应用层行为。

本地端到端启动需 JDK 17、MySQL 8 和启用了向量搜索的 Redis Stack。先创建 agent_db，按 application.yml 配置端口，并通过环境变量设置 DB_PASSWORD、DEEPSEEK_KEY 与 ZHIPU_KEY。运行 .\mvnw.cmd spring-boot:run，默认监听 8080。知识文档经 /api/document/upload 上传，再经 /api/document/import 入库。业务查询入口使用模拟数据，不依赖文档入库。
