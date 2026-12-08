---
tags:
  - 天平校验视频分析项目
  - AI协作
  - 变更记录
  - 问题排查
类型: AI开发维护记录
项目: 天平校验视频分析系统
组别: 第1组
最后更新: 2026-12-08
---

# AI 开发变更与问题解决手册

这份文档用于解决跨对话记忆丢失的问题。以后每次让 AI 修改系统、修复缺陷、重新打包或调整文档时，都从这里继续，不依赖临时聊天记录。

文档分两部分：

- 变更记录：说明某次需求是什么、AI 改了什么、涉及哪些文件、如何验证。
- 问题解决知识库：记录已经出现过的故障、原因、处理办法和预防措施。

## 一、维护规则

1. AI 在开始修改前，先阅读本文件并搜索是否已有同类问题。
2. 每次完成修改后，追加一条 `CHG-YYYYMMDD-NN` 变更记录。
3. 每解决一个不明显、可复发或曾经排查较久的问题，追加一条 `KB-YYYYMMDD-NN`。
4. 同一个问题再次发生时，更新原条目的“最近复现”和“新增处理”，不要删除旧结论。
5. 结论被新方案取代时，保留旧条目，标记“已取代”，并链接到新条目。
6. 验证结果要写命令、页面结果或日志结果，不能只写“已测试”。
7. 数据库密码、用户密码、SSH 密码等敏感信息不得写入本文件。
8. 用户没有明确要求时，修改只保留在工作区，不自动提交或推送 Git。

### 1.1 变更记录模板

```markdown
### CHG-YYYYMMDD-NN 简短标题

| 项目 | 内容 |
|---|---|
| 日期 | YYYY-MM-DD |
| 提出人 | 用户 / 成员甲 / 成员乙 |
| 原始要求 | 用户实际提出的要求 |
| AI 实施 | AI 实际完成的修改 |
| 影响文件 | 主要文件列表 |
| 验证 | 执行过的验证和结果 |
| 发布物 | 如有安装包，记录路径、大小和 SHA256 |
| Git 状态 | 工作区 / 已提交 commit / 已推送分支 |
| 状态 | 已完成 / 待用户验收 / 已取代 |
```

### 1.2 问题知识库模板

```markdown
### KB-YYYYMMDD-NN 简短问题名

**现象**

用户能看到或系统报出的完整现象。

**原因**

已经确认的技术原因。未确认时写“待确认”，不要猜成事实。

**处理**

按顺序列出可重复执行的解决步骤。

**验证**

如何确认问题已经解决。

**预防**

以后修改或部署时需要保留的约束。
```

## 二、快速定位

| 现象 | 首先检查 | 常见原因 |
|---|---|---|
| 页面显示 Whitelabel 404 | `templates/error.html` 是否打包、请求是否使用浏览器 HTML | 自定义错误模板缺失 |
| 导入视频一直转圈 | `data/logs/app.out.log`、Python worker 路径、OCR 模型 | 包内 Python 或依赖不可用 |
| 身份卡识别后很晚才阻断 | 是否还在完整抽帧后才判断身份 | 开头身份预检未执行或失效 |
| F002 有时显示 g、有时显示 mg | 原屏识别单位与 `data grams` 换算 | 这是正常显示口径，判定统一按 g |
| 便携包在中文目录无法启动 MySQL | `data/logs/mysql-error.log`、ASCII 兼容目录是否存在 | MySQL 8 不直接支持中文 `basedir/datadir` |
| Vosk 报 `Failed to create a model` | 模型路径是否通过 ASCII 兼容目录传入 | 中文物理路径不能直接交给 Vosk |
| 安装包能启动但没有 OCR | 包内 `python\python.exe`、`scripts\local_ocr_worker.py` | Python 依赖或 worker 路径错误 |
| 备份时提示缺少 `PROCESS` 权限 | `backup-db.ps1` 是否带 `--no-tablespaces` | 应用数据库账号不应具有高权限 |
| 登录页重新出现演示账号 | `login.html` 是否含 `.demo-hint` | 改版或回退时重新引入 |
| 核对页视频区域空白、只有播放器 | 原视频编码是否为 HEVC/H.265，目录中是否生成 `_playback.mp4` | 浏览器不支持 HEVC，或静态目录映射错误 |
| 点击“停止系统”后 Java/MySQL 又被拉起 | `supervisor.pid` 对应的守护进程是否已退出 | 停止脚本只杀了应用，没有先停守护进程 |
| 客户电脑不允许关闭杀毒软件 | 是否必须让每台电脑运行 Java、MySQL 和 Python | 便携进程被反复拦截；优先改为集中主机部署 |
| 交付目录或安装包行为与源码不一致 | 两棵源码树是否同步；`release/tpjy-1.0.0.jar` 是否在修复后重建 | 只改了一棵树，或修复后未重新打包 |

