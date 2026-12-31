# XBing

[简体中文](README.md) | **English**

XBing is an Android AI assistant. Give it a goal in one sentence, and the model breaks it into steps and uses on-device tools with your permission.

## Source

XBing is not written from scratch. It is based on [Mangi-11/Eta](https://github.com/Mangi-11/Eta), created by the Eta authors and contributors. Xiaobing (小丙) modified that source and maintains this version.

- Copyright in the original code remains with the Eta authors and contributors.
- This project is distributed under **GPL-3.0**. See [LICENSE](LICENSE).
- See [NOTICE](NOTICE) for changes, and [docs/THIRD_PARTY_NOTICES.md](docs/THIRD_PARTY_NOTICES.md) for third-party notices.
- XBing is not affiliated with or endorsed by the Eta authors or contributors.

## Download

- Latest release: [GitHub Releases](https://github.com/Xiaobing-XBing/XBing/releases)
- Source: [Xiaobing-XBing/XBing](https://github.com/Xiaobing-XBing/XBing)

## Features

- Connect to DeepSeek and other model providers, with custom providers and models.
- Use tools on the device; some features require accessibility, a terminal environment, or system enhancement permissions.
- Browser, terminal, image generation, and speech input/output.
- Skills, MCP, subagents, characters, and conversations.
- Data backup and restore, plus in-app update checks.

## Install and update

- Download the APK from Releases.
- Installing over an older version usually keeps your data; do not uninstall first.
- If Android reports a signature mismatch, back up in the app, uninstall, reinstall, then restore the backup.
- The app checks for updates on launch and on the About page.

## Build

Requires the Android SDK and JDK 25:

```bash
./gradlew :app:assembleRelease
```

The public repository does not contain the release signing key. Official releases are built by the maintainer with their own signing credentials. Local builds without signing configuration are unsigned. See [.github/RELEASING.md](.github/RELEASING.md) for the signing and release process.

## Issues

Please report issues on [GitHub Issues](https://github.com/Xiaobing-XBing/XBing/issues).

## License

This project is licensed under [GPL-3.0](LICENSE). See [docs/THIRD_PARTY_NOTICES.md](docs/THIRD_PARTY_NOTICES.md) for third-party copyrights and licenses.
