# 接口文档

- 基础路径：`/api`
- 身份：请求头 `X-User-Id`（练手项目的简化做法，缺省为 1；接入登录后替换为 JWT）
- 统一响应：

```json
{ "code": 0, "message": "success", "data": { } }
```

| code | 含义 |
| --- | --- |
| 0 | 成功 |
| 40000 | 参数错误（Bean Validation 校验失败） |
| 40400 | 资源不存在（包括访问他人的会话，不暴露资源是否存在） |
| 42900 | 请求过于频繁（Redis 限流） |
| 42200 | AI 生成的 SQL 未通过安全校验 |
| 42201 | SQL 执行失败 |
| 50200 | AI 服务调用失败 |
| 50000 | 系统异常 |

---

## 1. 经营看板

### GET /dashboard/overview

| 参数 | 类型 | 说明 |
| --- | --- | --- |
| year | int | 年份，默认 2026 |

返回 `kpi`（年度销量、销售额（万元）、新能源渗透率、最新库存、维修工单数）以及 `monthlyTrend`、`regionShare`、`energyMix`、`inventoryByRegion`、`topFaultCodes` 五组图表数据。结果缓存 10 分钟。

---

## 2. 智能查数

### POST /insight/query

```json
{ "question": "今年各大区销量占比" }
```

响应：

```json
{
  "question": "今年各大区销量占比",
  "sql": "SELECT d.region AS 大区, SUM(s.quantity) AS 销量 FROM ... LIMIT 500",
  "explanation": "统计 2026 年各大区的销量",
  "columns": ["大区", "销量"],
  "rows": [{ "大区": "华东", "销量": 3415 }],
  "chart": { "type": "pie", "xField": "大区", "yFields": ["销量"], "title": "2026 年各大区销量占比" },
  "fromCache": false,
  "costMs": 2310
}
```

`chart.type` 的取值为 `line`、`bar`、`pie` 或 `table`。相同问题 10 分钟内命中缓存，每个用户每分钟最多 10 次。

### GET /insight/history

返回当前用户最近 20 条查询记录，包括生成的 SQL、是否成功、耗时以及是否命中缓存。

### GET /insight/suggestions

返回推荐问题列表。

---

## 3. 智能问答

### POST /chat/stream（SSE）

请求头：`Content-Type: application/json`，`Accept: text/event-stream`

```json
{ "conversationId": null, "content": "P0A80 故障码怎么排查？", "mode": "kb" }
```

- `conversationId` 为空时新建会话
- `mode` 的取值为 `general`（通用）或 `kb`（售后知识库 RAG），只在新建会话时生效

事件流：

```
event:meta
data:{"type":"meta","conversationId":12,"sources":[{"docId":2,"title":"极光E5-高压电池故障排查手册","snippet":"...","score":0.81}]}

event:delta
data:{"type":"delta","content":"根据资料 [1]，"}

event:done
data:{"type":"done"}
```

出错时会推送 `event:error`。参数校验失败或被限流时不会建立事件流，而是直接返回普通 JSON 错误。

### GET /conversations?page=1&size=20

分页查询会话列表，按最近活跃时间倒序。第一页有缓存。

### GET /conversations/{id}/messages

查询会话的全部消息，包括 assistant 消息的引用来源 `sources`。

### PATCH /conversations/{id}

```json
{ "title": "新的标题" }
```

### DELETE /conversations/{id}

逻辑删除。

---

## 4. 售后知识库

### POST /knowledge/documents（multipart/form-data）

| 字段 | 说明 |
| --- | --- |
| file | txt / md / pdf，最大 20MB |
| title | 可选，默认使用文件名 |

立即返回 `status = PROCESSING`。后台异步完成切片和向量化后，状态变为 `READY`（失败时为 `FAILED`，并附带 `errorMsg`）。

### GET /knowledge/documents

文档列表。

### DELETE /knowledge/documents/{id}

同时删除 Redis 中该文档的全部向量切片。

### GET /knowledge/search?q=xxx

只做向量召回、不调用大模型，用于调试召回效果。
