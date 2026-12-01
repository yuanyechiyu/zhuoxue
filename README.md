# 琢学 · 智能错题本

一个面向学生的错题管理与 AI 辅助学习系统：拍照/录入错题后由大模型自动分析知识点与错因，支持按知识点变式出题、随机出题和间隔复习。

## 技术架构

| 模块 | 目录 | 技术栈 | 默认端口 |
|---|---|---|---|
| 前端 | `zhuoxue-web` | Vue 3 + TypeScript + Vite + Element Plus + Pinia + Vue Router + Axios | 5173 |
| 后端 | `zhuoxue-api` | Spring Boot 3.3 + MyBatis-Plus + MySQL + Redis + JWT + MinIO + Knife4j | 8080 |
| AI 服务 | `zhuoxue-ai` | FastAPI + LangChain / LangGraph + Chroma + DeepSeek | 8000 |

调用链：`浏览器 → Spring Boot（鉴权/业务/持久化） → FastAPI（LLM 分析与出题） → DeepSeek API`

## 目录结构
```bash
zhuoxue/
├── zhuoxue-web/                  # 前端工程
│   ├── src/api/                  # 接口封装（axios）
│   ├── src/views/                # 页面：错题列表/录入/详情、复习、知识点、标签、个人中心
│   ├── src/components/           # AI 出题弹窗等公共组件
│   └── src/stores/               # Pinia 状态（用户 token / profile）
├── zhuoxue-api/                  # 后端工程
│   └── src/main/
│       ├── java/com/zhuoxue/api/ # controller / service / mapper / model / security
│       └── resources/            # application.yaml（本地，不入库）+ .example 模板
├── zhuoxue-ai/                   # AI 服务工程
│   ├── app/api/                  # /analyze、/generate 路由
│   ├── app/services/             # 错题分析、变式题生成、知识点匹配、向量化
│   ├── app/core/                 # 配置、提示词、LLM 客户端
│   └── app/data/                 # 知识点候选清单、Chroma 本地库（不入库）
└── sql/
├── init/                     # 建表脚本（user / wrong_question / knowledge_nodes / tag / ...）
└── data/                     # 系统预置知识点种子数据
```

## 主要功能

- 用户体系：注册、密码登录、短信验证码登录、JWT 鉴权、资料与头像（MinIO 存储）
- 错题管理：录入（AI 自动分析知识点/错因/题型）、编辑、逻辑删除、按学科/章节/知识点/难度/掌握状态/时间区间多条件筛选
- 知识点体系：固定三级「学科 → 章节 → 知识点」，区分系统预置（`user_id = 0`，只读）与用户自建节点
- AI 能力：错题分析、按错题生成变式题、按知识点随机出题（均遵循“先出题、用户确认后再保存”）
- 复习：今日待复习列表、逐题提交复习结果
- 标签：自定义标签与错题多对多关联

## 环境要求

- JDK 17、Maven 3.9+（或直接使用工程自带 `mvnw`）
- Node.js 22.18+ / 24.12+、npm
- Python 3.11+（`chromadb` 1.x 需要较新版本）
- MySQL 8、Redis、MinIO（可选，仅头像功能依赖）
- 一个可用的 DeepSeek API Key

## 快速开始

### 1. 初始化数据库

```bash
mysql -u root -p -e "CREATE DATABASE zhuoxue DEFAULT CHARSET utf8mb4;"
mysql -u root -p zhuoxue < sql/init/user.sql
mysql -u root -p zhuoxue < sql/init/knowledge_nodes.sql
mysql -u root -p zhuoxue < sql/init/wrong_question.sql
mysql -u root -p zhuoxue < sql/init/tag.sql
mysql -u root -p zhuoxue < sql/init/question_tag.sql
mysql -u root -p zhuoxue < sql/init/generated_question.sql
mysql -u root -p zhuoxue < sql/init/review_record.sql
mysql -u root -p zhuoxue < sql/data/knowledge_nodes_data.sql
```

> 知识点种子数据必须导入，否则 AI 分析无法匹配到系统知识点，结果会统一降级为“未知”。

### 2. 启动 AI 服务（8000）

```bash
cd zhuoxue-ai
python -m venv .venv
.venv\Scripts\activate          # Windows
pip install -r requirements.txt
copy .env.example .env          # 填入 LLM_CHAT_API_KEY
python -m app.main
```

必须在 `zhuoxue-ai` 目录下以 `-m` 方式启动，服务会从项目根目录加载 `.env`。

### 3. 启动后端（8080）

```bash
cd zhuoxue-api
copy src\main\resources\application.yaml.example src\main\resources\application.yaml
# 修改其中的 MySQL / Redis / JWT / MinIO / 阿里云短信配置
mvnw.cmd spring-boot:run
```

接口文档（Knife4j）：<http://localhost:8080/doc.html>

### 4. 启动前端（5173）

```bash
cd zhuoxue-web
npm install
npm run dev
```

前端通过 Vite 代理把 `/api` 转发到 `http://localhost:8080`。

## 配置说明

- `zhuoxue-api/src/main/resources/application.yaml`：真实后端配置，**已在 .gitignore 中排除**，仓库只保留 `.example` 模板
- `zhuoxue-ai/.env`：AI 服务密钥配置，**不入库**，仓库只保留 `.env.example`
- 两个配置里的超时需保持一致：`ai.read-timeout-seconds` 应大于 `LLM_CHAT_TIMEOUT`

## 开发约定

- 后端统一使用 `R<T>` 包装响应，`UserContext` 获取当前登录用户，所有按 ID 的操作都会校验数据归属
- 分页查询使用 MyBatis-Plus 分页插件，排序字段做白名单校验
- AI 生成题目统一遵循“生成仅返回、用户确认后调用保存接口入库”
- 系统预置知识点（`user_id = 0`）任何用户都不可增删改

## 安全提示

仓库中不包含任何真实密钥。若你 fork 后部署，请务必自行配置 `.env` 与 `application.yaml`，并不要把这两个文件提交到版本库。