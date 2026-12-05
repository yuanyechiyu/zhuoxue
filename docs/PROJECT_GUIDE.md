# 琢学 · 智能错题本 — 项目说明文档

> 本文档面向首次接触本项目的新读者，目标是让你在 15 分钟内弄清楚两件事：**项目在做什么**、**是怎么实现的**。
> 所有内容均依据仓库当前代码整理；无法从代码中确认的信息统一标注为 **待补充**，不做推测。
>
> **修订记录**：2026-12-05 —— AI 出题链路改造为 LangGraph 图编排（新增独立复核与纠错循环），同步更新 §2、§4、§5.3、§6、§7、§9、§10.4、§11、§12。

---

## 目录

1. [项目背景与目标](#1-项目背景与目标)
2. [核心功能](#2-核心功能)
3. [适用场景](#3-适用场景)
4. [整体架构与模块职责](#4-整体架构与模块职责)
5. [主要实现流程](#5-主要实现流程)
6. [关键设计思路](#6-关键设计思路)
7. [目录结构说明](#7-目录结构说明)
8. [数据模型](#8-数据模型)
9. [运行与配置要求](#9-运行与配置要求)
10. [基本使用方法](#10-基本使用方法)
11. [常见问题与注意事项](#11-常见问题与注意事项)
12. [待补充事项汇总](#12-待补充事项汇总)

---

## 1. 项目背景与目标

### 1.1 项目定位

**琢学（zhuoxue）· 智能错题本** 是一个面向学生的错题管理与 AI 辅助学习系统。学生把做错的题目录入后，由大模型自动完成"这道题考什么、我为什么错、正确解法是什么"的分析，并据此提供两类练习：针对该错题的**变式题**、围绕某个知识点的**随机出题**，同时用**间隔重复**算法安排复习。

一句话概括：**错题录入 → AI 结构化分析 → 知识点归档 → 变式练习 → 间隔复习** 的闭环。

### 1.2 要解决的问题

| 传统错题本的痛点 | 本项目的应对 |
|---|---|
| 手工抄题、手工归类，维护成本高 | 只需粘贴题面（可选填我的答案），学科/章节/知识点/题型/难度/答案/解析由 AI 补全 |
| 错题只"存"不"练" | 基于错题一键生成变式题，或按知识点随机出题 |
| 不知道什么时候该复习 | 每次复习后按反馈自动计算下次复习时间，首页提示今日待复习数量 |
| 错因分析依赖老师 | AI 结合学生作答给出错因分析与分步解题过程 |

### 1.3 项目目标

- 提供一个**多用户、数据隔离**的错题本 Web 应用，每个用户只能看到和操作自己的数据。
- 把 LLM 能力以**结构化、可校验**的方式接入业务：LLM 输出必须是通过 JSON Schema 式校验的结果，而不是自由文本。
- 建立一套"系统预置 + 用户自建"的三级知识点体系，作为 AI 归类和出题的锚点。

> 立项背景、目标用户调研、版本路线图等更深层信息 **待补充**。

---

## 2. 核心功能

| 模块 | 功能点 | 入口（前端路由 / 后端接口） |
|---|---|---|
| **用户与认证** | 手机号 + 密码注册（需短信验证码）、密码登录、短信验证码登录（未注册手机号自动建号）、JWT 鉴权、个人资料（昵称 / 学段）、头像上传（MinIO）、修改密码（需短信验证码） | `/login` `/register` `/profile`；`/api/auth/**` `/api/user/**` `/api/file/**` |
| **错题管理** | 新增错题（AI 自动补全知识点与解析）、分页多条件筛选、详情、编辑（题面 / 题型 / 我的答案 / 错因）、逻辑删除 | `/wrong-questions`；`/api/wrong-questions/**` |
| **知识点体系** | 固定三级：学科 → 章节 → 知识点；系统预置节点只读，用户可自建/重命名/删除自己的节点；三级级联查询 | `/knowledge`；`/api/knowledgeNode/**` |
| **AI 出题** | ① 从某道错题生成变式题；② 按知识点随机出题（可指定题型、难度）。两者均为**先生成预览、用户确认后再保存**；出题结果会经一次独立的 AI 复核，不通过时自动带原因纠错重出；生成题可列表 / 详情 / 编辑 / 删除 | 弹窗组件；`/generated-questions`；`/api/generate/**` |
| **复习** | 今日待复习列表（按到期时间升序）、逐题提交"记得 / 模糊 / 忘记"反馈，自动更新掌握状态与下次复习时间 | `/review`；`/api/wrong-questions/review/today`、`/api/wrong-questions/{id}/review` |
| **标签** | 用户级标签（名称 + 颜色），与错题多对多绑定 / 解绑 | `/tags`；`/api/tag/**`、`/api/wrong-questions/{id}/tags/**` |

---

## 3. 适用场景

- **个人学习者**：大学生 / 中学生日常整理错题，借助 AI 归类和出变式题。
- **当前内置数据覆盖**：仓库自带的系统知识点种子仅覆盖 **「大学 → Python」** 学科（8 个章节）。其他学段（小学 / 初中 / 高中 / 成人/职业）在代码层面已支持，但需要补充种子数据或由用户自建知识点后才能顺畅使用（见 [§11](#11-常见问题与注意事项)）。
- **技术学习参考**：项目完整示范了 "Spring Boot 业务后端 + Python LLM 服务 + Vue 3 前端" 的三端协作模式，适合作为 LLM 应用工程化的参考实现。

> 不适用 / 未覆盖的场景（如班级协作、教师端、题目图片 OCR 等）：**待补充**（当前代码未实现图片识别，README 中的"拍照"描述未在代码中找到对应实现）。

---

## 4. 整体架构与模块职责

### 4.1 架构总览

```
┌──────────────┐   HTTP (CORS)    ┌──────────────────────┐   HTTP/JSON    ┌──────────────────┐   HTTPS    ┌──────────────┐
│  浏览器        │ ───────────────▶ │  zhuoxue-api (Java)   │ ─────────────▶ │  zhuoxue-ai (Py)  │ ─────────▶ │  DeepSeek    │
│  zhuoxue-web  │ ◀─────────────── │  Spring Boot 3 :8080  │ ◀───────────── │  FastAPI :8000    │ ◀───────── │  Chat API    │
│  Vite :5173   │                  │  鉴权 / 业务 / 持久化   │                │  LLM 编排 / 校验   │            └──────────────┘
└──────────────┘                  └──────┬───────┬───────┘                └──────┬─────────┘
                                         │       │                               │
                                  ┌──────▼──┐ ┌──▼───┐                    ┌──────▼────────┐  ┌──────────────────┐
                                  │  MySQL  │ │Redis │                    │ Chroma 本地向量库│  │ Embedding API    │
                                  │ 业务数据 │ │验证码 │                    │ (按用户分集合)   │  │ (可选, 硅基流动)   │
                                  └─────────┘ └──────┘                    └───────────────┘  └──────────────────┘
                                         │
                                  ┌──────▼──┐
                                  │  MinIO  │  头像对象存储（可选）
                                  └─────────┘
```

调用链：`浏览器 → Spring Boot（鉴权 / 业务 / 持久化）→ FastAPI（LLM 分析与出题）→ DeepSeek API`

### 4.2 三个子工程

| 子工程 | 技术栈 | 端口 | 职责 |
|---|---|---|---|
| `zhuoxue-web` | Vue 3.5 + TypeScript + Vite 8 + Element Plus + Pinia + Vue Router + Axios | 5173（dev） | SPA 前端：页面、路由守卫、接口封装、token 管理 |
| `zhuoxue-api` | Spring Boot 3.3.5 + MyBatis-Plus 3.5.7 + MySQL + Redis + JJWT 0.12 + Spring Security(仅 BCrypt) + MinIO + Knife4j | 8080 | 业务后端：认证鉴权、所有 CRUD、复习算法、调用 AI 服务并落库 |
| `zhuoxue-ai` | FastAPI 0.115 + Pydantic v2 + LangChain 1.x (`init_chat_model` / `init_embeddings`) + LangGraph + Chroma | 8000 | AI 服务：提示词构造、LLM 调用、JSON 解析与校验、出题图编排（复核 / 纠错）、错题向量化与相似检索 |

### 4.3 后端分层（`zhuoxue-api`）

| 包 | 职责 |
|---|---|
| `controller` | REST 接口，参数绑定，统一返回 `R<T>`；不含业务逻辑 |
| `service` / `service.impl` | 业务逻辑；所有按 ID 的操作都校验数据归属当前用户 |
| `mapper` | MyBatis-Plus `BaseMapper`，无手写 SQL |
| `model.entity` / `model.dto` / `model.vo` / `model.ai` | 数据库实体 / 请求参数 / 响应视图 / 与 Python 服务交互的模型 |
| `security` | `JwtUtil`（签发 / 解析）、`JwtAuthInterceptor`（拦截校验）、`UserContext`（ThreadLocal 保存当前用户 ID） |
| `config` | Security、WebMvc（拦截器 + CORS）、MyBatis-Plus 分页、AI RestClient、MinIO、阿里云短信、OpenAPI |
| `common` | `R`、`PageResult`、`UserStages`（学段词表）、各类 `@ConfigurationProperties` |
| `exception` | `BusinessException`（携带业务码）+ `GlobalExceptionHandler`（统一转 `R`） |

### 4.4 AI 服务分层（`zhuoxue-ai`）

| 模块 | 职责 |
|---|---|
| `app/api` | `POST /analyze`、`POST /generate`、`GET /health` 三个路由 |
| `app/services/analyze_service` | 错题分析主流程：加载知识点清单 → 构造消息 → 调 LLM → 解析校验 → 写入向量库 |
| `app/services/generate_service` | 薄封装：调用 `run_generate` 执行出题图，状态中有 `error` 则抛 `ValueError`，否则转成 `GenerateResponse` |
| `app/graph/state` | 出题图状态 `GenerateState`：`request / history / draft / raw_output / parse_error / verify / attempts / max_attempts / response / error / trace`（`trace` 用 `add` reducer 逐节点累加） |
| `app/graph/build` | 组装并编译出题图（模块加载时编译一次）；4 个条件路由函数决定走向 `repair / verify_answer / finalize / END`；`run_generate` 注入 `max_attempts` |
| `app/graph/nodes` | 出题图 7 个节点的实现（见 §5.3） |
| `app/services/knowledge_node_service` | 读取 `knowledge_points.json`，按学段提供知识点候选清单（`lru_cache`） |
| `app/services/question_vector_service` | Chroma 向量化存储与相似检索；按 `user_questions_{userId}` 分集合；异常不阻断主流程 |
| `app/core/config` | `pydantic-settings` 读取 `.env` |
| `app/core/models` | `init_chat_model("openai:deepseek-chat")`、`init_embeddings(...)`，均 `lru_cache` |
| `app/core/prompts` | 分析 / 出题 / 复核三套 system prompt（`ANALYZE` / `GENERATE` / `VERIFY`）与 user prompt 构造函数（含纠错用的 `build_repair_user_prompt`） |
| `app/schemas` | 请求 / 响应 Pydantic 模型（camelCase 别名） |

### 4.5 前端分层（`zhuoxue-web`）

| 目录 | 职责 |
|---|---|
| `src/api` | 按模块封装 axios 调用；`request.ts` 负责注入 token、解包 `R.data`、统一错误提示 |
| `src/stores/user.ts` | Pinia：token（持久化到 `localStorage.zx_token`）、profile、登录 / 退出 |
| `src/router` | 路由表 + 全局守卫（未登录跳 `/login?redirect=`）+ 页面标题 |
| `src/layouts/AppLayout.vue` | 内页骨架：侧边菜单、顶部用户信息、今日待复习角标 |
| `src/views` | 10 个页面（见 §10） |
| `src/components` | `GenerateQuestionDialog`（错题→变式题）、`RandomGenerateDialog`（知识点→随机题） |
| `src/types/api.ts` | 与后端 DTO / VO 一一对应的 TS 类型 |

---

## 5. 主要实现流程

### 5.1 登录与鉴权

```
前端 LoginView ──POST /api/auth/login {phone,password}──▶ AuthController
   └─ AuthServiceImpl: 查 t_user → BCrypt.matches → JwtUtil.createToken(userId)
      (JWT payload: userId / iat / exp，默认 120 分钟)
   ◀── R{code:200, data:"<token>"}
前端 setToken → localStorage + Pinia；之后每个请求 axios 拦截器加 Authorization: Bearer <token>

后续请求 ──▶ JwtAuthInterceptor.preHandle:
   OPTIONS 直接放行 → 取 Bearer token → 解析 userId → UserContext.set(userId)
   → Controller/Service 用 UserContext.getUserId() 做数据隔离
   → afterCompletion 中 UserContext.clear()（Tomcat 线程复用，必须清理）
```

- 拦截范围：`/api/**`，白名单：`/api/auth/sms/send`、`/api/auth/sms/login`、`/api/auth/register`、`/api/auth/login`。
- Spring Security 自身的过滤链已 `permitAll`，项目只借用它的 `BCryptPasswordEncoder`。
- 短信验证码：`SecureRandom` 生成 6 位 → 写 Redis `sms:code:{phone}`（5 分钟）→ 调阿里云发送 → 成功后写冷却标记 `sms:sendtimelimit:{phone}`（60 秒）；校验成功立即删除，保证一次性。

### 5.2 录入错题 + AI 分析（核心流程）

```
WrongFormView                     zhuoxue-api                        zhuoxue-ai                    DeepSeek
    │ POST /api/wrong-questions       │                                  │                             │
    │────────────────────────────────▶│ WrongQuestionServiceImpl         │                             │
    │  content(必填) / myAnswer /     │ 1. 校验内容非空、用户已选学段      │                             │
    │  questionType / knowledgeNodeId │ 2. 若传 knowledgeNodeId：校验归属  │                             │
    │  ...                            │    (本人或 user_id=0)             │                             │
    │                                 │    并从中取出 subject/chapter/    │                             │
    │                                 │    knowledgePoint 作为"锚点"      │                             │
    │                                 │ 3. 组装 AiAnalyzeRequest ─────────▶│ analyze():                 │
    │                                 │                                  │  a. 读 JSON 知识点候选清单    │
    │                                 │                                  │  b. system + user prompt ───▶│
    │                                 │                                  │  ◀──────── JSON 文本 ────────│
    │                                 │                                  │  c. 去掉 ``` 围栏、json.loads  │
    │                                 │                                  │  d. 必填键 / 题型白名单 /      │
    │                                 │                                  │     难度 1~5 / stage 强制一致  │
    │                                 │                                  │  e. Pydantic AnalyzeResponse  │
    │                                 │                                  │  f. 向量化入库 Chroma(可选)    │
    │                                 │ ◀──────── AnalyzeResponse ───────│                             │
    │                                 │ 4. 按 学段+学科+知识点名+level=3   │                             │
    │                                 │    查 knowledge_nodes，未命中→500  │                             │
    │                                 │ 5. 写 wrong_question，ai_status=  │                             │
    │                                 │    SUCCESS                        │                             │
    │◀──── WrongQuestionCreateVO ─────│                                  │                             │
    │ 跳转详情页 /wrong-questions/:id  │                                  │                             │
```

**要点**

- 流程是**同步**的：AI 分析失败会直接返回 500 且**不入库**（代码中 `aiStatus=FAILED` 的赋值永远不会被持久化）。`ai_status` 的 `PENDING / PROCESSING` 是预留状态，前端 `WrongDetailView` 保留了轮询逻辑但目前不会触发。
- AI 返回的 `subject` / `knowledgePoint` 必须能在 `knowledge_nodes` 表中精确匹配到叶子节点（`level=3`），否则报"未匹配到知识点"。因此**知识点种子数据是硬依赖**。
- LLM 可选的知识点范围来自 `zhuoxue-ai/app/data/knowledge_points.json`（静态文件），**不是**数据库；两者需保持一致。

### 5.3 AI 出题（变式题 / 随机题）

#### 第一段：Java 侧（两个入口只差"参数从哪来"）

```
A. 错题 → 变式题：POST /api/generate/fromWrongQuestion/{id}
B. 知识点 → 随机题：POST /api/generate/fromKnowledgeNode/{id}?questionType=&difficulty=

zhuoxue-api (GeneratedQuestionServiceImpl)
  1. 校验错题 / 知识点存在（错题需属于本人）
  2. requireUserWithStage：学段为空 → 400 "请先选择学段"
  3. 组装 AiGenerateRequest（学段/学科/章节/知识点/题型/难度/参考题面）
       A：取错题自身的学科、题型、难度与题面作为参考
       B：取知识点节点所属学科、章节，题型 / 难度取查询参数（默认 解答题 / 3），无参考题面
  4. AiService.generate ──▶ zhuoxue-ai POST /generate
  5. 直接返回 GeneratedQuestionVO（含 knowledgeNodeName），**不写库**

用户在弹窗中点"保存" → POST /api/generate/save
  → 校验 content 非空、sourceQuestionId / knowledgeNodeId 至少一个、归属正确
  → 写 generated_question 表
```

#### 第二段：Python 侧 LangGraph 出题图

`generate_service.generate()` 只做薄封装：调用 `run_generate(request)` 执行下图，状态里有 `error` 就抛 `ValueError`，否则把 `response` 转成 `GenerateResponse`。图在模块加载时编译一次，每次请求 `invoke` 一次。

```
主路径（每一步都通过时）：
START ─▶ ①validate_request ─▶ ②load_history ─▶ ③generate_draft ─▶ ④normalize_check ─▶ ⑤verify_answer ─▶ ⑦finalize ─▶ END
          纯代码                纯代码            LLM 调用 ①          纯代码              LLM 调用 ②           纯代码

两个回路（由条件边决定）：
  ④ 结构校验不通过，且还有次数 ──▶ ⑥repair (LLM 调用) ──▶ 回到 ④
  ⑤ 复核不通过，且还有次数    ──▶ ⑥repair (LLM 调用) ──▶ 回到 ④ ──▶ ⑤ 再复核
```

| # | 节点 | 类型 | 做什么 |
|---|---|---|---|
| ① | `validate_request` | 纯代码 | 知识点或学段为空 → 写入 `error` 直接终止；题型不在白名单 → 归一为"解答题"；难度夹到 1~5 |
| ② | `load_history` | 纯代码 | 检索历史错题作为参考（规则见下），任何异常降级为空列表 |
| ③ | `generate_draft` | LLM | 用 `GENERATE_SYSTEM_PROMPT` 首次出题；只负责拿到结果，`attempts +1`；调用异常直接终止 |
| ④ | `normalize_check` | 纯代码 | **质检闸门**：非 JSON / 缺必填字段 / 题干为空 → 记 `parse_error`；通过则归一化题型、难度、文本字段与 `verified`，最后过 Pydantic |
| ⑤ | `verify_answer` | LLM | 用 `VERIFY_SYSTEM_PROMPT` 做**独立复核**（新的一次调用），只返回 `verified` + `verifyNote`；调用异常或结果无法解析时按"未通过"处理 |
| ⑥ | `repair` | LLM | 把"上一版原文 + 不通过原因"拼进 prompt 重新生成完整 JSON，`attempts +1`；产物回到 ④ 重新校验 |
| ⑦ | `finalize` | 纯代码 | 用复核结论覆盖草稿的 `verified / verifyNote`（复核关闭时回退用草稿自带的值），组装响应；不写库 |

条件边一览：

| 当前节点 | 条件 | 去向 |
|---|---|---|
| ① `validate_request` | 写入了 `error` | END |
| ③ `generate_draft` / ⑥ `repair` | LLM 调用本身抛异常 | END（图层面不再重试；LangChain 客户端自身仍按 `LLM_CHAT_MAX_RETRIES` 重试） |
| ④ `normalize_check` | 校验通过 | ⑤ `verify_answer` |
| | 校验失败，`attempts < max_attempts` | ⑥ `repair` |
| | 校验失败，`attempts ≥ max_attempts` | END，`error = "题目生成失败：…"` |
| ⑤ `verify_answer` | 复核通过，或复核已关闭 | ⑦ `finalize` |
| | 复核不通过，`attempts < max_attempts` | ⑥ `repair` |
| | 复核不通过，`attempts ≥ max_attempts` | ⑦ `finalize`，以 `verified = 0` 返回 |

**要点**

- **历史错题检索规则**（节点②）：有参考题面 → 按题面在用户 Chroma 集合中做相似检索；无题面 → 先按 `knowledge_point` 元数据过滤检索，为空再退化为纯相似检索。取回条数由 `GENERATE_HISTORY_TOP_K` 控制（默认 3），每条截断 300 字写入 prompt 的【历史错题】段。
- **`verified / verifyNote` 的含义已变为"独立复核结论"**（此前是出题模型的自校验）。`VERIFY_SYSTEM_PROMPT` 要求复核模型检查四件事：题干是否泄露答案、`answer` 与 `analysis` 是否一致、是否跨学段 / 跨学科、题型难度是否偏离约束。
- **两种结局**：硬失败（入参非法、模型调用异常、结构校验连续失败）→ 抛错，Java 返回 500 "生成题目失败"；软失败（复核始终不通过但次数用尽）→ 仍正常返回题目，`verified = 0`，由用户决定是否保存。
- **LLM 调用次数**：默认配置下（`GENERATE_MAX_ATTEMPTS=2`、复核开启）最少 2 次，触发纠错后 3~4 次；复核关闭时为 1~2 次。
- 两条出题链路（变式题 / 随机题）在 Python 侧走的是**同一张图**，差异只在入参。
- 生成结果**只返回不入库**，这是全局约定（见 §6）。

### 5.4 间隔复习

```
ReviewView ──GET /api/wrong-questions/review/today──▶ 返回 next_review_time 为 NULL 或 ≤ now 的错题，按到期时间升序
学生作答 ──POST /api/wrong-questions/{id}/review {result: REMEMBER|VAGUE|FORGET, remark?}

ReviewQuestionServiceImpl.review (@Transactional):
  间隔表 REVIEW_INTERVALS = {1, 2, 4, 7, 15, 30} 天
  ┌──────────┬────────────────────────────────────────────┬──────────────┬────────────┐
  │ 反馈      │ 档位 reviewStage                             │ 掌握状态      │ 下次间隔    │
  ├──────────┼────────────────────────────────────────────┼──────────────┼────────────┤
  │ REMEMBER  │ +1（封顶 5）；streak +1；correctCount +1     │ streak≥2→MASTERED，否则 VAGUE │ 按新档位取  │
  │ VAGUE     │ −1（下限 0）；streak=0；wrongCount +1         │ VAGUE        │ 1 天        │
  │ FORGET    │ 归 0；streak=0；wrongCount +1                 │ UNMASTERED   │ 1 天        │
  └──────────┴────────────────────────────────────────────┴──────────────┴────────────┘
  reviewCount +1；更新 wrong_question 的 mastery_status / review_stage / streak / 计数 / last&next_review_time
  同事务插入 review_record（含 mastery_before / mastery_after）
```

### 5.5 知识点级联与可见性

- 查询：`GET /api/knowledgeNode/subjects?stage=` → `/chapters?stage=&subject=` → `/points?stage=&subject=&chapter=`。
- 可见范围：`user_id IN (0, 当前用户)`，按名称去重且系统节点优先（`ORDER BY user_id ASC, id ASC`）。
- 写操作：只能改 / 删**本人**节点；删除要求无子节点且无错题引用；重命名一级节点会同步更新其子节点的冗余字段 `subject`。

---

## 6. 关键设计思路

| 设计 | 做法 | 为什么 |
|---|---|---|
| **前后端 + AI 服务三端分离** | Java 不直接调 LLM，而是经 HTTP 调 Python 服务 | Python 生态更适合提示词工程与向量检索；LLM 逻辑可独立迭代、独立扩容；Java 专注业务与事务 |
| **LLM 输出强约束 + 多层校验** | system prompt 要求"只输出一个 JSON、键名固定"；代码侧再做：剥 ``` 围栏 → `json.loads` → 必填键检查 → 题型白名单 → 难度范围 → 强制 `stage` 与请求一致 → Pydantic 类型校验 | LLM 输出天然不稳定；业务侧不能信任自由文本，必须把它变成可落库的结构化数据 |
| **出题链路用 LangGraph 图编排** | 7 个节点串成"校验入参 → 检索历史 → 出题 → 结构校验 → 独立复核 → 纠错 → 收尾"，条件边实现"不通过就带原因重出"的循环，`GENERATE_MAX_ATTEMPTS` 限制轮数；节点只返回增量、不原地改 state | 一次生成的质量不够稳：结构问题用纯代码兜底，语义问题（泄答案、答案与解析矛盾、超纲）交给第二次独立调用复核；纠错时把"上一版 + 不通过原因"喂回模型，比盲目重试更有针对性；流程分支显式写在路由函数里，便于排查和扩展 |
| **复核失败区分硬失败与软失败** | 入参非法、模型调用异常、结构校验连续失败 → 抛错；复核不通过但次数用尽 → 仍返回，以 `verified=0` 标记 | "题能用但不够好"不该让用户白等一场空，标记出来交给用户决定是否保存 |
| **知识点作为"锚点"** | 把候选清单塞进 prompt，要求逐字匹配；匹配不到输出"未知"；Java 再用 (学段, 学科, 名称, level=3) 回查数据库 | 避免 LLM 凭空发明知识点；保证错题最终挂到真实存在的节点上，便于按知识点统计与出题 |
| **学段贯穿全程** | 注册 / 个人中心必须选学段；分析、出题请求都带 `stage`；prompt 明令禁止超纲 | 防止给小学生出二次函数；也用于知识点匹配时过滤跨学段同名节点 |
| **"先预览、确认后保存"的出题约定** | 生成接口只返回不入库，`/save` 才落库 | 节省用户决策成本，避免大量低质量生成题污染数据；也便于用户编辑后再保存 |
| **向量检索为增强、不是依赖** | `EMBEDDING_MODEL` 未配置 → 跳过存储、检索返回空；任何向量库异常只记日志 | 出题主流程不能被可选功能拖垮 |
| **数据隔离在 Service 层强制执行** | 所有查询 / 更新 / 删除条件都带 `user_id = UserContext.getUserId()`；"不属于我"等价于"不存在" | 不依赖前端传 userId，从根本上防越权 |
| **统一响应与异常** | `R<T>{code,message,data}`；`BusinessException(code,msg)` → `GlobalExceptionHandler` | 前端只需一套判断逻辑；HTTP 状态码恒为 200，业务码放 body |
| **ThreadLocal 用户上下文** | 拦截器 `preHandle` 写入、`afterCompletion` 清理 | 零侵入获取当前用户；清理是为了应对线程池复用导致串号 |
| **安全边界** | 密码 BCrypt；验证码 Redis + TTL + 一次性；AI 服务只绑 `127.0.0.1`；CORS 仅放行 localhost；分页上限 50；排序字段白名单 | 最小暴露面，防止参数滥用 |
| **逻辑删除** | `t_user`、`wrong_question` 用 `@TableLogic`；其余表物理删除 | 核心业务数据可追溯；关联表 / 配置表无需保留 |

---

## 7. 目录结构说明

```
zhuoxue/
├── README.md                         # 快速上手（简版）
├── docs/PROJECT_GUIDE.md             # 本文档
├── .gitignore                        # 根级忽略规则（.env / application.yaml / .venv / chroma / target …）
├── sql/
│   ├── init/                         # 7 张表的建表脚本（无外键约束，仅索引）
│   │   ├── user.sql                  #   t_user（含 USE zhuoxue;）
│   │   ├── knowledge_nodes.sql       #   knowledge_nodes
│   │   ├── wrong_question.sql        #   wrong_question（核心表）
│   │   ├── tag.sql / question_tag.sql
│   │   ├── generated_question.sql
│   │   └── review_record.sql
│   └── data/
│       └── knowledge_nodes_data.sql  # 系统预置知识点种子（user_id=0，当前仅 大学/Python）
│
├── zhuoxue-web/                      # 前端工程
│   ├── vite.config.ts                # @ 别名；/api 代理（当前未被实际使用，见 §11）
│   ├── src/
│   │   ├── main.ts                   # Pinia → Router → Element Plus(中文) → 全量注册图标
│   │   ├── App.vue
│   │   ├── api/                      # request.ts + 7 个模块封装
│   │   ├── stores/user.ts
│   │   ├── router/index.ts
│   │   ├── layouts/AppLayout.vue
│   │   ├── views/                    # Login / Register / WrongList / WrongForm / WrongDetail
│   │   │                             # Review / Tag / GeneratedQuestionList / KnowledgeNode / Profile
│   │   ├── components/               # GenerateQuestionDialog / RandomGenerateDialog / MasteryTag(空文件)
│   │   ├── types/api.ts
│   │   └── styles/main.css
│   └── public/                       # favicon、登录页背景、标题图
│
├── zhuoxue-api/                      # 后端工程（Maven，含 mvnw / mvnw.cmd，Maven 3.10.1）
│   ├── pom.xml
│   ├── src/main/java/com/zhuoxue/
│   │   ├── ZhuoxueApiApplication.java
│   │   └── api/                      # controller / service(+impl) / mapper / model / security / config / common / exception
│   ├── src/main/resources/
│   │   ├── application.yaml          # 本地真实配置（gitignore，不入库）
│   │   └── application.yaml.example  # 配置模板
│   └── src/test/                     # 仅一个 Spring 上下文加载测试
│
└── zhuoxue-ai/                       # AI 服务工程
    ├── .env / .env.example           # 本地密钥 / 模板
    ├── requirements.txt
    ├── test_main.http                # 示例请求（内容已过时，见 §11）
    └── app/
        ├── main.py                   # uvicorn 入口（reload=True）
        ├── api/                      # routes.py 汇总 health / analyze / generate
        ├── services/                 # analyze / generate(薄封装) / knowledge_node / question_vector
        ├── core/                     # config.py / models.py / prompts.py（分析 / 出题 / 复核三套提示词）
        ├── schemas/                  # analyze.py / generate.py
        ├── graph/                    # 出题图：state.py(状态) / build.py(组装+路由) / nodes.py(7 个节点)
        └── data/
            ├── knowledge_points.json # LLM 用的知识点候选清单
            └── chroma/               # 本地向量库（gitignore）
```

---

## 8. 数据模型

| 表 | 作用 | 关键字段 | 删除策略 |
|---|---|---|---|
| `t_user` | 用户 | `phone`(唯一)、`password_hash`(BCrypt，短信注册可为 NULL)、`stage`、`avatar_url`、`status` | 逻辑删除 |
| `knowledge_nodes` | 三级知识点树 | `user_id`(0=系统)、`parent_id`(0=根)、`stage`、`subject`、`name`、`level`(1/2/3)；唯一键 `(user_id,stage,parent_id,name)` | 物理删除 |
| `wrong_question` | 错题主表（核心） | `knowledge_node_id`、冗余 `subject/stage`、`question_type`、`difficulty`、`content`、`my_answer`、`correct_answer`、`error_reason`、`ai_analysis`、`ai_solution`、`ai_status`；复习字段 `mastery_status / review_stage / streak / review_count / correct_count / wrong_count / next_review_time / last_review_time` | 逻辑删除 |
| `tag` | 用户标签 | `user_id`、`name`、`color`；唯一键 `(user_id,name)` | 物理删除 |
| `question_tag` | 错题 ↔ 标签 | `question_id`、`tag_id`；唯一键 `(question_id,tag_id)` | 物理删除 |
| `generated_question` | AI 生成并保存的题 | `source_question_id`(来源错题，可空)、`knowledge_node_id`、`question_type`、`difficulty`、`content`、`answer`、`analysis`、`verified`、`verify_note` | 物理删除 |
| `review_record` | 复习记录 | `question_id`、`result`、`mastery_before/after`、`remark`、`review_time`、`next_review_time` | 不删除 |

关系：`t_user 1─N wrong_question N─1 knowledge_nodes`；`wrong_question N─N tag`（经 `question_tag`）；`wrong_question 1─N review_record`；`wrong_question 1─N generated_question`。
表间**未定义外键约束**，关联完整性由 Service 层校验保证。

枚举约定：

- `ai_status`：`PENDING / PROCESSING / SUCCESS / FAILED`（实际落库只会出现 `SUCCESS`）
- `mastery_status`：`UNMASTERED / VAGUE / MASTERED`
- `review_record.result`：`REMEMBER / VAGUE / FORGET`
- `stage`：`小学 / 初中 / 高中 / 大学 / 成人/职业`（`UserStages.ALL`）
- `question_type`：`选择题 / 填空题 / 判断题 / 计算题 / 解答题 / 证明题 / 应用题 / 其他`
- `difficulty`：1~5 整数，越大越难，默认 3

---

## 9. 运行与配置要求

### 9.1 环境依赖

| 组件 | 版本要求 | 必需性 |
|---|---|---|
| JDK | 17 | 必需 |
| Maven | 3.9+（或直接用 `mvnw`，内置 3.10.1） | 必需 |
| Node.js / npm | `^22.18.0 \|\| >=24.12.0` | 必需 |
| Python | 3.11+（`chromadb` 1.x；本地开发使用 3.13） | 必需 |
| MySQL | 8 | 必需 |
| Redis | 任意近期版本 | 必需（验证码） |
| MinIO | — | 可选（仅头像） |
| 阿里云短信服务（dypnsapi） | — | **注册 / 短信登录 / 改密的硬依赖** |
| DeepSeek API Key | — | 必需（`deepseek-chat` 或 `deepseek-reasoner`） |
| Embedding API（示例为硅基流动 `BAAI/bge-m3`） | — | 可选（开启后历史错题检索生效） |

### 9.2 后端配置 `zhuoxue-api/src/main/resources/application.yaml`

从 `application.yaml.example` 复制后修改。关键项：

| 配置键 | 说明 |
|---|---|
| `server.port` | 默认 `8080` |
| `spring.servlet.multipart.max-file-size` | `5MB`（与下方 `minio.max-size-mb` 共同限制头像大小） |
| `spring.datasource.url / username / password` | MySQL 连接，库名 `zhuoxue`，`serverTimezone=Asia/Shanghai` |
| `spring.data.redis.host / port / password` | Redis；本地无密码留空 |
| `jwt.secret` | HMAC 签名密钥，≥ 32 字节；`jwt.access-expire-minutes` 默认 120 |
| `aliyun.sms.access-key-id / access-key-secret` | 阿里云 AK（签名与模板编号当前写死在代码里，见 §11） |
| `minio.endpoint / access-key / secret-key / bucket / public-domain / max-size-mb` | `public-domain` 为空时回退为 `endpoint/bucket`；`max-size-mb` 默认 2 |
| `ai.base-url / analyze-path / generate-path / connect-timeout-seconds / read-timeout-seconds` | 指向 Python 服务，读超时默认 60s（按**整个** HTTP 请求计，见 §11 第 2 条） |
| `springdoc.* / knife4j.*` | 接口文档，`/doc.html`、`/v3/api-docs` |

> 该文件已被 `.gitignore` 排除，仓库只保留 `.example` 模板。

### 9.3 AI 服务配置 `zhuoxue-ai/.env`

从 `.env.example` 复制。关键项：

| 变量 | 必填 | 说明 |
|---|---|---|
| `LLM_CHAT_MODEL / LLM_CHAT_API_KEY / LLM_CHAT_BASE_URL` | **是** | 对话模型，默认 `deepseek-chat` @ `https://api.deepseek.com` |
| `LLM_CHAT_TEMPERATURE` | 否 | 默认 0.2 |
| `LLM_CHAT_TIMEOUT` | 否 | 默认 60s，按**单次** LLM 调用计；出题一次请求会串行调用多次，Java 侧读超时需留足余量（见 §11 第 2 条） |
| `LLM_CHAT_MAX_RETRIES` | 否 | 默认 2 |
| `GENERATE_MAX_ATTEMPTS` | 否 | 出题图最多出题几轮（首版 + 纠错），默认 2；**`.env.example` 尚未列出** |
| `GENERATE_VERIFY_ENABLED` | 否 | 是否开启独立复核，默认 `true`；关闭后节点⑤跳过，`verified / verifyNote` 沿用草稿自带的值 |
| `GENERATE_HISTORY_TOP_K` | 否 | 出题时检索的历史错题条数，默认 3 |
| `EMBEDDING_MODEL / EMBEDDING_API_KEY / EMBEDDING_BASE_URL` | 否 | 留空则关闭向量化存储与历史错题检索 |
| `KNOWLEDGE_DATA_PATH` | 否 | 默认 `app/data/knowledge_points.json`，相对 `zhuoxue-ai` 根目录 |
| `CHROMA_PERSIST_DIR / CHROMA_COLLECTION_PREFIX` | 否 | 默认 `app/data/chroma`、`user_questions` |
| `APP_HOST / APP_PORT` | 否 | 默认 `127.0.0.1:8000` |

> 配置由 `pydantic-settings` 在启动时一次性读取，模型客户端和知识点清单均有 `lru_cache`，**修改后需重启服务**。
> `GENERATE_*` 三项为出题图新增配置，目前只存在于 `config.py` 的默认值中，按需手动加进 `.env` 即可生效（大小写不敏感）。

### 9.4 启动顺序

推荐顺序：**MySQL / Redis（/ MinIO）→ AI 服务 → 后端 → 前端**。

```bash
# 1. 数据库（按顺序执行；user.sql 内含 USE zhuoxue，其余需指定库）
mysql -u root -p -e "CREATE DATABASE zhuoxue DEFAULT CHARSET utf8mb4;"
for f in user knowledge_nodes wrong_question tag question_tag generated_question review_record; do
  mysql -u root -p zhuoxue < sql/init/$f.sql
done
mysql -u root -p zhuoxue < sql/data/knowledge_nodes_data.sql   # 种子必导，否则 AI 无法匹配知识点

# 2. AI 服务（必须在 zhuoxue-ai 目录下以 -m 方式启动，才能从根目录加载 .env）
cd zhuoxue-ai
python -m venv .venv && .venv/Scripts/activate      # Windows；macOS/Linux 用 .venv/bin/activate
pip install -r requirements.txt
copy .env.example .env                               # 填入 LLM_CHAT_API_KEY
python -m app.main                                   # http://127.0.0.1:8000/docs

# 3. 后端
cd zhuoxue-api
copy src/main/resources/application.yaml.example src/main/resources/application.yaml
mvnw.cmd spring-boot:run                             # http://localhost:8080/doc.html

# 4. 前端
cd zhuoxue-web
npm install
npm run dev                                          # http://localhost:5173
```

其他前端脚本：`npm run build`（类型检查 + 打包）、`npm run lint`（oxlint + eslint）、`npm run type-check`。
后端测试：`mvnw.cmd test`（仅上下文加载测试，需 MySQL / Redis 可用）。

---

## 10. 基本使用方法

### 10.1 页面地图

| 路由 | 页面 | 做什么 |
|---|---|---|
| `/login` | 登录 | 密码登录 / 短信登录（未注册手机号自动建号，学段为空需去个人中心补） |
| `/register` | 注册 | 手机号 + 密码 + 短信验证码 + 学段 |
| `/wrong-questions` | 错题本（首页） | 分页列表；按关键词 / 学科 / 章节 / 知识点 / 难度 / 掌握状态 / 录入时间筛选 |
| `/wrong-questions/new` | 新增错题 | 粘贴题面（≥5 字），可选我的答案 / 题型 / 正确答案 / 错因 / 自建知识点；提交即触发 AI 分析 |
| `/wrong-questions/:id` | 错题详情 | 查看 AI 解析与解法、掌握状态、复习统计；编辑、删除、打标签、**"再练一题"**（变式题弹窗） |
| `/review` | 今日复习 | 逐题提交"记得 / 模糊 / 忘记"，立即显示下次复习间隔 |
| `/generated-questions` | AI 生成题 | 已保存生成题的列表、筛选、编辑、删除 |
| `/knowledge` | 知识点管理 | 按学段浏览三级树；新建 / 重命名 / 删除自建节点；对叶子节点可**随机出题** |
| `/tags` | 标签管理 | 标签 CRUD |
| `/profile` | 个人中心 | 修改昵称 / 学段、上传头像、修改密码 |

### 10.2 典型使用路径

1. 注册并选择学段（例如「大学」）→ 登录。
2. 进入「新增错题」，粘贴题面 → 提交 → 后端调用 AI，成功后跳到详情页，可以看到 AI 识别的学科、知识点、题型、难度、正确答案、错因、解析与分步解法。
3. 在详情页点「再练一题」→ 弹窗展示变式题（答案默认隐藏，先想再看）→ 满意就点「保存」。弹窗只在复核通过时显示「AI 自检通过」标签；未通过时会改为显示复核说明（`verifyNote`），建议先核对答案再保存。
4. 在「知识点管理」选择某个叶子节点 → 随机出题（可选题型 / 难度）→ 保存。
5. 每天打开「今日复习」，侧边菜单角标会显示到期题数；逐题作答，系统自动安排下次复习。

### 10.3 接口调用约定（给前端 / 联调者）

- Base URL：`http://localhost:8080`；所有业务接口以 `/api` 开头；除 4 个认证接口外均需 `Authorization: Bearer <token>`。
- 响应统一为 `{ code, message, data }`，**HTTP 状态码恒为 200**，请以 `code` 判断：`200` 成功、`400` 参数 / 业务错误、`401` 未登录 / token 失效、`404` 资源不存在（含"不属于你"）、`429` 发送过于频繁、`500` 系统或 AI 异常。
- 分页：请求 `pageNum`(从 1 起) / `pageSize`(≤50)，响应 `PageResult{records,total,pageNum,pageSize}`。
- 分页查询参数走 URL query（GET 无请求体）；更新类接口"传了才改"，未传字段保持原值。
- 在线文档：Knife4j `http://localhost:8080/doc.html`，先登录拿 token，点右上角 Authorize 填入即可调试。AI 服务文档：`http://127.0.0.1:8000/docs`。

### 10.4 AI 服务接口

| 接口 | 请求关键字段 | 响应关键字段 |
|---|---|---|
| `POST /analyze` | `userId`、`stage`(必填)、`content`(必填)、`questionType?`、`subject?`、`chapter?`、`knowledgePoint?`、`correctAnswer?`、`errorReason?`、`myAnswer?` | `stage, subject, chapter, knowledgePoint, questionType, difficulty, correctAnswer, errorReason, aiAnalysis, aiSolution` |
| `POST /generate` | `userId`、`stage`、`knowledgePoint`(必填)、`subject`、`chapter`、`questionType`(默认解答题)、`difficulty`(默认 3)、`content?`(参考题面) | `questionType, difficulty, content, answer, analysis, verified(0/1), verifyNote` |
| `GET /health` | — | `{status, service, version}` |

`/generate` 的请求 / 响应字段未变，但内部已改为出题图（§5.3）：`stage` 或 `knowledgePoint` 为空会直接失败；`verified / verifyNote` 现在表示**独立复核结论**（复核关闭时为出题模型的自校验）。

AI 服务**无鉴权**，仅靠绑定 `127.0.0.1` 保护，`userId` 由 Java 侧传入，请勿直接对外暴露。

---

## 11. 常见问题与注意事项

### 配置与启动

1. **短信是注册的硬门槛。** 注册、短信登录、修改密码都要先通过阿里云短信验证；没有可用的短信签名 / 模板时无法创建新用户（只能直接写库）。签名 `恒创联众` 与模板编号 `100001` 目前**写死在 `SmsCodeServiceImpl`**，`AliyunSmsProperties` 中的 `signName / templateCode` 字段未被使用，部署前需确认这两个值在你的阿里云账号下真实可用。
2. **出题一次请求会串行调用 2~4 次 LLM，三层超时的口径不一致。** Python 侧 `LLM_CHAT_TIMEOUT`（60s）按**单次调用**计；Java 侧 `ai.read-timeout-seconds`（60s）和前端出题接口的 90s 按**整个请求**计。出题图改造后，只要触发复核不通过或纠错，整个请求就可能远超 60s，出现"Java / 前端已报超时，Python 仍在继续生成"的情况（该链路不入库，不会产生脏数据）。`.example` 中两处都是 60 本身就是边界值，需要按"单次调用超时 × 调用次数"重新评估，或调低 `GENERATE_MAX_ATTEMPTS`、关闭 `GENERATE_VERIFY_ENABLED`。
3. **前端超时比后端短。** axios 全局超时 30s，AI 出题接口单独放宽到 90s，但"新增错题"（内部也要调 AI）仍用 30s，可能出现"前端已报超时、后端稍后其实成功"的情况；后端若失败则不会入库，不会产生脏数据。
4. **必须在 `zhuoxue-ai` 目录下用 `python -m app.main` 启动**，否则相对路径（`.env`、`app/data/...`）会解析失败。
5. **AI 服务默认只监听 `127.0.0.1`。** 若后端与 AI 服务不在同一台机器，需同时修改 `.env` 的 `APP_HOST` 和 `application.yaml` 的 `ai.base-url`，并自行加网络层防护。
6. **CORS 只放行 `http://localhost:*` 与 `http://127.0.0.1:*`**，部署到其他域名需修改 `WebMvcConfig.addCorsMappings`。
7. **Vite 代理实际未生效。** `vite.config.ts` 配置了 `/api → 8080` 代理，但 `request.ts` 的 `baseURL` 是绝对地址 `http://localhost:8080`，请求直连后端（依赖 CORS）。README 中"通过 Vite 代理转发"的描述与当前代码不一致。
8. **`.env.example` 中"向量模型当前未使用"的注释已过时。** `question_vector_service` 实际在分析时写入库、出题时检索；只是该项为可选项。

### 数据与功能

9. **知识点种子数据必须导入，且当前只有「大学 / Python」。** 其他学段在 `knowledge_points.json` 和 `knowledge_nodes_data.sql` 中均无数据，LLM 没有候选清单 → 返回"未知" → Java 报"未匹配到知识点"。解决办法：① 扩充上述两个文件（需保持一致）；或 ② 用户在「知识点管理」自建三级节点，并在录入错题时**手动选中**该自建知识点（前端下拉只显示本人自建的叶子节点，系统节点由 AI 匹配）。
10. **短信自动注册的账号学段为空。** 录入错题、AI 出题都会被拦截（400 "请先选择学段"），需先到个人中心设置学段；这类账号也没有密码，需通过"修改密码"（短信验证）后才能用密码登录。
11. **AI 分析失败不会入库。** 流程是同步的，AI 超时 / 返回非 JSON / 知识点未命中都会导致本次录入失败，需要重试。`ai_status` 实际只会落库 `SUCCESS`；前端的"PENDING / PROCESSING 轮询"是预留逻辑。
12. **系统预置知识点（`user_id=0`）任何人不可改删**，包括在已有错题引用的节点上也不允许删除自建节点。
13. **生成题默认不入库。** 关闭弹窗即丢弃；点「保存」后才出现在「AI 生成题」列表。`verified=0` 表示独立复核未通过（复核调用失败、结果无法解析也按此处理），`verifyNote` 里会写明原因，建议核对后再保存。
14. **删除标签会同时解除其与所有错题的关联**；删除错题为逻辑删除，复习记录仍保留在 `review_record`。
15. **头像限制**：仅 `jpg / png / webp`，大小 ≤ `minio.max-size-mb`（默认 2MB）；修改资料时 `avatarUrl` 必须是本系统 MinIO 域名下的地址，换新头像会删除旧对象。

### 已知代码层面的不一致 / 预留项

16. `zhuoxue-ai/.env.example` **尚未列出**出题图新增的三项配置（`GENERATE_MAX_ATTEMPTS` / `GENERATE_VERIFY_ENABLED` / `GENERATE_HISTORY_TOP_K`），目前取 `config.py` 的默认值；复制模板后需手动补充才能调整。
17. `zhuoxue-web/src/components/MasteryTag.vue` 为**空文件**且未被引用。
18. `zhuoxue-ai/test_main.http` 示例的 `/`、`/hello/User` 路由不存在，实际路由见 §10.4。
19. 路由命名风格不统一：知识点接口为 `/api/knowledgeNode`（驼峰），其余为 kebab-case（如 `/api/wrong-questions`）。
20. `OpenApiConfig` 中分组显示名为"卓学错题本接口"（疑为"琢学"笔误），其余处均为"琢学"。
21. AI 分析结果按 `(stage, subject, name, level=3)` 回查知识点时**未限定 `user_id`**；若系统节点与用户自建节点在同一学段 / 学科下同名，查询会命中多行。属潜在风险，使用时避免创建与系统节点同名的自建知识点。
22. 测试覆盖：后端仅一个 Spring 上下文加载测试，AI 服务（含出题图的条件路由）与前端无自动化测试。
23. 出题图的 `trace` 字段只在图内部逐节点累加，`generate_service` 既不输出也不返回它。排查"这次走了哪条分支、重试了几次"时，目前没有日志可查。
24. `verified / verifyNote` 的**字段名没变但语义已变**：由"出题模型的自校验"变为"独立复核结论"。前端标签仍写「AI 自检通过」，数据库列注释和 Java DTO 的 Schema 描述仍写"AI 自校验"，与现状不完全对应。
25. `analyze_service` 仍是单次 `invoke` 的过程式写法，未迁移到 LangGraph；分析（单次调用）与出题（图编排 + 复核）目前是两种实现风格，错题分析**没有**独立复核环节。

---

## 12. 待补充事项汇总

以下信息无法从当前仓库确认，建议由项目负责人补充：

| 项 | 说明 |
|---|---|
| 项目立项背景 / 目标用户 / 路线图 | README 仅有一句定位描述 |
| 作者 / 团队 / 联系方式 | 代码中仅有 OpenAPI 联系人字段 |
| 开源许可证 | 仓库无 `LICENSE` 文件 |
| 部署方案 | 无 Dockerfile / CI 配置 / 部署文档；生产域名、MinIO 公开域名、Nginx 配置均未知 |
| 阿里云短信签名与模板 | 实际申请信息、模板内容 |
| 其他学段的知识点种子数据 | 小学 / 初中 / 高中 / 成人/职业 |
| README 中"拍照录入"的实现计划 | 代码中未见 OCR / 图片上传题目相关逻辑 |
| 错题分析是否也迁移到 LangGraph | 目前只有出题链路用了图编排与复核，`analyze_service` 仍为单次调用的过程式实现 |
| 异步 AI 分析规划 | `ai_status` 的 `PENDING / PROCESSING` 与前端轮询已预留，但后端为同步实现 |
