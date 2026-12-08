# 天平校验视频分析系统 · 全内置免安装版

本包把应用、Java 17 运行时、Python 识别环境、MySQL 8.0、ffmpeg 和 Vosk 中文模型放在同一个目录中。目标电脑不需要安装 JDK、Python 或 MySQL，也不会使用或修改本机已有的数据库。

如果安装包解压路径包含中文，启动脚本会在 `C:\Users\Public\TPJY-Portable-Runtime` 建立一个只指向本包目录的 ASCII 兼容映射。这是 MySQL 8.0 在 Windows 下对中文安装路径的兼容处理，不会复制数据库，也不会改变数据仍保存在包内 `data` 目录这一事实。

## 一、运行要求

- Windows 10/11 64 位
- 建议解压到本机磁盘的可写目录，例如 `E:\TPJY-Portable`
- 不需要安装 Java、Python 或 MySQL，也不需要配置系统环境变量

## 二、首次运行

1. 将整个压缩包解压到固定目录。
2. 双击 `启动系统.bat`。
3. 首次运行会自动初始化 MySQL、生成随机数据库密码、创建数据表和演示数据。
4. 浏览器打开后使用账号登录，密码均为 `123456`：

   | 账号 | 角色 |
   |---|---|
   | `admin` | 管理员 |
   | `liyi` | 检验人员 JY001 |
   | `lier` | 检验人员 JY002 |
   | `qiyi` | 复核人员 JY003 |

首次初始化可能需要几十秒。后续启动不会重新初始化，已有数据会保留。

## 三、数据位置

| 目录 | 内容 |
|---|---|
| `data\mysql` | MySQL 全部业务数据，不能随意删除 |
| `data\upload` | 上传的视频和抽帧文件 |
| `data\config` | 自动生成的数据库连接信息 |
| `data\logs` | MySQL 与应用日志 |
| `backups` | 数据库备份文件 |

运行期间不要移动或重命名整个便携目录。需要移动时，先双击 `停止系统.bat`，移动完成后重新启动。

## 四、局域网共享

MySQL 只监听 `127.0.0.1:3307`，其他电脑不能直接连接数据库。其他电脑只通过浏览器访问：

```text
http://主机局域网IP:8080/login
```

全部客户端修改都会写入主机上的同一份便携 MySQL 数据库。主机需要保持开机，并允许 Windows 防火墙开放 TCP 8080。

## 五、停止和备份

- 停止：双击 `停止系统.bat`。必须先停止再关闭或移动主机，避免数据库文件异常。
- 备份：双击 `备份数据库.bat`，备份文件生成在 `backups`，同时生成 SHA256 校验文件。
- 备份采用 MySQL 逻辑备份，包含业务表数据；建议在重要演示或交付前执行。

## 六、内置识别环境

包内 `runtime\jre` 是 Java 17 运行环境，`python` 是已经安装 RapidOCR、ONNX Runtime、OpenCV 和 Vosk 的嵌入式 Python，并附带识别组件需要的 Microsoft Visual C++ 运行库。启动脚本会自动调用这些包内程序，不需要联网安装依赖。

## 七、常见问题

- 提示 3307 被占用：关闭其他占用该端口的程序。正常运行时不会占用系统已有的 3306。
- 提示 8080 被占用：可在 PowerShell 中执行 `.\scripts\start-portable.ps1 -Port 8090`。
- 数据库无法启动：先查看 `data\logs\mysql-error.log`，不要直接删除 `data\mysql`。
- 数据库密码丢失：从 `data\config` 的备份恢复 `db.env`；不要自行清空数据库目录。
- 忘记停止就关机：下次 MySQL 通常会执行恢复，但可能耗时；仍应尽量使用停止脚本。

## 八、第三方软件

包内 MySQL 为 MySQL Community Server 8.0.44，按 GPLv2 及包内 `mysql\LICENSE` 的条款分发。官方源码与许可信息：

- https://dev.mysql.com/downloads/mysql/
- https://dev.mysql.com/doc/relnotes/mysql/8.0/en/

ffmpeg、Python、RapidOCR、Vosk 等组件继续遵循各自许可证。Python 的许可证位于 `python\LICENSE.txt`，Java 运行时的许可文件位于 `runtime\jre\legal`。

## 九、相关故障记录

本包遇到的典型问题及处理步骤见项目根目录《AI开发变更与问题解决手册》：

- MySQL 在中文路径下初始化失败：KB-20261207-02
- Vosk 模型在中文路径下加载失败：KB-20261207-03
- 包内 Python 依赖与测试启动：KB-20261207-04、KB-20261207-08
- 导入识别一直转圈或示值未预填：KB-20261207-09
- 备份提示缺少 PROCESS 权限：KB-20261207-07
