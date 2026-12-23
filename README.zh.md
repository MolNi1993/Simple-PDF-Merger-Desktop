<p align="center">
  <img src="docs/icon.png" width="112" alt="Simple PDF Merger 应用图标">
</p>

<h1 align="center">Simple PDF Merger Desktop</h1>

<p align="center">
  <b>在 Windows 和 Linux 上合并 PDF 文件：自动排序、带书签、完全离线</b><br>
  选择文件夹或文件 · 根据文件名生成书签 · 后台处理 · 11 种界面语言
</p>

<p align="center">
  <a href="LICENSE"><img alt="许可证：Apache-2.0" src="https://img.shields.io/badge/License-Apache--2.0-blue"></a>
  <img alt="Windows 10 和 11（64 位）" src="https://img.shields.io/badge/Windows-10%20%7C%2011%20x64-0078D4">
  <img alt="Linux x86-64" src="https://img.shields.io/badge/Linux-x86--64-FCC624">
  <a href="../../releases/latest"><img alt="版本 5.0" src="https://img.shields.io/badge/Version-5.0-success"></a>
  <img alt="无需连接互联网" src="https://img.shields.io/badge/Internet-not%20required-lightgrey">
</p>

<p align="center">
  <a href="README.md">English</a> ·
  <a href="README.fr.md">Français</a> ·
  <a href="README.de.md">Deutsch</a> ·
  <a href="README.ru.md">Русский</a> ·
  <b>中文</b> ·
  <a href="README.hi.md">हिन्दी</a>
</p>

---

Simple PDF Merger 可将多个 PDF 文件合并为一个。文件按文件名的字母顺序排列，每个文件都可以在新文档中获得一个以原文件名命名的书签。所有处理都在您的电脑上完成：程序从不连接互联网。

这是 Android 应用 [Simple PDF Merger](../../../Simple-PDF-Merger) 的桌面版，功能和版本号相同。Windows 版和 Linux 版使用同一份源代码，因此行为一致。

**下载：** Windows 和 Linux 的文件位于[发布页面](../../releases/latest)。需要 Windows 10 或 11（64 位），或 64 位 Linux 发行版（x86-64，glibc 2.17 或更高版本）。

| | |
|---|---|
| <img src="docs/screenshots/zh/1-language.png" alt="首次启动时选择语言"> | <img src="docs/screenshots/zh/2-main.png" alt="主窗口"> |
| 首次启动时选择语言 | 主窗口 |
| <img src="docs/screenshots/zh/3-progress.png" alt="进度"> | <img src="docs/screenshots/zh/4-settings.png" alt="设置"> |
| 进度 | 设置 |

## 功能

- **文件夹或文件**：选择一个文件夹（含子文件夹）或单个 PDF，也可以把它们拖入窗口。之后选择的文件会添加到列表中，重复的文件会被跳过。
- 按文件名的**字母顺序**排列。
- **根据文件名生成书签**（默认开启）：保留字母和数字，删除特殊字符。关闭后，结果文件不含任何书签。
- 可自选**输出文件夹**，下次仍然有效；否则文件保存在“下载”文件夹中。
- 以百分比显示**进度**，并显示已用时间和预计剩余时间；在 Windows 上，任务栏按钮也会显示进度。
- **后台处理**：关闭窗口后，合并会在通知区域继续进行（如果桌面没有通知区域，则最小化窗口）。处理完成前电脑不会进入睡眠状态，完成后会发出通知。
- **大型任务**：工作数据保存在临时文件中，因此即使是数 GB 的 PDF 也只需要很少的内存。磁盘上不会留下不完整的结果。
- **11 种界面语言**：英语、德语、普通话（简体中文）、印地语、西班牙语、法语、阿拉伯语、孟加拉语、葡萄牙语、俄语和乌尔都语。阿拉伯语和乌尔都语从右向左显示。
- 会自动关闭的**调试日志**（见下文）。

## 安装

| 文件 | 适用于 |
|---|---|
| `Simple-PDF-Merger-Desktop-v5.0-Windows-Setup.exe` | Windows，仅为当前用户安装，无需管理员权限 |
| `Simple-PDF-Merger-Desktop-v5.0-Windows-portable.zip` | 免安装的 Windows 版：解压后运行 `Simple PDF Merger.exe`。设置保存在旁边的 `data` 文件夹中 |
| `Simple-PDF-Merger-Desktop-v5.0-Linux-x86_64.AppImage` | 所有 Linux 发行版 |
| `Simple-PDF-Merger-Desktop-v5.0-Linux-amd64.deb` | Debian、Ubuntu、Linux Mint 及其衍生版 |

