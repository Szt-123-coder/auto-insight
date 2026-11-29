# 设计文档

## 1. 业务背景

整车厂的区域经理和经销商店总需要经常查看「哪个区域卖得好、哪些车型压库、售后哪些故障多」。传统 BI 报表要先提需求再等开发排期，而售后技师查维修手册也要翻大量文档。本项目用大模型解决两个问题：

1. **数据可视化**：业务人员用自然语言提问，系统自动生成 SQL 和图表（NL2SQL）
2. **智能问答**：售后技师用故障码或故障现象提问，系统检索维修手册后作答并标注出处（RAG）

## 2. 数据库设计

### 2.1 表清单

| 表 | 类型 | 说明 | 数据量（模拟） |
| --- | --- | --- | --- |
| dim_vehicle_model | 维表 | 车型：车系、能源类型、车身类型、指导价 | 8 |
| dim_dealer | 维表 | 经销商：大区、省市、等级 | 21 |
| fact_vehicle_sales | 事实表 | 整车销售订单 | 20,000 |
| fact_inventory_snapshot | 事实表 | 月末库存快照（经销商 × 车型 × 月） | 3,696 |
| fact_service_order | 事实表 | 售后工单（保养、维修、索赔，含故障码） | 10,000 |
| ai_conversation | 应用 | AI 会话 | |
| ai_message | 应用 | AI 消息（含引用来源 JSON） | |
| ai_query_log | 应用 | NL2SQL 审计日志 | |
| kb_document | 应用 | 知识库文档元数据（向量存放在 Redis） | |

业务表采用**星型模型**（维表 + 事实表）。原因是大模型更容易理解「事实表通过 xxx_id 关联维表」这种简单的关系，生成的 SQL 准确率更高。

### 2.2 索引设计与验证

| 索引 | 服务的查询 | 设计理由 |
| --- | --- | --- |
| fact_vehicle_sales.idx_date_dealer(sale_date, dealer_id) | 看板、按时间段统计 | 时间范围是最常见的过滤条件，放在最左边 |
| fact_vehicle_sales.idx_model_date(model_id, sale_date) | 单车型趋势 | 等值列在前、范围列在后，两列都能用上 |
| fact_inventory_snapshot.uk_date_dealer_model | 某月库存 | 既保证业务唯一性，也覆盖按快照日期过滤 |
| ai_conversation.idx_user_deleted_updated(user_id, deleted, updated_at) | 会话列表 | 两个等值条件 + 排序列，ORDER BY 无需 filesort |
| ai_message.idx_conv_id(conversation_id, id) | 拉取历史消息 | 用自增 id 排序，比 created_at 更稳定（同一秒内会有多条消息） |

**用 EXPLAIN 验证（在 MySQL 8.0 上实测）：**

```sql
-- ❌ 对索引列使用函数，索引失效：type=ALL，扫描 20066 行
EXPLAIN SELECT SUM(quantity) FROM fact_vehicle_sales
WHERE DATE_FORMAT(sale_date, '%Y-%m') = '2026-03' AND dealer_id = 3;

-- ✅ 改写为半开区间：type=range，key=idx_date_dealer，扫描 1019 行
EXPLAIN SELECT SUM(quantity) FROM fact_vehicle_sales
WHERE sale_date >= '2026-03-01' AND sale_date < '2026-04-01' AND dealer_id = 3;

-- ✅ 会话列表：type=ref，Backward index scan，没有 filesort
EXPLAIN SELECT id, title FROM ai_conversation
WHERE user_id = 1 AND deleted = 0 ORDER BY updated_at DESC LIMIT 20;
```

**一个值得注意的现象**：查询整年（约占全表 55%）时，即使条件写对了，优化器也会选择全表扫描。原因是二级索引命中后还要逐行**回表**，当命中比例较高时，回表的随机 IO 比顺序全表扫描更慢。这种情况的解决思路是使用覆盖索引，或者使用预聚合表，例如按「日 × 经销商 × 车型」预先汇总的日报表。

### 2.3 其他设计约定

- 金额使用 `DECIMAL`，不用 `DOUBLE`，避免精度丢失
- 会话使用逻辑删除（`deleted`），方便恢复，也方便审计
- 所有时间条件都写成半开区间 `>= start AND < end`，避免 `BETWEEN` 漏掉当天 23:59:59 之后的数据
- 字符集统一使用 utf8mb4。初始化脚本开头加 `SET NAMES utf8mb4`，否则 docker 初始化时 mysql 客户端会按 latin1 读取中文，导致「Data too long」

