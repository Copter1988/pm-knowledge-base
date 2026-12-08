# 天平校验视频分析系统 · 代码工程

课程项目（第 1 组）。当前分支已合并成员甲的 4 个编码模块：
视频导入与视觉识别、校验判定引擎、记录查询/曲线/PDF、留痕与审计。
技术栈：Spring Boot 2.7 + Thymeleaf + MyBatis-Plus + MySQL 8 + ZXing + ffmpeg + Flying Saucer + RapidOCR（本地文字卡与数字示值 OCR）+ Vosk（离线录制时间语音识别）。
界面：按 `D:/学习/软件项目管理/DESIGN.md`（PostHog 风格）实现的奶油画布设计系统；IBM Plex Sans / Noto Sans SC / Source Code Pro 字体已自托管，PDF 内置 Noto Sans SC，不依赖外部 CDN。

## 环境要求

- JDK 17（编译目标 Java 8）
- Maven 3.6+
- MySQL 8.0（本地或内网）
- ffmpeg（通过 `FFMPEG_PATH` 环境变量或自动发现，见 `application.yml`）
- Python 3（用于本地文字卡与数字示值 OCR；未安装时只能人工补录）
- Vosk 中文小模型（用于视频开头录制日期语音识别，模型位于 `models/`）

## 快速开始

1. **提供数据库账号密码**：设置环境变量 `TPJY_DB_USER`、`TPJY_DB_PASSWORD`（未设置时回退为 `root` / `123456`）。
2. **启动**（首次会自动建库 `tpjy` 并执行建表脚本、初始化演示数据）：

   ```bash
   mvn -s mvn-settings.xml spring-boot:run
   ```

3. **访问**：浏览器打开 `http://localhost:8080/login`

## 演示账号（密码均为 123456）

| 账号 | 姓名 | 角色 |
|---|---|---|
| admin | 管理员 | ADMIN |
| liyi | 李一 | CHECKER（检验人员） |
| lier | 李二 | CHECKER（检验人员） |
| qiyi | 齐一 | REVIEWER（复核确认人员） |

## 目录结构

```
code/
├── pom.xml
├── sql 已并入 src/main/resources/sql/schema.sql（启动自动执行）
└── src/main/
    ├── java/com/tpjy/
    │   ├── TpjyApplication.java       # 启动类（@MapperScan）
    │   ├── common/                    # Result / 异常 / 常量 / 登录态
    │   ├── config/                    # 拦截器 / 配置 / 数据初始化
    │   ├── entity/                    # 10 张实体（schema 共 10 张表，含 screen_profile）
    │   ├── mapper/                    # MyBatis-Plus Mapper
    │   ├── service/                   # 判定、识别、查询、曲线、PDF、审计
    │   │   ├── frame/                 # ffmpeg 抽帧
    │   │   ├── qr/                    # ZXing 二维码识别
    │   │   ├── ocr/                   # RapidOCR / 本地文字卡与示值识别
    │   │   ├── speech/                # Vosk 离线录制时间识别
    │   │   ├── audit/                 # 数据库/文件审计落地
    │   │   └── video/                 # 视频落盘、浏览器预览转码与 7 天保留
    │   ├── cli/                       # 无界面识别与演示视频入口
    │   └── controller/                # 登录、检验人员、复核人员、屏幕配置控制器
    └── resources/
        ├── application.yml
        ├── sql/schema.sql
        ├── fonts/                     # PDF 中文字体 NotoSansSC.ttf
        ├── static/css/app.css
        ├── static/fonts/              # 网页自托管字体（woff2）
        └── templates/                 # 登录、导入/核对、查询、曲线、屏幕配置、错误页、PDF 模板
```

## 关键约定（编码前先定稿，见《代码落地实施方案》）

- **二维码内容**：人员卡 `PERSON:姓名`、天平卡 `BALANCE:天平编号`
- **记录号**：`JY + yyyyMMdd + "-" + 天平编号 + "-" + 当日3位流水`
- **限度**：标称值 ± 0.05%，用 BigDecimal 实时计算，绝不引用写死值
- **OCR**：RapidOCR 在本机识别文字卡与天平屏显；仅连续稳定的非零示值会自动预填，识别不足时保留人工补录兜底

## 当前进度

