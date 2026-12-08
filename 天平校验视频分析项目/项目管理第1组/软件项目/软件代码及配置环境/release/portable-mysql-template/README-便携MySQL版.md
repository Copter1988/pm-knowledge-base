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
3. 启动器会在后台建立隐藏守护进程，命令窗口自动消失属于正常现象。守护进程会保持 Java 和 MySQL 运行，并在其中一个意外退出时尝试自动重启。
4. 首次运行会自动初始化 MySQL、生成随机数据库密码、创建数据表和演示数据。
5. 浏览器打开后使用账号登录，密码均为 `123456`：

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

## 五、客户电脑不能关闭杀毒软件时

便携包适合一台受控主机，不适合在每台客户电脑上各自运行一套。若客户禁止关闭实时防护，优先只在一台受 IT 管理的主机或服务器上运行完整包，其他电脑只打开浏览器：

```text
http://主机局域网IP:8080/login
```

这样客户电脑上不会运行 Java、MySQL、Python 和 ffmpeg，也不会启动后台守护进程，通常不会触发针对这些可执行文件的拦截。

如果必须每台电脑本地运行，应由客户 IT 对固定安装目录和程序做受控白名单，并使用正式安装器和签名程序。代码签名能减少误报；若客户仍不允许运行本地 Java、MySQL 或 Python，只能改用集中主机或 Linux/Docker 部署。

不应把“关闭全部杀毒软件和 Windows Defender”作为正式交付条件。详细方案见随包文件 `部署与安全软件说明.md`。

## 六、停止和备份

- 停止：双击 `停止系统.bat`。必须先停止再关闭或移动主机，避免数据库文件异常。
- 备份：双击 `备份数据库.bat`，备份文件生成在 `backups`，同时生成 SHA256 校验文件。
- 备份采用 MySQL 逻辑备份，包含业务表数据；建议在重要演示或交付前执行。

完整操作见随包 `使用说明.md`，故障处理见 `故障排查清单.md`。

## 七、内置识别环境

包内 `runtime\jre` 是 Java 17 运行环境，`python` 是已经安装 RapidOCR、ONNX Runtime、OpenCV 和 Vosk 的嵌入式 Python，并附带识别组件需要的 Microsoft Visual C++ 运行库。启动脚本会自动调用这些包内程序，不需要联网安装依赖。

## 八、常见问题

- 提示 3307 被占用：关闭其他占用该端口的程序。正常运行时不会占用系统已有的 3306。
- 提示 8080 被占用：可在 PowerShell 中执行 `.\scripts\start-portable.ps1 -Port 8090`。
- 数据库无法启动：先查看 `data\logs\mysql-error.log`，不要直接删除 `data\mysql`。
- 数据库密码丢失：从 `data\config` 的备份恢复 `db.env`；不要自行清空数据库目录。
- 忘记停止就关机：下次 MySQL 通常会执行恢复，但可能耗时；仍应尽量使用停止脚本。
- 核对页视频没有画面：系统会自动生成浏览器兼容的 H.264 预览；若长时间仍没有画面，查看 `data\logs\app.out.log` 中的回放转码错误。

## 九、第三方软件

包内 MySQL 为 MySQL Community Server 8.0.44，按 GPLv2 及包内 `mysql\LICENSE` 的条款分发。官方源码与许可信息：

- https://dev.mysql.com/downloads/mysql/
- https://dev.mysql.com/doc/relnotes/mysql/8.0/en/

ffmpeg、Python、RapidOCR、Vosk 等组件继续遵循各自许可证。Python 的许可证位于 `python\LICENSE.txt`，Java 运行时的许可文件位于 `runtime\jre\legal`。
