# new_jia 三项新增需求交付说明

本分支只处理新增需求，不修改 `main`。

## 已实现

### 1. 本地录制时间识别

- 使用 ffmpeg 读取视频开头音频，使用本地 Vosk 中文小模型识别普通话日期。
- 语音、文件名、屏幕/上传元数据按以下优先级合并：

  ```text
  人工确认 > 人声识别 > 视频文件名 > 视频元数据
  ```

- 支持 `VID_yyyyMMdd_HHmmss.mp4`，例如
  `VID_20261124_164748.mp4` 解析为 `2026-11-24 16:47:48`。
- 时间来源和原始语音文字写入数据库；核对页允许人工修正，修正前的值保留在
  `recording_time_original`。
- 复核详情和 PDF 显示最终录制时间、时间来源，以及有改动时的原识别时间。
- 模型在本机运行，音频和视频不上传互联网。

### 2. 内网多人访问

- Spring Boot 监听 `0.0.0.0:8080`。
- `scripts/start-lan.ps1` 显示本机访问地址和局域网访问地址。
- `scripts/stop-and-backup.ps1` 先备份 MySQL，再停止服务。
- 默认备份目录为 `C:\Users\当前用户\TPJY\backups`。
- 不需要专用服务器，共享主机保持开机即可。

### 3. 屏幕型号配置

- 新增屏幕配置及版本表 `screen_profile`。
- 同一配置键可发布新版本，旧版本保留生效时间。
- 可配置 ROI、预处理模式（通用/浅色/反色/彩色）、期望小数位数、g/mg 支持和稳定秒数。
- 天平主数据可绑定屏幕配置，三种样本已初始化：

  ```text
  F001 塞托里斯浅色 LCD
  F002 梅特勒彩色触摸屏
  F003 塞托里斯深色 LCD
  ```

- 识别时优先使用型号配置；型号配置失败自动回退通用 OCR，并在核对页、复核详情和 PDF 提示。
- 记录保存本次使用的配置标识、名称、版本以及是否发生回退。

## 运行前置条件

1. JDK 17、MySQL 8、ffmpeg 已安装。
2. `models/vosk-model-small-cn-0.22` 随项目复制，不能只复制 JAR。
3. 首次部署执行：

   ```powershell
   powershell -ExecutionPolicy Bypass -File .\scripts\setup-local-ocr.ps1
   powershell -ExecutionPolicy Bypass -File .\scripts\setup-local-speech.ps1
   ```

4. 构建：

   ```powershell
   mvn -s mvn-settings.xml -DskipTests package
   ```

5. 启动：

   ```powershell
   powershell -ExecutionPolicy Bypass -File .\scripts\start-lan.ps1 `
     -DbUser root -DbPassword "你的数据库密码"
   ```

## 本次验证

- Java 自动化测试：89 项，0 失败，0 错误，1 项按既有条件跳过。
- 三个新视频开头均能运行本地语音识别。
- 实拍样本对应关系为：

  ```text
  VID_20261124_164748.mp4  F001  塞托里斯浅色 LCD
  VID_20261124_162631.mp4  F002  梅特勒彩色触摸屏
  VID_20261124_163741.mp4  F003  塞托里斯深色 LCD
  ```

- 实测 `VID_20261124_162631.mp4`：最终录制时间为
  `2026-11-24 16:26:31`，来源为人声识别 + 文件名补全时间。
- 上传、提交、复核确认、复核详情和 PDF 导出已完成一次真实 MySQL 端到端验证。
- 5 台电脑同时登录、不同办公网络和跨 VLAN 仍需在实际客户网络验收。

## 已知提示

`VID_20261124_164748.mp4` 的开头人声被小模型识别为 11 月 25 日，与文件名
11 月 24 日冲突。系统采用文件名日期并显示冲突警告，要求检验人员确认；这比直接
静默采用错误的语音日期更安全。