## 3. NL2SQL：自然语言查数

### 3.1 流程

```
问题 ──► Redis 结果缓存 ──命中──► 返回
          │未命中
          ▼
       限流（10 次/分钟）
          ▼
       SchemaProvider：从 information_schema 读取白名单表的字段和注释（缓存 1 小时）+ 业务口径说明
          ▼
       ChatClient.entity(SqlPlan.class)：结构化输出 {sql, chartType, xField, yFields, title, explanation}
          ▼
       SqlGuard 安全校验与改写
          ▼
       独立 JdbcTemplate 执行（超时 5 秒、最多 500 行）
          ▼
       图表字段兜底校正 ──► 写缓存 ──► 异步写审计日志 ──► 返回
```

### 3.2 提示词设计要点

- **Schema 自动生成**：直接读取表和字段的 COMMENT，新增字段后不需要修改提示词。所以建表时字段注释要写清楚，这同时也是给 AI 看的文档
- **业务口径**：模型不知道「销量」应该用 `SUM(quantity)` 还是 `COUNT(*)`，也不知道「今年」指哪一年，所以要在提示词里明确写出
- **结构化输出**：Spring AI 会根据 `SqlPlan` record 自动生成 JSON Schema 并拼进提示词，再把返回结果反序列化成对象，不需要手写解析
- **中文列别名**：要求模型给每个输出列起中文别名，前端可以直接用作表头和图例

### 3.3 安全（纵深防御）

把 AI 生成的 SQL 当作**不可信输入**来处理：

| 层 | 措施 |
| --- | --- |
| 应用层 SqlGuard | 用 JSqlParser 解析成语法树：只允许单条语句、只允许 SELECT、表名必须在白名单内、禁用 SLEEP / BENCHMARK / LOAD_FILE / INTO OUTFILE / information_schema，并强制加上或收紧 LIMIT |
| 执行层 | 独立的 JdbcTemplate，设置 `queryTimeout = 5s` 和 `maxRows = 500` |
| 数据库层 | 生产环境应为查数功能单独配置**只读账号**，只授予白名单表的 SELECT 权限 |
| 审计 | ai_query_log 记录每次的问题、SQL、耗时以及成功与否，便于回放失败案例、持续优化提示词 |

为什么不用正则判断？正则很难覆盖注释、大小写混写、子查询里访问非白名单表这类情况，解析成语法树之后再判断才可靠。单元测试见 `SqlGuardTest`（18 个用例）。

## 4. RAG：售后知识库问答

### 4.1 入库

```
上传 ──► 落库 kb_document(PROCESSING) ──► 立即返回
                   │ @Async("bizExecutor")
                   ▼
   TextReader / PagePdfDocumentReader 解析
                   ▼
   TokenTextSplitter 切片（500 token/片）
                   ▼
   每片附加元数据 docId、title
                   ▼
   EmbeddingModel 向量化 ──► RedisVectorStore（RediSearch HNSW 索引）
                   ▼
   kb_document → READY / FAILED
```

- 向量化需要调用外部接口，大文档要几十秒，所以采用**异步处理 + 前端轮询状态**
- `@Async` 方法放在独立的 Bean（DocumentIngestService）里。如果在同一个类内部调用，不会经过 Spring 代理，异步就会失效
- 进入异步线程前，先读取 `MultipartFile.getBytes()`，因为请求结束后临时文件会被清理
- 删除文档时，**先删向量再删元数据**（按 `docId == 'x'` 过滤删除），避免出现「列表里已经没有，检索却还能命中」的脏数据

### 4.2 问答

1. 用问题做相似度检索，取 topK = 4，相似度阈值为 0.45，低于阈值视为无关
2. 把检索到的片段编号后拼进 system prompt，要求模型「只依据资料作答，资料中没有就明确说没有」，并用 [1]、[2] 标注引用
3. 在 SSE 的首个 meta 事件里把 `sources` 推送给前端，同时存入 ai_message.sources，查看历史记录时也能看到出处

### 4.3 为什么用 Redis Stack 做向量库

项目本来就依赖 Redis，用 Redis Stack 可以让**一个组件同时承担缓存、限流和向量检索**，部署更简单。数据量到百万级以上时，可以换成 Milvus 或 PGVector，业务代码只依赖 Spring AI 的 `VectorStore` 接口，不需要修改。

### 4.4 启动期不依赖外部 API

