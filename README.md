# XBing

**简体中文** | [English](README_EN.md)

XBing 是一个 Android 手机 AI 助手。用一句话说明目标，模型会拆分步骤，并按授权调用本机工具。

## 源码来源

XBing 不是从零开发的。代码来自 [Mangi-11/Eta](https://github.com/Mangi-11/Eta)，由 Eta 的项目作者及贡献者编写；小丙在 Eta 源码上做了修改，并维护这个版本。

- 原始代码的版权归 Eta 作者及贡献者所有。
- 本项目按 **GPL-3.0** 分发，许可证全文见 [LICENSE](LICENSE)。
- 修改说明见 [NOTICE](NOTICE)，第三方组件声明见 [docs/THIRD_PARTY_NOTICES.md](docs/THIRD_PARTY_NOTICES.md)。
- XBing 与 Eta 原作者及贡献者之间没有隶属或背书关系。

## 下载

- 最新版本：[GitHub Releases](https://github.com/Xiaobing-XBing/XBing/releases)
- 源代码：[Xiaobing-XBing/XBing](https://github.com/Xiaobing-XBing/XBing)

## 功能

- 连接 DeepSeek 等模型服务商，支持自定义服务商和模型。
- 通过工具执行本机操作；部分功能需要无障碍、终端环境或系统增强权限。
- 浏览器、终端、图片生成、语音输入与输出。
- Skills、MCP、子代理、角色和对话。
- 数据备份与恢复，软件内检查更新。

## 安装与更新

- 从 Releases 下载 APK 安装。
- 覆盖安装旧版本通常能保留旧数据，不要先卸载。
- 如果系统提示签名不一致，先在软件内备份，再卸载重装并恢复备份。
- 软件启动时和“关于”页面会检查新版本。

## 构建

需要 Android SDK 和 JDK 25，执行：

```bash
./gradlew :app:assembleRelease
```

公开仓库不包含发布签名密钥。官方 Release 由维护者使用自己的签名凭据构建；本地自行构建时，若未配置签名，生成的是未签名包。签名与发布流程见 [.github/RELEASING.md](.github/RELEASING.md)。

## 问题与反馈

请在 [GitHub Issues](https://github.com/Xiaobing-XBing/XBing/issues) 反馈。

## 许可

本项目采用 [GPL-3.0](LICENSE)。第三方组件的版权和许可证见 [docs/THIRD_PARTY_NOTICES.md](docs/THIRD_PARTY_NOTICES.md)。
