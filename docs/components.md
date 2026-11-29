# 组件库文档

组件分为两层：

- `components/ui/`：**通用组件**，与业务无关，只依赖 CSS 变量（`styles/variables.css`），可以直接复用到其他项目
- `components/biz/`：**业务组件**，组合通用组件来实现图表、表格和聊天气泡

使用方式：

```ts
// 按需导入（推荐，类型提示完整）
import { UiButton, UiCard, toast } from '@/components/ui'

// 或者全局注册（main.ts 中已执行 app.use(UiPlugin)）
```

设计约定：

- 所有颜色、圆角、间距都引用 CSS 变量，**自动支持暗色模式**
- 双向绑定统一使用 `defineModel`（Vue 3.4+）
- props 和 emits 使用 TS 类型声明，不使用运行时声明
- 带交互的组件提供键盘可达性（tabindex、Enter 触发）

---

## 通用组件

### UiButton 按钮

| Prop | 类型 | 默认值 | 说明 |
| --- | --- | --- | --- |
| type | `'primary' \| 'default' \| 'text' \| 'danger'` | `'default'` | 样式 |
| size | `'sm' \| 'md'` | `'md'` | 尺寸 |
| loading | boolean | false | 显示加载动画并**禁用按钮，防止重复提交** |
| disabled | boolean | false | |
| block | boolean | false | 宽度 100% |
| nativeType | `'button' \| 'submit'` | `'button'` | 原生 type |

```vue
<UiButton type="primary" :loading="saving" @click="save">保存</UiButton>
```

### UiTextarea 自适应输入框

`v-model` 双向绑定，高度随内容增长，最多 `maxRows` 行。**Enter 触发 `submit`，Shift+Enter 换行**；中文输入法组字时按 Enter 不会误提交（通过 compositionstart/end 判断）。

| Prop | 类型 | 默认值 |
| --- | --- | --- |
| placeholder | string | |
| maxRows | number | 6 |
| maxlength | number | |
| disabled | boolean | |

| Event | 说明 |
| --- | --- |
| submit | 按下 Enter |

暴露方法：`focus()`

### UiCard 卡片

| Prop | 类型 | 默认值 | 说明 |
| --- | --- | --- | --- |
| title | string | | 标题 |
| subtitle | string | | 副标题 |
| padding | boolean | true | 设为 false 时内容区不留内边距 |

| Slot | 说明 |
| --- | --- |
| default | 内容 |
| extra | 标题栏右侧操作区 |

### UiTag 标签

| Prop | 类型 | 默认值 |
| --- | --- | --- |
| type | `'default' \| 'primary' \| 'success' \| 'warning' \| 'danger'` | `'default'` |
| clickable | boolean | false |

### UiSegmented 分段选择器（泛型组件）

```vue
<UiSegmented v-model="year" :options="[{ label: '2025 年', value: 2025 }, { label: '2026 年', value: 2026 }]" />
```

使用 `<script setup generic="T">`，`v-model` 的类型会根据 options 的 value 自动推断。

### UiStatCard 指标卡

| Prop | 类型 | 说明 |
| --- | --- | --- |
| label | string | 指标名 |
| value | string \| number | 数值 |
| unit | string | 单位 |
| hint | string | 补充说明 |

### UiSkeleton 骨架屏

| Prop | 类型 | 默认值 | 说明 |
| --- | --- | --- | --- |
| rows | number | 3 | 文本行数 |
| height | string | | 传入后渲染为整块占位，适合图表区域 |

### UiEmpty 空状态

| Prop | 默认值 |
| --- | --- |
| text | 暂无数据 |

### toast 全局轻提示

```ts
import { toast } from '@/components/ui'
toast.success('保存成功')
toast.error('网络异常')
```

可以在任何地方调用，包括 axios 拦截器这类非组件代码。状态存放在模块级的 `reactive` 中，由根组件中的 `<UiToastHost />` 负责渲染。相同内容会自动去重，避免并发请求同时失败时刷屏。

---

## 业务组件

### ChartView 通用图表

传入「表格数据 + 字段映射」即可，**调用方不需要写 ECharts option**。AI 查数和经营看板共用这一个组件。

| Prop | 类型 | 默认值 | 说明 |
| --- | --- | --- | --- |
| type | `'line' \| 'bar' \| 'pie'` | | 图表类型，切换时整体重绘 |
| rows | `Row[]` | | 数据行 |
| xField | string | | x 轴或分类字段 |
| yFields | string[] | | 数值字段，可以有多个 |
| labels | Record<string, string> | | 字段的显示名 |
| height | string | `'320px'` | |
| stack | boolean | | 堆叠 |
| dualAxis | boolean | | 第二个及之后的字段使用右侧 y 轴（适合量级差异大的数据） |

```vue
<ChartView type="line" :rows="trend" x-field="month" :y-fields="['salesQty', 'salesAmount']"
           :labels="{ salesQty: '销量', salesAmount: '销售额' }" dual-axis />
```

实现要点：ECharts 按需引入；实例用 `shallowRef` 保存；用 ResizeObserver 自适应容器；卸载时 dispose；暗色模式下自动切换文字颜色。

### DataTable 数据表格

| Prop | 类型 | 默认值 |
| --- | --- | --- |
| columns | string[] | |
| rows | Row[] | |
| maxHeight | string | `'420px'` |

自动识别数值列（右对齐、千分位格式化），点击表头排序，表头吸顶。

### MarkdownView

| Prop | 说明 |
| --- | --- |
| source | Markdown 文本 |

经 markdown-it 渲染后，再用 **DOMPurify 过滤**。模型输出属于不可信内容，必须先消毒才能交给 v-html。

### ChatBubble / SourceList

聊天气泡和引用来源列表。`message.streaming` 为 true 时显示闪烁光标；`message.sources` 不为空时，在气泡底部显示可展开的引用片段。

---

## Composables

### useChatStream(onConversationCreated?)

返回 `{ messages, conversationId, sending, send(content, mode), stop(), reset(id?, history?) }`，封装了 SSE 流式对话的完整状态，与界面解耦。

### useRequest(fn)

返回 `{ data, loading, error, run }`。内置竞态保护：连续调用时，只采用最后一次请求的结果。