使用 OpenAI 协议的 EmbeddingModel 时，如果模型不是 OpenAI 官方的，启动时会真实调用一次接口来探测向量维度。一旦 Key 没配好或者网络不通，应用就起不来。为此项目用 `FixedDimensionEmbeddingModel` 包装了一层，直接返回配置里的维度。

## 5. 流式问答（SSE）

- 后端：Spring MVC 直接返回 `Flux<ServerSentEvent<StreamEvent>>`。事件依次为 meta（会话 id 和引用来源）、多个 delta 和 done
- 用 JSON 包装每个分片，而不是直接推送纯文本，因为模型输出里的换行符会破坏 SSE 的 `data:` 行格式
- 前端没有使用 `EventSource`，因为它只支持 GET，也不能加请求头。项目改用 `fetch + ReadableStream` 手动解析，并处理网络分包导致的半个事件
- **停止生成**：前端调用 `AbortController.abort()`，后端感知到连接断开后会触发 `doOnCancel`，保存已生成的部分并标记为「回答已中断」
- 回答完成后**异步落库**：回调运行在 Reactor 线程上，不应在那里做阻塞的 JDBC 操作
- `UserContext` 基于 ThreadLocal，必须在切换到 Reactor 线程之前取出

## 6. 缓存与限流

| 场景 | Key | 策略 |
| --- | --- | --- |
| 会话列表第一页 | conv:list:{userId} | Cache-Aside：读时未命中就回填，写时先改库再删缓存。TTL 30 分钟加随机 0~5 分钟，**防止雪崩** |
| 查数结果 | insight:result:{md5(问题)} | TTL 10 分钟。**空结果也缓存 1 分钟，防止穿透** |
| 表结构描述 | insight:schema | TTL 1 小时 |
| 看板 | dashboard:overview:{year} | TTL 10 分钟。重建时加锁并做双重检查，**防止击穿**（单机用 ReentrantLock，集群应改用 Redis 分布式锁） |
| 限流 | rate:chat:{userId} | Lua 脚本执行 INCR + EXPIRE，固定窗口，保证原子性 |

**为什么是「先更新数据库，再删除缓存」**：如果先删缓存再更新数据库，在两步之间有读请求进来，就会把旧值重新写回缓存。先更新数据库再删除缓存，出现不一致的时间窗口要小得多。对一致性要求更高的场景，可以再加延迟双删，或者订阅 binlog 来删除缓存。

## 7. 并发与线程池

- 自定义线程池 `bizExecutor`：核心线程数等于 CPU 核数，最大线程数为 2 倍核数，队列长度 500，拒绝策略为 `CallerRunsPolicy`（队列满时由调用线程执行，既不丢任务也能形成背压）。没有使用默认的 `SimpleAsyncTaskExecutor`，因为它每次都新建线程，且没有上限
- 看板的 8 组聚合查询互不依赖，用 `CompletableFuture.supplyAsync(..., bizExecutor)` 并行执行，再用 `allOf().join()` 汇总，总耗时约等于最慢的那一条查询
- ThreadLocal（UserContext）在拦截器的 `afterCompletion` 中 `remove()`，防止线程池复用线程时出现用户串号和内存泄漏

## 8. 前端工程化与性能

- **路由懒加载**：每个页面单独打包
- **手动分包**：echarts、vue 全家桶、markdown 各自独立成 chunk，业务代码改动不会让这些大依赖的缓存失效
- **ECharts 按需引入**：只注册折线、柱状、饼图和必要组件
- **ECharts 实例用 shallowRef**：避免 Vue 深度代理图表实例；组件卸载时 dispose，用 ResizeObserver 自适应容器
- **请求竞态**：`useRequest` 用序号丢弃过期请求的结果
- **XSS**：模型输出经 markdown-it 渲染后，再用 DOMPurify 过滤，才交给 v-html
- **响应式**：768px 以下侧栏变为底部 Tab 栏，会话列表变为抽屉，图表和卡片改为单列

## 9. 可扩展方向

- 登录鉴权：JWT + Spring Security，并把 X-User-Id 换成 token 解析
- NL2SQL 多轮追问，例如「那华南呢？」，需要把上一轮的 SQL 作为上下文
- 图表结果「一句话总结」：把查询结果再交给模型，生成业务洞察
- 微信小程序端：复用 `api/` 和 `composables/`，界面改用 uni-app
- 预聚合日报表 + 定时任务，支撑更大的数据量