## 三、变更记录

### CHG-20261207-01 移除登录页演示账号提示

| 项目 | 内容 |
|---|---|
| 日期 | 2026-12-07 |
| 提出人 | 用户 |
| 原始要求 | 登录界面不要显示 `admin / liyi / lier / qiyi` 和统一密码等演示账号信息 |
| AI 实施 | 删除登录页演示账号提示块和对应 `.demo-hint` 样式；数据库账号和种子数据保持不变 |
| 影响文件 | `code/src/main/resources/templates/login.html`、`code/src/main/resources/static/css/app.css` |
| 验证 | 源码运行环境：`/login` 返回 HTTP 200，页面 HTML 不含 `demo-hint`、`演示账号` 或 `admin / liyi`。2026-12-08 复核发现仓库内 jar 未随修复重建，jar 内模板仍含 `demo-hint`（见 KB-20261207-01） |
| 发布物 | 需在修复后重新打包 jar；现有 V1.0-RC2 ZIP 需复核包内 `login.html` |
| Git 状态 | 已提交 a791220（2026-12-07）；发布物未同步 |
| 状态 | 源码已完成；发布物待重新打包 |

### CHG-20261207-02 生成全内置免安装版

| 项目 | 内容 |
|---|---|
| 日期 | 2026-12-07 |
| 提出人 | 用户 |
| 原始要求 | 不希望客户另行安装 JDK 17、Python 3 和 MySQL，要求制作解压即用的安装包 |
| AI 实施 | 加入精简 JRE 17、Python 3.11 嵌入式运行时、RapidOCR/ONNX Runtime/OpenCV/Vosk、MySQL 8.0.44、ffmpeg、Vosk 中文模型和 VC++ 运行库；启动脚本改为只调用包内运行时 |
| 影响文件 | `release/build-portable-mysql-package.ps1`、`release/portable-mysql-template/`、`portable-common.ps1`、便携版说明 |
| 验证 | 将 ZIP 解压到中文路径；清空 Java/Python PATH 并移除 `JAVA_HOME` 后启动；登录页 HTTP 200；应用进程使用包内 `runtime\jre\bin\java.exe`；RapidOCR 初始化成功；Vosk 中文模型加载成功；MySQL 监听 `127.0.0.1:3307` |
| 发布物 | `E:\天平校验系统交付\天平校验系统_全内置免安装版_V1.0-RC2.zip`，476,674,835 字节，SHA256 `2CA7F53E8C09E17A55D8BB031B68F68711D4732718E2C1EEA2622E93C3F30562`（2026-12-08 复核时本机无法访问该路径，分发前需重新确认存在性与 SHA256） |
| Git 状态 | 已提交 eec699d（2026-12-07）；ZIP 位于仓库外 |
| 状态 | 已完成，等待用户实际导入视频验收；包内 `login.html` 待复核（见 CHG-20261207-01） |

### CHG-20261207-03 建立 AI 开发记忆和故障知识库

| 项目 | 内容 |
|---|---|
| 日期 | 2026-12-07 |
| 提出人 | 用户 |
| 原始要求 | 跨对话记录每次更新，并形成问题解决手册，降低 AI 遗忘和重复排查 |
| AI 实施 | 新建本手册和仓库根目录 `AGENTS.md`，规定以后修改前先读、修改后追加记录 |
| 影响文件 | `AGENTS.md`、`天平校验视频分析项目/AI开发变更与问题解决手册.md` |
| 验证 | 文件位于项目根目录；包含变更模板、问题模板、当前更新和已遇到问题 |
| Git 状态 | 已提交 eec699d（2026-12-07） |
| 状态 | 已完成 |