**Windows：** 这些文件没有代码签名，因此首次启动时 SmartScreen 会显示警告（“更多信息”→“仍要运行”）。

**AppImage：** 将文件设为可执行并启动：

```sh
chmod +x Simple-PDF-Merger-Desktop-v5.0-Linux-x86_64.AppImage
./Simple-PDF-Merger-Desktop-v5.0-Linux-x86_64.AppImage
```

**Debian 软件包：** 安装后，程序会出现在应用程序菜单中：

```sh
sudo apt install ./Simple-PDF-Merger-Desktop-v5.0-Linux-amd64.deb
```

无需安装 Java，软件包已自带。如有需要，可用同一版本中的 `SHA256SUMS.txt` 校验下载的文件。首次启动时选择语言，之后可在**设置**中更改。

## 使用方法

1. 点击**选择文件夹**或**选择 PDF**，或将文件夹和 PDF 拖入窗口。
2. 如有需要，设置输出文件夹并开启或关闭书签。
3. 点击**立即合并 PDF**。处理期间可以关闭窗口并选择**在后台继续**。
4. 完成后点击**打开最近生成的 PDF**或**在文件夹中显示**。文件名为 `merged_<日期>_<时间>.pdf`。

需要密码才能打开的 PDF 必须先解锁。命令行中给出的文件和文件夹会添加到列表中。

## 调试日志

- 安装后的前 24 小时内开启，之后仅在每次启动后的设定时段内开启（默认 1 分钟，最长可设为始终）。
- 可通过 ⋮ 菜单或在设置中立即开启，此后会一直保持开启，直到您将其关闭。
- 在日志开启时开始的合并任务会一直记录到结束。
- 每次启动和每次合并各生成一个 UTF-8 文本文件，可在程序中查看和导出。超过 30 天的文件会自动删除，最多保留 100 个。
- 日志使用英语书写，以便各种语言的错误报告保持一致。

## 隐私

- 不连接互联网，没有广告、跟踪或账户。
- 日志包含文件名及其所在文件夹、步骤、时间、操作系统和错误，但绝不包含 PDF 内容，并且只保留在您的电脑上。分享日志前请先查看其内容。
- 设置和日志位于 `%APPDATA%\Simple-PDF-Merger`（Windows）或 `~/.config/simple-pdf-merger`（Linux），临时文件位于 `%LOCALAPPDATA%\Simple-PDF-Merger` 或 `~/.cache/simple-pdf-merger`。卸载程序时会保留设置。

## 从源代码构建

程序和测试需要 JDK 25 和 Maven 3.9：

```sh
mvn package
java --enable-native-access=ALL-UNNAMED -jar target/simple-pdf-merger.jar
```

`packaging/build-packages.sh` 可在 Linux 上构建两个系统的所有软件包，并放入 `target/release`。所需工具列在脚本开头。Windows 软件包也以这种方式生成，并已用 Wine 检查。

| 文件夹 | 内容 |
|---|---|
| `src/main/java` | 程序；PDF 处理位于 `Merger.java` |
| `src/test/java` | 自动测试以及绘制截图的工具 |
| `packaging` | Windows 启动器和安装程序、AppImage 和 Debian 软件包 |
| `tools` | 界面文本 |

## 翻译

所有界面文本都在 `tools/strings_data.py` 中。修改后运行 `python3 tools/gen_strings.py`，它会重新写入 `src/main/resources` 中的文本文件，并检查占位符是否一致。

## 许可证

Apache License 2.0，参见 [LICENSE](LICENSE) 和 [NOTICE](NOTICE)。程序使用 Apache PDFBox 和 FlatLaf（均为 Apache License 2.0）。软件包还包含 Java 运行环境（Eclipse Temurin，GPL 2 附带 Classpath 例外）。详情见 [THIRD-PARTY-NOTICES.txt](licenses/THIRD-PARTY-NOTICES.txt)。

---

<sub>本页面和程序的翻译是在 AI 协助下完成的。欢迎指正。</sub>
