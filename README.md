# 江理课程表 (8319Schedule)

江西理工大学课程表 Android 客户端，支持教务课表导入、培养方案、考试安排、成绩查询、桌面小部件、液态玻璃界面与本地缓存清理等功能。

## 构建

环境要求：

- JDK 21
- Android SDK 37
- Gradle Wrapper（仓库已包含）

常用命令：

```bash
# 标准小部件版本
./gradlew assembleStandardDebug

# 小米小部件版本
./gradlew assembleMiuiDebug
```

构建 release 时需要提供签名环境变量（不要把 keystore 或密码提交到仓库）：

```bash
KEYSTORE_PATH=/path/to/keystore.jks \
KEYSTORE_PASSWORD=... \
KEY_ALIAS=... \
KEY_PASSWORD=... \
./gradlew assembleStandardRelease assembleMiuiRelease
```

## 许可证与署名

本项目以 **GNU GPL v3.0**（`GPL-3.0-only`）发布，完整条款见 [LICENSE](LICENSE)。

- 原始仓库：https://github.com/feng114514-int/8319Schedule
- 衍生作品对外分发时，必须保留 [NOTICE](NOTICE) 中的版权与来源说明，并明确标注基于「江理课程表 (8319Schedule)」，附上原始仓库链接。
- 不得移除或遮挡上述署名信息。

欢迎通过 fork + Pull Request 参与开发。请勿在提交中包含 cookies、抓包数据、keystore、密码或其他个人敏感信息。