- ✅ 迭代 0：可运行骨架（登录 + 权限拦截 + 建表 + 演示数据）
- ✅ 甲 1.3.2：视频上传/落盘、ffmpeg 抽帧、ZXing 二维码 + RapidOCR 文字身份卡识别、校验员实体卡与登录账号匹配、天平铭牌精度识别与数据库比对、自动查对、9 次稳定示值自动 OCR 预填、g/mg 原屏单位保留与换算、提示定位
- ✅ 甲 1.3.5：限度实时计算、9 次逐项判定、前置条件一票否决、1% 较大误差预填、单/双量程归组
- ✅ 甲 1.3.6：按天平/日期查询、L1/L2/L3 三张趋势图、复核记录记录表式 PDF 导出
- ✅ 甲 1.3.8：五类审计 + 登录日志、审计双落地、视频 7 天自动清理与删除留痕
- ✅ 乙 1.3.3 / 1.3.4：记录落库、改值留痕、提交、作废、复核确认、打回、批量确认
- ✅ 乙 1.3.1 / 1.3.7：账号维护、校验员卡号、天平/砝码盒/记录模板维护
- ✅ new_jia：离线语音录制时间、屏幕型号配置（含版本与回退）、模板字段去重、内网部署脚本
- ✅ 2026-11-29 界面：按 DESIGN.md 重做登录、工作台、核对/结果/复核/查询/主数据/屏幕配置页，新增自定义错误页
- ✅ 2026-11-29 收尾：统一 F001/F002 演示数据与三段视频；新增天平不一致阻断；查询列表补录制时间/屏幕配置；网页字体自托管；PDF 内置 Noto Sans SC
- ✅ 2026-12-05~06 识别与时间口径：日期冲突保护、身份卡快速预检；校验日期=本次导入时间、录制时间=视频拍摄时间；称重曲线可选全部已复核记录
- ✅ 2026-12-07 核对布局：核对并提交、校验结果核对、复核详情三页改为视频吸顶 + 读数并排；≤1024px 折叠单列
- ✅ 2026-12-08 RC4 视频回放：修正上传/静态资源目录映射；HEVC/H.265 自动生成 H.264 + AAC 预览；停止脚本先关闭守护进程
- ✅ 三视频系统测试：video1 身份提前阻断，video2/video3 走通记录→复核→查询/曲线/PDF
- 🟡 交付准备：部署演练与回滚、备份/恢复演练、汇报视频（客户版安装包已更新为 RC4）

`LocalCardOcrService` 调用本地 RapidOCR，同时识别文字身份卡和天平屏显；`OcrService` 仍保留为可替换扩展点。
识别链先对视频开头 25 秒做身份卡快速预检；校验员、天平编号或铭牌规格不一致时直接返回，不再抽取完整视频。
数字示值只有在连续至少 3 个采样点、跨度至少 2 秒且不跳动时才采用；待机零值、负值和过渡闪动会被排除，候选再按 `L1×3 → L2×3 → L3×3` 的称量顺序归组。
导入页的 9 个示值输入框通常留空；仅在明确覆盖或 OCR 缺失时人工补录。
演示账号默认绑定：`liyi/JY001`、`lier/JY002`、`qiyi/JY003`。视频中的校验员卡与当前登录账号不一致时触发 `CHECKER_MISMATCH`，在示值识别前立即阻断，并直接显示“视频检验员身份和登录身份不匹配，不予校验”。
天平铭牌可完整识别双量程时，优先采用铭牌精度并与数据库比对；铭牌不可读或不完整时自动回退数据库主数据。当前不再生成“位数不符”提示。
人工输入支持 `200.0008g` 或 `20000.8mg`：系统保留原屏数值/单位，换算为 g 后计算限度和判定。
PDF 按记录表格式显示每次测量时间；趋势图为 L1/L2/L3 三个独立面板，纵轴默认放大到标称值 ±0.2%。
HEVC/H.265 原视频继续用于识别和审计，核对页自动使用 `<原文件名>_playback.mp4` 的 H.264 预览；新上传视频在 OCR 期间后台生成，历史视频首次打开时补生成。
当前主数据统一为：F001 赛多利斯浅色屏 120g/41g、F002 梅特勒彩色屏 220g、F003 赛多利斯深色屏 220g。身份卡不一致时只扫描视频开头并提前阻断。

### 演示数据与视频对应（2026-11-29 统一）

| 天平 | 设备 / 量程 | 砝码 L1/L2/L3 | 屏幕配置 | 对应视频 |
|---|---|---|---|---|
| F001 | Sartorius 120 g/41 g（0.1/0.01 mg） | 100 / 20 / 2 g | 赛多利斯浅色 LCD | 164748（视频卡片仍为 F002，当前作为阻断负例） |
| F002 | METTLER TOLEDO 220 g / 0.1 mg | 200 / 50 / 10 g | 梅特勒彩色触摸屏 | 162631 |
| F003 | Sartorius 220 g / 0.1 mg | 200 / 50 / 10 g | 赛多利斯深色 LCD | 163741 |

- 启动时 `DataInitializer` 会按设备唯一号校正三台演示天平；若某台被误删，会尽量用原主键恢复，使历史记录重新关联。管理员维护的其它设备不会被覆盖。
- **所选天平必须与视频内天平卡一致**：不一致会生成 `BALANCE_MISMATCH`；开头身份卡预检发现后立即返回，不抽取完整视频，也不运行 9 次示值 OCR。
- 录制时间由人声/文件名/视频元数据依次推断；人声日期与文件名冲突时仍优先人声，但必须勾选“已确认采用人声识别日期”后才能提交；识别不到时显示提示但不阻断。
- 校验日期取本次视频导入时间；录制时间取视频实际拍摄时间，两者分别保存和展示；各次测量时间按录制时间加视频内时间点计算。
- 屏幕型号配置优先于通用 OCR；配置不适用时自动回退，并在自动提示中标记 `OCR_PROFILE_FALLBACK`。
- 核对页显示本次上传的原始文件名、录制时间与屏幕配置，便于核对日期来源和避免选错文件；记录查询/我的记录/复核查询新增“录制时间”“屏幕配置”列。
- 无权限/不存在的页面使用自定义错误页（404/500），不再显示 Spring Whitelabel 页面。