### CHG-20261208-01 文档审计修正与状态回填

| 项目 | 内容 |
|---|---|
| 日期 | 2026-12-08 |
| 提出人 | 用户 |
| 原始要求 | 对 AI 维护文档挑刺，并按审计结论修正（每个方案经用户确认） |
| AI 实施 | 回填历史提交号；记录交付物与双源码树审计结论；更新第五节工作区状态；补充 KB-01 的 jar/双树检查；统一稳定判定口径 |
| 影响文件 | 本手册、`AGENTS.md`、`release/portable-mysql-template/README-便携MySQL版.md` |
| 验证 | `git log --oneline -5` 与第五节一致；jar 检查命令能复现 `demo-hint` 残留 |
| 发布物 | 无 |
| Git 状态 | 已提交 fcd0f80（2026-12-09 合并远端前） |
| 状态 | 已完成 |

### CHG-20261208-02 交付目录源码副本同步登录页修复

| 项目 | 内容 |
|---|---|
| 日期 | 2026-12-08 |
| 提出人 | 用户 |
| 原始要求 | 把 `code/` 中的登录页修复复制到交付目录副本 |
| AI 实施 | 将 `login.html`、`app.css` 从 `code/src` 同步到交付目录 `src`，删除 `.demo-hint` 块与样式；其余 3 个仅有换行符差异的模板未动 |
| 影响文件 | `天平校验视频分析项目/项目管理第1组/软件项目/软件代码及配置环境/src/main/resources/templates/login.html`、`.../static/css/app.css` |
| 验证 | 副本中 `grep demo-hint` 无结果；`diff -rq` 两棵树不再报告这两个文件，剩余差异仅为 3 个模板的换行符 |
| 发布物 | 后续 RC4 JAR 已重新构建 |
| Git 状态 | 已提交 fcd0f80 |
| 状态 | 已完成 |

### CHG-20261208-03 修复便携版后台服务被终端回收

| 项目 | 内容 |
|---|---|
| 日期 | 2026-12-08 |
| 提出人 | 用户 |
| 原始要求 | 双击启动后命令窗口自动关闭，随后浏览器提示 localhost 拒绝连接；服务必须继续运行 |
| AI 实施 | 启动批处理改为拉起独立 PowerShell 守护进程；守护进程保持 Java/MySQL 运行，应用意外退出时自动重启；停止脚本增加停止标记，避免被守护进程重新拉起 |
| 影响文件 | `release/portable-mysql-template/启动系统.bat`、`start-portable.ps1`、`stop-portable.ps1`、`portable-common.ps1`、便携版说明 |
| 验证 | 批处理窗口关闭后 HTTP 200；强制结束 Java 后守护进程约 3 秒拉起新进程并恢复 HTTP 200；停止脚本可同时结束守护进程和 MySQL，未发生误重启 |
| 发布物 | `E:\天平校验系统交付\天平校验系统_全内置免安装版_V1.0-RC3.zip`，SHA256 `4361CC0F9D58A6A54EADCC781C5515E2B12100F792B0B8FA9122344BA3C6CC29` |
| Git 状态 | 已提交 51027f1（2026-12-08） |
| 状态 | 已被 RC4 取代 |

### CHG-20261208-04 修复核对页视频回放并补充受限网络部署方案

