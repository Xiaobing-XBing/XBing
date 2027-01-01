# XBing 构建与发布

发布签名密钥只保存在 GitHub Actions Secrets 和可信的离线环境，仓库与 App 内不包含私钥。
APK 和更新清单使用同一把发布密钥；App 内置固定的官方签名证书并据此验证两者，
同时检查当前安装包的签名是否与该证书一致。

GitHub 账号、仓库写权限和 Actions Secrets 管理权限都属于发布信任边界，需要单独保护好。
不要把密钥、密码写入源码、提交、日志或聊天记录。

## 正式构建

正式构建使用 GitHub Actions 的手动工作流 `Build XBing`，不会自动运行或自动创建 Release。
构建前：

1. 递增 `app/build.gradle.kts` 的 `versionName`、`versionCode`；
2. 更新根目录的 `RELEASE_NOTES.md`，其内容会被签名进更新清单；
3. 确认 Actions Secrets 存在：`ETA_RELEASE_KEYSTORE_BASE64`、`ETA_RELEASE_STORE_PASSWORD`、
   `ETA_RELEASE_KEY_ALIAS`、`ETA_RELEASE_KEY_PASSWORD`；
4. 如 Actions 当前处于关闭状态，临时启用后手动运行 `Build XBing`，构建和取回产物后再关闭。

也可以在仓库根目录使用 CLI：

```bash
gh workflow run xiaobing-build.yml --ref main
gh run watch
```

工作流会：

- 使用 JDK 25 和 Android SDK 37.2 构建签名 APK；
- 用同一把发布密钥生成 `update-manifest.json` 和 `update-manifest.json.sig`；
- 核对清单中的签名证书与 APK 签名证书一致；
- 核对 APK 签名证书必须是固定的官方证书指纹；
- 上传名为 `xiaobing-release` 的 Actions Artifact，包含：
  APK、`update-manifest.json`、`update-manifest.json.sig`、`SHA256SUMS.txt`。

下载并核对产物：

```bash
gh run download <run-id> -n xiaobing-release -D release-assets
apksigner verify --print-certs release-assets/XBing-v<versionName>.apk
```

APK 应使用发布证书签名；清单内的 `signerSha256` 应与 `apksigner` 输出的证书 SHA-256 相同。

## 发布

从 Artifact 中取出四个文件，创建带 `v` 前缀的标签并发布：

```bash
git tag v<versionName>
git push origin v<versionName>
gh release create v<versionName> \
  release-assets/XBing-v<versionName>.apk \
  release-assets/SHA256SUMS.txt \
  release-assets/update-manifest.json \
  release-assets/update-manifest.json.sig \
  --title "XBing <versionName>" \
  --notes-file RELEASE_NOTES.md
```

发布前确认：

- 标签 `v<versionName>` 与清单中的 `versionName` 一致；
- versionCode 高于当前已发布版本；
- Release 同时包含 APK、清单、清单签名和 SHA256SUMS；
- 手机内更新会拒绝清单签名、APK 哈希、签名证书、包名或版本不匹配的包。

## 本地兜底构建

只有在可信离线环境需要本地构建时：

```bash
export ETA_RELEASE_STORE_FILE=<签名密钥路径>
export ETA_RELEASE_STORE_PASSWORD=<KeyStore 密码>
export ETA_RELEASE_KEY_ALIAS=xiaobing
export ETA_RELEASE_KEY_PASSWORD=<密钥密码>
./gradlew :app:assembleRelease
```

随后生成并签名清单：

```bash
java scripts/release/UpdateManifestTool.java \
  --apk app/build/outputs/apk/release/XBing-v<versionName>.apk \
  --version-name <versionName> \
  --version-code <versionCode> \
  --notes-file RELEASE_NOTES.md
```

密码只放在受保护的环境变量中，不写入仓库、命令历史或输出。本地构建产物和 Actions 产物使用相同的发布密钥。

## 校验说明

App 使用内置的官方签名证书验证更新清单，再读取清单中的版本、更新说明、APK SHA-256
和签名证书；下载后再次检查 APK 哈希、APK 签名证书、包名和版本。任一步失败都会删除临时文件
并且不提供安装入口。

启动时会检查当前安装包的签名证书。与官方证书不一致的安装包会提示用户从官方发布页重新安装。
这是对修改包的提醒，不是不可绕过的技术防线；公开源码仍允许别人构建并签名自己的修改版。
在系统层面，修改后的包无法覆盖安装官方版，因为签名不同。

第一个启用“清单签名 + APK 签名校验”的版本，仍由旧版更新器负责下载安装，
安装时由 Android 系统检查新包与当前包的签名是否一致。装好该版本后，后续更新才会使用完整校验。

这套机制用于保证软件内更新拿到的是官方签名包，不会加密 APK，也不能阻止别人修改公开源码后另做一个 App。
