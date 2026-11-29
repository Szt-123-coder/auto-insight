# AutoInsight 汽车经销商智能分析平台

面向汽车经销商网络的 **AI 智能问答 + AI 数据可视化** 全栈项目：

- **经营看板**：销量、销售额、新能源渗透率、库存和售后工单的多维度图表
- **智能查数（NL2SQL）**：用自然语言提问，由大模型生成 SQL，经安全校验后执行，再自动推荐图表
- **智能问答**：通用问答，以及基于维修手册的 **售后知识库问答（RAG）**，答案会标注引用来源
- **售后知识库**：上传 txt / md / pdf 文档，系统异步切片、向量化后写入 Redis 向量库

> 项目中的车型、经销商、订单、工单和维修手册全部为**虚构的模拟数据**，仅用于学习。

| 经营看板 | 智能查数 |
| --- | --- |
| ![](docs/images/dashboard.png) | ![](docs/images/insight.png) |
| **售后知识库问答（带引用来源）** | **H5 移动端** |
| ![](docs/images/chat-kb.png) | <img src="docs/images/mobile.png" width="260"/> |

## 技术栈

| 层 | 技术 |
| --- | --- |
| 后端 | Java 17、Spring Boot 3.4、**Spring AI 1.0**（ChatClient、结构化输出、VectorStore）、MyBatis、JSqlParser |
| 数据 | MySQL 8（业务表和应用表）、**Redis Stack**（缓存、Lua 限流、RediSearch 向量检索） |
| 大模型 | DeepSeek（对话，OpenAI 协议兼容）、通义千问 text-embedding-v3（向量）。改配置即可切换到其他模型 |
| 前端 | Vue 3.5 + TypeScript + Vite 6、Pinia、Vue Router、ECharts 5（按需引入）、自研 UI 组件库 |
| 工程化 | Maven、ESLint + Prettier、vue-tsc 类型检查、Vite 分包、Docker Compose |

## 架构

```
┌───────────────── Vue3 + TS（PC Web / 响应式 H5）─────────────────┐
│  经营看板     智能查数      智能问答(SSE流式)      售后知识库          │
│     │           │              │                    │             │
│  UI 组件库：UiButton / UiCard / ChartView / DataTable / MarkdownView │
└─────┼───────────┼──────────────┼────────────────────┼─────────────┘
      │ REST      │ REST         │ POST + SSE         │ multipart
┌─────▼───────────▼──────────────▼────────────────────▼─────────────┐
│ Spring Boot  拦截器(用户) → Controller → Service → MyBatis Mapper    │
│  Dashboard   Insight           Chat                 Knowledge      │
│  并行聚合     NL→SQL→校验→执行   多轮上下文/RAG检索     解析→切片→向量化 │
│  缓存+防击穿  结果缓存+审计日志   SSE 流式+异步落库      @Async 线程池   │
│                      │ Spring AI ChatClient / EmbeddingModel        │
└──────┬───────────────┼───────────────────────────┬────────────────┘
       │               │                           │
   ┌───▼───┐     ┌─────▼──────┐              ┌─────▼────────────────┐
   │MySQL 8│     │ DeepSeek / │              │ Redis Stack          │
   │业务+应用│     │ 通义千问     │              │ 缓存 / 限流 / 向量索引  │
   └───────┘     └────────────┘              └──────────────────────┘
```

## 快速开始

### 1. 启动 MySQL 和 Redis

```bash
docker compose up -d
```

首次启动时会自动执行 `sql/01_schema.sql`（建表）和 `sql/02_mock_data.sql`（生成约 2 万条销售订单、3696 条库存快照和 1 万条售后工单），大约需要 30 秒。

> 没有 Docker 的话，可以本地安装 MySQL 8 并手动执行这两个脚本。Redis 必须是 **Redis Stack**，普通 Redis 没有向量检索模块。

### 2. 配置大模型 Key

- 对话：在 [DeepSeek 开放平台](https://platform.deepseek.com) 申请 Key
- 向量：在阿里云百炼（DashScope）申请 Key

参考 `.env.example`，把环境变量配置到 IDEA 的 Run Configuration 中，或者在启动命令前 export。

### 3. 启动后端

```bash
cd backend
mvn spring-boot:run
# 访问 http://localhost:8080/api/dashboard/overview 验证
```

### 4. 启动前端

```bash
cd frontend
npm install
npm run dev
# 打开 http://localhost:5173
```

### 5. 导入示例知识库

在「售后知识库」页面上传 `docs/sample-kb/` 下的两份示例维修手册，然后到「智能问答」切换为「售后知识库」模式，提问「P0A80 故障码怎么排查？」。

## 目录结构

```
auto-insight
├── backend/                         Spring Boot 后端
│   └── src/main/java/com/autoinsight
│       ├── common/                  统一返回体 Result、错误码、全局异常、UserContext
│       ├── config/                  AI / Redis / 线程池 / 向量库 / Web 配置
│       ├── infra/                   Redis Lua 限流、缓存 Key 管理
│       ├── chat/                    会话与流式问答（含 RAG 模式）
│       ├── insight/                 自然语言查数：SchemaProvider、SqlGuard、InsightService
│       ├── knowledge/               知识库文档入库与检索
│       └── dashboard/               经营看板聚合查询
├── frontend/                        Vue3 + TS 前端
│   └── src
│       ├── api/                     axios 封装 + 接口定义 + 类型
│       ├── components/ui/           通用组件库（与业务无关）
│       ├── components/biz/          业务组件：ChartView、DataTable、ChatBubble…
│       ├── composables/             useChatStream、useRequest
│       ├── stores/                  Pinia
│       ├── utils/                   SSE 解析、Markdown 安全渲染
│       └── views/                   四个页面
├── sql/                             建表 + 模拟数据
├── docs/                            接口文档、设计文档、组件文档、示例知识库
└── docker-compose.yml
```

## 文档

- [接口文档](docs/api.md)
- [设计文档](docs/design.md)：表设计与索引、缓存策略、NL2SQL 安全、RAG 流程、性能优化
- [组件库文档](docs/components.md)
- [JD 能力对照表](docs/jd-mapping.md)

## 测试

```bash
cd backend && mvn test           # SqlGuard 单元测试（18 个用例：注入、越权表、危险函数、LIMIT 改写）
cd frontend && npm run type-check && npm run lint && npm run build
```