| 项目 | 内容 |
|---|---|
| 日期 | 2026-12-08 |
| 提出人 | 用户 |
| 原始要求 | 核对页能够看到校验视频；客户电脑如果无法关闭杀毒软件，也要有可交付的替代部署方式 |
| AI 实施 | 修正 `/upload/video/**` 静态目录映射；上传后后台将 HEVC/H.265 等浏览器不兼容的视频生成 H.264 回放副本；核对页、结果页和复核详情页统一使用回放副本；视频到期时同步清理副本；停止脚本先显式关闭守护进程，避免服务被自动拉起；局域网文档补充集中主机、签名安装包和 Docker/Linux 三种受限环境方案 |
| 影响文件 | `WebConfig.java`、`VideoPlaybackService.java`、`CheckerController.java`、`RecordController.java`、`ReviewConfirmController.java`、`VideoRetentionService.java`、便携版启停脚本、局域网部署说明、便携版说明 |
| 验证 | `mvn -s mvn-settings.xml test` 共 100 项，99 通过、1 项按配置跳过、0 失败；405 MB HEVC 测试视频约 25.9 秒生成 37.9 MB H.264 + AAC 回放副本；回放地址 Range 请求返回 HTTP 206；停止后 8080/3307 均关闭且守护进程数量为 0，重新启动后 HTTP 200 且只有 1 个守护进程 |
| 发布物 | `E:\天平校验系统交付\天平校验系统_全内置免安装版_V1.0-RC4.zip`，476,695,958 字节，SHA256 `348797300D4BB00C477EB538C51B4A54B8FF7B020689B1FFD59E9E73C25E6D74` |
| Git 状态 | 已提交 51027f1（2026-12-08） |
| 状态 | 已完成，等待用户实机导入验收 |

### CHG-20261209-01 补充局域网客户端访问操作说明

| 项目 | 内容 |
|---|---|
| 日期 | 2026-12-09 |
| 提出人 | 用户 |
| 原始要求 | 在使用文档中详细说明客户端如何通过主机 `ipconfig` 得到的局域网地址进入网页 |
| AI 实施 | 新增主机启动、`ipconfig` 识别正确 IPv4、客户端网址格式、防火墙放行、IP 变化和常见连接故障说明；强调客户端不能使用 `localhost`，数据库端口 3307 不应向客户端开放 |
| 影响文件 | `code/docs/使用说明.md`、`code/docs/局域网部署说明.md`、管理文档与安装包内的同步副本 |
| 验证 | 文档示例覆盖 `http://192.168.1.25:8080/login`、多网卡识别、同网段、访客 Wi-Fi、客户端隔离、防火墙和 IP 变化场景 |
| 发布物 | `E:\天平校验系统交付\天平校验系统_全内置免安装版_V1.0-RC4.zip`，SHA256 `348797300D4BB00C477EB538C51B4A54B8FF7B020689B1FFD59E9E73C25E6D74` |
| Git 状态 | 已提交 74b8f12（2026-12-09） |
| 状态 | 已完成 |

## 四、问题解决知识库

### KB-20261207-01 登录页仍然显示演示账号

**现象**

登录页下方显示 `admin / liyi / lier / qiyi` 和密码 `123456`。源码 `code/` 已修复时，交付目录副本或已构建的 jar 中仍可能出现。

**原因**

`login.html` 中存在 `.demo-hint` 块，`app.css` 中保留了对应样式。仓库有两棵源码树（`code/src` 与 `项目管理第1组/.../软件代码及配置环境/src`），只改一棵时另一棵仍是旧内容；修复后未重新 `mvn package` 时，运行和发布的是旧 jar。

**处理**

1. 检查两棵源码树：

   ```bash
   diff -rq "天平校验视频分析项目/code/src" "天平校验视频分析项目/项目管理第1组/软件项目/软件代码及配置环境/src"
   ```

2. 搜索并删除包含“演示账号”的提示块，同步到另一棵树。
3. 检查 `app.css` 中是否还有 `.demo-hint`，一并删除。
4. 重新构建 JAR：`mvn -s mvn-settings.xml clean package`。
5. 检查包内模板（应无输出）：

   ```bash
   unzip -p "天平校验视频分析项目/code/target/tpjy-1.0.0.jar" BOOT-INF/classes/templates/login.html | grep demo-hint
   ```

6. 将新 jar 复制到 `release/`，更新 `SHA256SUMS.txt`。
7. 如分发便携包，重新打包并复核包内 `login.html`。
8. 登录页可以继续使用这些账号，演示数据不需要删除。

**验证**

