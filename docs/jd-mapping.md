# JD 能力对照表

下表说明项目的每个模块分别体现了岗位 JD 中的哪些要求，方便写简历和准备面试时对照。

| JD 要求 | 项目中的体现 | 代码位置 |
| --- | --- | --- |
| Java 后端业务开发、RESTful API 设计 | 4 个业务模块、统一返回体、错误码、全局异常、参数校验、资源化 URL（GET/POST/PATCH/DELETE） | `common/`、各模块的 `controller/` |
| SpringAI | ChatClient 多轮对话、流式输出、结构化输出 `.entity(SqlPlan.class)`、EmbeddingModel、VectorStore（RAG） | `chat/service/ChatService`、`insight/service/InsightService`、`config/VectorStoreConfig` |
| MyBatis | XML Mapper、动态 SQL（`<set>`/`<if>`）、驼峰映射、主键回填 | `resources/mapper/*.xml` |
| MySQL 表设计、索引、慢查询优化 | 星型模型、联合索引最左前缀、EXPLAIN 对比函数导致的索引失效、回表成本分析 | `sql/01_schema.sql`、`docs/design.md` 第 2 节 |
| 事务 | 删除文档时先删向量再删元数据，保证最终一致；Cache-Aside 中的先写库后删缓存 | `KnowledgeService.delete`、`ChatService` |
| Redis | 缓存（防穿透、防击穿、防雪崩）、Lua 原子限流、RediSearch 向量检索 | `infra/`、`DashboardService`、`InsightService` |
| 多线程 | 自定义线程池及拒绝策略、`@Async`（含自调用失效的坑）、CompletableFuture 并行聚合、ThreadLocal 清理 | `config/AsyncConfig`、`DashboardService`、`UserContext` |
| Vue3 + TS | `<script setup>`、defineModel、泛型组件、Pinia、composables、严格模式的类型定义 | `frontend/src` |
| 封装公共组件库 | 9 个通用组件、4 个业务组件、CSS 变量主题和暗色模式、组件文档 | `components/`、`docs/components.md` |
| H5 | 响应式布局：底部 Tab 栏、抽屉式会话列表、safe-area 适配 | `App.vue`、`ChatView.vue` |
| 前端工程化 | Vite、ESLint + Prettier、vue-tsc、路由懒加载、manualChunks 分包、开发代理 | `vite.config.ts`、`eslint.config.js` |
| 渲染和加载性能优化 | ECharts 按需引入和 shallowRef、骨架屏、请求竞态处理、分包长期缓存 | `ChartView.vue`、`useRequest.ts` |
| 智能问答、AI 数据可视化 | SSE 流式问答、RAG 引用溯源、NL2SQL 自动出图 | 智能问答、智能查数两个页面 |
| 安全意识 | AI 生成 SQL 的语法树校验、表白名单、只读执行；Markdown 防 XSS；会话越权校验 | `SqlGuard`、`MarkdownView`、`ChatService.getOwnedConversation` |
| 技术文档 | README、接口文档、设计文档、组件文档 | `docs/` |
| Git、Maven、Linux | Maven 构建、Docker Compose 部署依赖、Git 版本管理 | `pom.xml`、`docker-compose.yml` |
| 单元测试 | SqlGuard 参数化测试，共 18 个用例 | `backend/src/test` |
