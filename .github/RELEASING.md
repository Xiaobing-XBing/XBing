# XBing 构建与发布

## 签名 Secrets

发布证书和密码**不得提交到 Git**。首次发布前，在仓库的
`Settings > Secrets and variables > Actions` 中添加：

- `ETA_RELEASE_KEYSTORE_BASE64`：发布证书的 Base64 文本
- `ETA_RELEASE_STORE_PASSWORD`：KeyStore 密码
- `ETA_RELEASE_KEY_ALIAS`：Key alias
- `ETA_RELEASE_KEY_PASSWORD`：Key 密码

可以用 GitHub CLI。密码类 Secret 不要直接写在命令参数中，运行命令后按提示输入：

```bash
base64 < /path/to/xiaobing-release.p12 | tr -d '\n' | gh secret set ETA_RELEASE_KEYSTORE_BASE64
gh secret set ETA_RELEASE_STORE_PASSWORD
gh secret set ETA_RELEASE_KEY_ALIAS
gh secret set ETA_RELEASE_KEY_PASSWORD
```

公开仓库不保存签名密钥文件；`Build XBing` 工作流只在手动运行时从这些 Secrets 取用签名。

## 构建

在仓库的 `Actions > Build XBing` 中手动运行，或在本地执行：

```bash
./gradlew :app:assembleRelease
```

正式构建需要设置 `ETA_RELEASE_STORE_FILE`、`ETA_RELEASE_STORE_PASSWORD`、
`ETA_RELEASE_KEY_ALIAS`、`ETA_RELEASE_KEY_PASSWORD`；不设置时会得到未签名包。

`Build XBing` 只上传 Actions Artifact，不会自动创建发布。维护者核对 APK 的版本、
包名和签名后，再手动创建 GitHub Release。

## 发布

创建带 `v` 前缀的标签并发布，例如版本名 `0.0.8` 使用标签 `v0.0.8`：

```bash
git tag v0.0.8
git push origin v0.0.8
gh release create v0.0.8 XBing-v0.0.8.apk \
  --title "XBing 0.0.8" \
  --notes-file RELEASE_NOTES.md
```

发布前请确认：

- APK 文件名为 `XBing-v<versionName>.apk`
- `versionCode` 高于此前已发布版本
- APK 使用与上一版相同的发布签名，确保旧版可覆盖升级
- Release 中包含 APK 和更新说明；源码与 `LICENSE` 保持公开