打开 `/login`，页面源码中不应出现：

```text
demo-hint
演示账号
admin / liyi
```

上述 `unzip -p ... | grep` 命令应无输出。

**预防**

任何登录页改版完成后都要同时检查源码、另一棵源码树和 jar 包内容，不能只确认页面能打开。

### KB-20261207-02 MySQL 8 在中文目录下无法初始化

**现象**

便携包解压在含中文的目录时，MySQL 报类似：

```text
Can't get stat of '...\data\temp' (OS errno 2 - No such file or directory)
The designated data directory ... is unusable
```

目录实际上存在，或者初始化过程中出现 InnoDB 断言。

**原因**

当前 MySQL 8.0.44 Windows 版本不能可靠处理包含中文的 `basedir`、`datadir` 和 `tmpdir`。

**处理**

保留 `portable-common.ps1` 的自动 ASCII 兼容映射逻辑：

1. 根据真实包路径计算 SHA256 短标识。
2. 在 `C:\Users\Public\TPJY-Portable-Runtime\<hash>` 创建目录联接。
3. 联接指向用户实际解压的包目录。
4. MySQL、Java、Python 和 Vosk 都通过该 ASCII 路径运行。
5. 真实数据和程序仍保存在便携包目录内。

**验证**

在中文路径下首次启动，MySQL 能完成初始化并监听 `127.0.0.1:3307`。

**预防**

不要删除、改写或绕过 `Initialize-PortablePackageRoot`。不要改成直接把中文路径写入 `my.ini`。

### KB-20261207-03 Vosk 在中文物理路径下加载失败

**现象**

模型目录和文件都存在，但 Vosk 报：

```text
Folder '...\vosk-model-small-cn-0.22' does not contain model files
Failed to create a model
```

**原因**

Vosk 原生组件不能正确处理当前中文物理路径。文件完整并不代表路径可用。

**处理**

1. 确认启动脚本传入的模型路径来自 ASCII 兼容映射，不是中文物理路径。
2. 便携包运行时确认 `$script:PackageRoot` 为 `C:\Users\Public\TPJY-Portable-Runtime\<hash>`。
3. 用包内 Python 通过该路径加载模型进行验证。

**验证**

```powershell
& "C:\Users\Public\TPJY-Portable-Runtime\<hash>\python\python.exe" -c "import vosk; vosk.Model(r'C:\Users\Public\TPJY-Portable-Runtime\<hash>\models\vosk-model-small-cn-0.22'); print('VOSK_MODEL_OK')"
```

输出 `VOSK_MODEL_OK`。

**预防**

不要用中文物理路径直接测试或调用 Vosk；开发源码环境如果能运行，不代表便携包移动后也能运行。

### KB-20261207-04 现有 Python 虚拟环境不能直接复制分发

**现象**

开发机上的 `.ocr-venv` 能运行，但复制到其他电脑后可能出现 `numpy` 不在虚拟环境、基础 Python 路径不存在或依赖版本不同。

**原因**

原虚拟环境使用 `--system-site-packages`，部分依赖实际来自系统 Python。虚拟环境还记录了创建机器的 Python 路径，不是真正独立的运行时。

**处理**

便携包改用官方 Python 3.11.9 embeddable：

1. 解压官方 embeddable ZIP。
2. 修改 `python311._pth`，加入 `Lib\site-packages` 和 `import site`。
3. 把固定版本依赖安装到 `python\Lib\site-packages`。
4. 启动脚本只调用 `python\python.exe`。
5. 不要把 `.ocr-venv` 当作最终交付运行时。

**验证**

用包内 Python 执行：

```powershell
.\python\python.exe -c "import numpy,cv2,rapidocr_onnxruntime,onnxruntime,vosk; print('OK')"
```

还应能初始化 RapidOCR。

**预防**

升级或重装 Python 依赖后，必须重新验证包内 Python 是否能独立导入全部模块。

### KB-20261207-05 Java 构建脚本把 `java -version` 误判为失败

**现象**

构建脚本设置了 `$ErrorActionPreference = "Stop"` 后，执行 `java -version` 在检查 `$LASTEXITCODE` 之前直接终止。PowerShell 显示 `NativeCommandError`，但 Java 实际正常。

