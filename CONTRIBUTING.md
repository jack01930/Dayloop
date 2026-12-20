# Contributing · 贡献指南

English and Chinese are both welcome. 中英文均可。

1. **Issues** — Include Android and app versions, steps, expected and actual behavior. Remove personal notes, photos, account names and device identifiers before sharing.
2. **Changes** — Keep each PR focused. Update both language resources and include screenshots for UI changes. Keep private signing material, local paths, APKs and databases out of commits.
3. **Checks** — Follow the [build and test instructions](README.md#build-from-source). Explain any skipped checks. Schema changes need an explicit Room migration and an upgrade test.
4. **Review** — Wait for maintainer approval before merging or publishing. Do not publish vulnerabilities or secrets in public issues.

## 中文

1. 提交问题时写明 Android 和应用版本、复现步骤、实际表现和期望结果。请先遮挡个人备注、照片、账号和设备标识。
2. 每个 PR 聚焦一个改动。界面改动请更新中英文资源并附截图。不要提交签名、个人路径、APK 或数据库。
3. 按[说明](README.zh-CN.md)完成构建和测试，注明未验证的部分。改表需提供迁移方案和升级测试。
4. 合并和发布由维护者确认。请勿在公开 Issue 中披露漏洞细节或密钥。