### 界面与字体（2026-11-29）

- 全局界面按 `D:/学习/软件项目管理/DESIGN.md` 重做：奶油画布、白色细线卡片、黄色单一主 CTA、手绘刺猬吉祥物。
- 网页字体自托管于 `static/fonts/`：IBM Plex Sans（latin）、Noto Sans SC（中文）、Source Code Pro（等宽）；`/fonts/**` 已在登录拦截器中放行，内网离线可用。
- PDF 中文字体内置 `src/main/resources/fonts/NotoSansSC.ttf`，`application.yml` 的 `pdf-font-path` 默认指向它，服务器无需安装字体。

首次使用文字卡 OCR：

```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\setup-local-ocr.ps1
```

OCR 依赖位于被 Git 忽略的 `.ocr-venv/`，模型和识别都在本机运行，不上传视频。

部署时安装录制时间语音识别（本地 Vosk，模型随项目复制）：

```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\setup-local-speech.ps1
```

时间来源合并优先使用人工确认、随后是人声识别、文件名、视频元数据。模型通常只
识别出年月日，具体时分从 `VID_yyyyMMdd_HHmmss.mp4` 文件名补全。人声日期与文件名
冲突时系统优先采用人声日期，但核对页必须勾选确认，后端也会拒绝未确认的提交；
记录详情和 PDF 均显示最终录制时间。

环境检查：

```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\check-environment.ps1 `
  -MavenCommand "C:\path\to\mvn.cmd"
```

## 自动化验证

```powershell
mvn -s mvn-settings.xml test
.\.ocr-venv\Scripts\python.exe .\scripts\test_local_ocr_worker.py
```

2026-11-02 验证结果：Java **78 tests, 0 failures, 0 errors**；本地 OCR 解析/校验 **5 tests, OK**。
2026-11-27 `new_jia` 新增需求验证结果：Java **89 tests, 0 failures, 0 errors**，1 项按既有条件跳过；真实 MySQL 已完成上传、语音时间、提交、复核和 PDF 导出验证。
2026-11-29 界面与收尾适配验证：Java **91 tests, 0 failures, 0 errors**；真实上传验证 F001/video2、F002/video3 均 9/9 预填，F002/video2 触发天平不一致阻断；PDF 中文字体渲染正常。
2026-12-06 QA-005 验收口径回归：Java **100 tests, 0 failures, 0 errors, 0 skipped**（设置 `FFMPEG_PATH`），本地 OCR **6 tests OK**；日期冲突强制确认与身份卡编号快速预检通过。实测 `164748` 显示原始文件名和 `2026-11-25 16:47:48`，校验员或天平卡不一致时在 16～27 秒内返回阻断。
2026-12-06 QA-006 时间口径与称重曲线回归：Java **100 tests, 0 failures, 0 errors, 0 skipped**；本地 OCR **6 tests OK**；校验日期=本次导入时间、录制时间=视频实际拍摄时间；称重曲线页可选择全部已复核记录。
2026-12-06 QA-007 运行包独立启动验证：`release/tpjy-1.0.0.jar` 以 `java -jar` 在 8091 端口启动，`/login` 返回 HTTP 200；包内 `ffmpeg.zip` 可由启动脚本自动解压。
2026-12-08 RC4 视频回放回归：Java **100 tests, 0 failures, 0 errors, 1 skipped**（默认测试配置未显式设置 ffmpeg）；本地 OCR **6 tests OK**；405 MB HEVC 视频生成 37.9 MB H.264 + AAC 预览，Range 请求返回 HTTP 206。
测试使用 H2 内存数据库启动完整 Spring 上下文，并实际调用上传接口、ffmpeg、QR 识别、查询、曲线和 PDF 下载；不依赖本机 MySQL 密码。

详细交接、接口边界和验收注意点见 `docs/甲模块交付说明.md`。
成员乙继续开发请先看 `docs/给乙的继续开发清单.md`。
乙模块审查与遗留项见 `docs/乙模块代码审查记录.md`。

执行期环境与风险基线：

- `../管理文档/配置管理/项目配置环境基线.md`
- `../管理文档/风险管理/执行期风险登记册与Top5应对计划（2026-11-02）.md`

数据库每日备份脚本：`scripts/backup-tpjy.ps1`（通过 `TPJY_DB_USER` / `TPJY_DB_PASSWORD` 提供凭据）。

## 打包部署

```bash
mvn -s mvn-settings.xml clean package
java -jar target/tpjy-1.0.0.jar
```

客户版全内置安装包使用：

```powershell
powershell -ExecutionPolicy Bypass -File `
  ".\项目管理第1组\软件项目\软件代码及配置环境\release\build-portable-mysql-package.ps1"
```

当前基线为 **V1.0-RC4**，全内置 ZIP SHA256：

```text
348797300D4BB00C477EB538C51B4A54B8FF7B020689B1FFD59E9E73C25E6D74
```