**原因**

Java 把版本信息写入标准错误，Windows PowerShell 会把它包装成 NativeCommandError。

**处理**

在读取版本时临时切换：

```powershell
$previousErrorAction = $ErrorActionPreference
$ErrorActionPreference = "Continue"
& $javaExe -version 2>&1 | Out-Null
$javaExitCode = $LASTEXITCODE
$ErrorActionPreference = $previousErrorAction
```

然后根据 `$javaExitCode` 判断。

**验证**

构建脚本能继续进入复制和压缩阶段，并且内置 JRE 实际可以启动应用。

**预防**

在 PowerShell 中调用会写 stderr 的命令行工具时，不要只依赖 `$ErrorActionPreference = "Stop"`。

### KB-20261207-06 便携 MySQL 首次初始化传入空 root 密码报参数绑定错误

**现象**

初始化完成后报：

```text
无法将参数绑定到参数“RootPassword”，因为该参数为空字符串
```

**原因**

`Start-PortableMySql` 的 `$RootPassword` 声明为 Mandatory，但没有允许空字符串。MySQL 初始化后、设置正式密码前恰好需要使用空密码连接。

**处理**

参数声明增加：

```powershell
[Parameter(Mandatory = $true)][AllowEmptyString()][string]$RootPassword
```

**验证**

全新数据目录能完成 MySQL 初始化、设置随机密码并启动应用。

**预防**

所有可能合法接收空值的 PowerShell 参数都必须显式加 `AllowEmptyString()`。

### KB-20261207-07 `mysqldump` 提示缺少 PROCESS 权限

**现象**

备份文件生成成功，但输出：

```text
Access denied; you need (at least one of) the PROCESS privilege(s)
```

**原因**

应用账号只拥有业务库权限，没有全局 `PROCESS` 权限。MySQL 8 默认尝试导出 tablespace 信息。

**处理**

`mysqldump` 增加：

```text
--no-tablespaces
```

不要为了备份给应用账号增加不必要的全局权限。

**验证**

执行 `备份数据库.bat`，应正常生成 `.sql` 和 `.sql.sha256.txt`，且不再出现 PROCESS 权限错误。

**预防**

业务账号遵循最小权限。部署后的备份脚本必须用应用账号实际跑一次。

### KB-20261207-08 嵌入 Python 直接运行测试时找不到同目录模块

**现象**

```text
ModuleNotFoundError: No module named 'local_ocr_worker'
```

**原因**

Python embeddable 的 `_pth` 隔离模式不会按普通 Python 的规则把测试脚本所在目录自动加入 `sys.path`。实际 OCR worker 不依赖该自动路径，所以系统识别本身不一定有问题。

**处理**

运行测试时显式加入脚本目录，不要依赖 `PYTHONPATH`，因为 `_pth` 隔离模式会忽略这类环境变量：

```powershell
.\python\python.exe -c "import sys,runpy; sys.path.insert(0,r'C:\path\to\scripts'); runpy.run_path(r'C:\path\to\scripts\test_local_ocr_worker.py', run_name='__main__')"
```

也可以在自写测试启动器中先执行 `sys.path.insert(0, script_dir)` 再运行 `unittest`。

**验证**

当前 6 项 OCR worker 逻辑测试全部通过。

**预防**

区分“包内 worker 运行路径错误”和“只有测试启动方式不兼容”。排查时先确认实际 worker 能否被 Java 启动。

### KB-20261207-09 导入识别一直转圈或九次示值没有自动填入

**现象**

点击导入识别后页面长时间转圈，或 OCR 提示已运行但没有自动预填九次读数。

**原因**

可能原因包括：Python 路径错误、RapidOCR 依赖未安装、worker 脚本缺失、视频没有稳定示值、屏幕配置不匹配、OCR 超时。真实源码环境和 H2 自动化测试不能替代包内运行时检查。

**处理**

