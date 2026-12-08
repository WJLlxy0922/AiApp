# AiApp 对话台（前端）

后端 `AiApp`（Spring Boot + Spring AI + DeepSeek）的极简调试前端。
**零依赖、零构建**：三个文件（`index.html` / `styles.css` / `app.js`）+ 一个 Node 静态服务器。

## 覆盖的接口

| 页面能力 | 后端接口 |
|---|---|
| 同步发送 | `POST /api/chat`，body `{"message":"..."}` → `{"reply":"..."}` |
| 流式发送 | `POST /api/chat/stream`，body `{"message":"..."}` → `text/event-stream` |
| 检测连接 | `GET /api/chat`（不带 `message`，预期 400，只验证网络与 CORS） |

## 启动

**1. 起后端**（必须先，端口 8080）

最简单：在项目根目录运行一键脚本（会自动设置 `JAVA_HOME` 和 `DEEPSEEK_API_KEY`）

```powershell
.\run.ps1
```

> 首次运行若提示「禁止运行脚本」，先执行一次：
> `Set-ExecutionPolicy -Scope CurrentUser RemoteSigned`

手动方式（等价）：

```powershell
$env:JAVA_HOME="E:\2_projectQingLv\jdk\jdk-17.0.20"
$env:DEEPSEEK_API_KEY="sk-你的密钥"   # 从 https://platform.deepseek.com/api_keys 获取
mvn spring-boot:run
# 或： mvn -DskipTests package; java -jar target\AiApp-0.0.1-SNAPSHOT.jar
```

> API Key 从环境变量 `DEEPSEEK_API_KEY` 读取；一键脚本则从根目录 `.env` 文件读取。
> `.env` 已被 `.gitignore` 忽略，不会提交到 Git。

**2. 起前端**

```powershell
node web\serve.js
# → http://127.0.0.1:5173
```

也可以直接双击 `web\index.html`（`file://` 打开，后端 CORS 已放行 `null` 来源）。

## 已验证的行为

- 流式模式：逐帧追加文本，带闪烁光标与实时「耗时 / 字数」
- 同步模式：一次性渲染，显示总耗时
- 空消息 / 后端未启动 / 接口 4xx：气泡变红并给出排查提示
- 流式进行中可「停止」（`AbortController`），已收到的内容保留
- 模式与后端地址存 `localStorage`，刷新不丢

## 已知约束

- 后端 `WebCorsConfig` 只放行本机来源（`null` / `localhost` / `127.0.0.1` 任意端口），
  换机器或部署到域名后必须同步修改，否则浏览器直接拦请求。
- 对话是**无状态单轮**的：后端没有 `ChatMemory`，所以页面上的多轮只是「把多条
  独立请求的回复堆在一起」，模型并不记得上下文。要做真多轮，得先在后端接上会话记忆。
- 仅用于本地调试，没有任何鉴权；不要把带 API Key 的后端直接暴露到公网。

## 文件说明

```
web/
├── index.html   页面结构（顶栏 / 对话区 / 输入区）
├── styles.css   深色主题样式，含流式光标、气泡、响应式
├── app.js       全部逻辑：同步 / 流式 / SSE 解析 / 错误处理
└── serve.js     零依赖静态服务器（Node，默认 5173）
```