1. 查看 `data/logs/app.out.log` 和 `app.err.log`。
2. 用包内 Python 验证依赖：

   ```powershell
   .\python\python.exe -c "import numpy,cv2,rapidocr_onnxruntime,onnxruntime,vosk"
   ```

3. 确认 `scripts\local_ocr_worker.py` 存在。
4. 确认应用启动参数中的 `--app.ocr-python-path` 指向包内 Python。
5. 检查视频屏幕是否清晰、稳定时长是否达到该天平屏幕配置的 `stableSeconds`（默认 2 秒），且连续采样点不少于 3 个（见 `screen_profile` 配置与识别日志）。
6. 检查天平绑定的屏幕配置和期望小数位。

**验证**

用一段已知能识别 9/9 的视频重新导入，核对九次读数、来源和置信度。

**预防**

每次重新打包后至少验证：RapidOCR 初始化、Vosk 模型加载、登录页 HTTP 200 和一次真实视频识别。

### KB-20261207-10 OCR 置信度高但读数被放进错误砝码组

**现象**

200 g 被填进 L2，或 20 g 被填进 L3，但 OCR 置信度仍超过 90%。

**原因**

字符识别置信度只说明“字符像什么”，不代表读数值属于正确砝码组。

**处理**

1. 保留每次读数的识别来源和置信度。
2. 用对应砝码标称值做语义偏差检查。
3. 偏差超过标称值约 1% 时显示“疑似串组或 OCR 识别错误”。
4. 不能仅靠提高 OCR 阈值解决，否则只会让真实低分读数被丢弃。

**验证**

人为构造 L2 读到 200 g、L3 读到 20 g 的情况，页面必须出现明显提示，不能只显示高分置信度。

**预防**

以后增加新屏幕型号时，同时测试字符识别和标称值语义校验。

### KB-20261208-01 双击启动后 Java 和 MySQL 一起消失

**现象**

安装包启动成功后可以打开登录页，但导入视频一段时间后浏览器提示 `localhost 拒绝连接`。`app.pid` 和 `mysql.pid` 仍存在，但对应进程都已退出。

**原因**

Java 和 MySQL 由启动脚本作为子进程创建。部分 Windows 终端、安全策略或会话管理会在启动批处理结束后回收整个进程树，导致服务一起退出。日志中没有 Java 异常，MySQL 也没有正常关闭记录。

**处理**

1. 不要只在前台 PowerShell 中启动后立即退出。
2. 使用 `启动系统.bat` 启动独立 PowerShell 守护进程。
3. 守护进程持续检查 Java 和 MySQL，发现意外退出时自动重启。
4. 正常停止必须使用 `停止系统.bat`，它会写入停止标记，避免守护进程再次拉起服务。
5. 不要把 Java/MySQL 重新改成直接挂在前台批处理下。

**验证**

双击启动后关闭命令窗口，登录页仍返回 HTTP 200；强制结束 Java 后约 3 秒自动恢复；运行停止脚本后 8080、3307 均关闭且守护进程退出。

**预防**

便携包每次改动启动器后，都要验证“启动、关闭窗口、杀死应用后恢复、正常停止”四条路径。

### KB-20261208-02 核对页能进入但视频区域空白

**现象**

视频上传、OCR 和身份校验都已经完成，核对页也能打开，但视频播放器没有画面；部分电脑会一直显示加载状态。

**原因**

测试视频为 HEVC/H.265、1920×1080 编码。Windows 浏览器不一定内置 HEVC 解码能力，即使文件存在也无法播放。同时旧配置把 `/upload/**` 映射到程序根目录的 `upload`，而便携版实际视频位于 `data/upload/video`，浏览器请求会落到空目录。

**处理**

1. 原视频继续保留，用于 OCR、审计和归档。
2. 上传后在后台生成 `<原名>_playback.mp4`，编码为 H.264，音频为 AAC。
3. 核对页、结果页和复核详情页优先使用 `_playback.mp4`。
4. `/upload/video/**`、`/upload/frame/**`、`/upload/curve/**` 分别映射到实际数据目录。
5. 视频保留期到期时，原视频和回放副本一起清理。

**验证**

使用 405 MB HEVC 视频生成 37.9 MB 回放副本，ffmpeg 显示视频为 H.264、音频为 AAC；带登录 Cookie 的 Range 请求返回 HTTP 206。

**预防**

以后验收视频时不仅检查“识别是否成功”，还要检查浏览器能否播放，并至少覆盖一个 HEVC/H.265 样本。

### KB-20261208-03 点击停止后服务又自动启动

**现象**

执行 `停止系统.bat` 后，8080 或 3307 短暂关闭，随后 Java/MySQL 又被拉起，看起来无法彻底关闭。

**原因**

旧停止脚本先结束 Java/MySQL，但守护进程可能还没看到停止标记。脚本很快删除标记后，守护进程会把服务当作异常退出并重新启动。

**处理**

停止顺序改为：写入停止标记、显式结束守护进程、结束 Java、结束 MySQL，最后清理标记和 PID 文件。

**验证**

停止后 8080、3307 均无监听，守护进程数量为 0；重新启动后登录页 HTTP 200，并且只有 1 个守护进程。

**预防**

任何带自动重启功能的部署，停止脚本都必须先停监督进程，再停被监督的业务进程。

### KB-20261208-04 客户电脑不能关闭杀毒软件

**现象**

便携包在部分客户电脑上启动后被安全软件结束，客户 IT 又不允许关闭实时防护，Java、MySQL、Python 可能随时被拦截。

**原因**

免安装包会在用户目录中释放并运行 `java.exe`、`mysqld.exe`、`python.exe`、`ffmpeg.exe`，还可能使用 PowerShell 守护进程。这种运行方式比正式安装的签名桌面软件更容易触发企业安全策略。

**处理**

1. 首选集中部署：只在一台受控 Windows 主机或 Linux 服务器上运行完整系统，其他电脑仅用浏览器访问 `http://主机IP:8080/login`。
2. 若客户有 Docker 或 Linux 服务器，可把 Java、MySQL、Python、ffmpeg 封装到容器中运行。
3. 如果每台电脑都必须本地运行，应由客户 IT 对固定安装目录和程序做白名单，并使用签名的正式安装器或 Windows 服务。
4. 不应把“关闭所有杀毒软件和 Windows Defender”写成正式交付前提。
5. 不建议从 U 盘或共享盘直接运行便携包；这既不稳定，也不具备多用户并发能力。
6. 不再携带已被安全软件拦截过的 `launch-portable.vbs`；启动只使用 `启动系统.bat` 拉起隐藏 PowerShell 守护进程。

**验证**

集中部署时，客户端电脑只需浏览器，不出现 Java、MySQL、Python 进程；服务器上完成登录、视频识别、核对、复核和 PDF 导出。

**预防**

项目立项和部署前先确认客户是“单机运行”还是“局域网集中运行”。无法修改安全策略时，集中主机部署应作为默认方案。

## 五、当前已知工作区状态

截至 2026-12-09：

- 视频回放、HEVC/H.265 到 H.264 + AAC 的按需转码、静态目录映射和守护进程停止顺序已修复。
- `login.html` 与 `app.css` 已在 `code/src` 和交付目录源码树之间同步，旧 `.demo-hint` 不再存在。
- 当前 RC4：`E:\天平校验系统交付\天平校验系统_全内置免安装版_V1.0-RC4.zip`，476,695,958 字节，SHA256 `348797300D4BB00C477EB538C51B4A54B8FF7B020689B1FFD59E9E73C25E6D74`。
- 当前测试实例：`E:\TPJY\tpjy-v1.0`，登录页 `http://localhost:8080/login`。
- 客户端 `ipconfig`、局域网 IP、防火墙和常见访问故障已写入使用说明与部署说明。
- 远端维护文档审计提交 `fcd0f80` 已与本地 RC4、客户端访问文档合并。
- 本地个人报告、历史交接 ZIP 和报告工具缓存属于非公开/生成文件，已通过 `.gitignore` 排除。

下一次继续修改前，先在仓库根目录运行：

```powershell
git status --short
git log --oneline -5
```

确认工作区与提交状态后，再决定在当前工作区继续或另建分支。
