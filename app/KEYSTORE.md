正式签名密钥由 CI 首次构建时生成（见 .github/workflows/build.yml 的 Ensure keystore 步骤），
生成后通过 artifact 下载，提交到本目录，之后所有构建复用同一密钥，可直接覆盖升级。

口令固定为 yxroot2026，别名 yxroot。自用工具，不对外分发，口令不必保密；
若要分发，请改用 GitHub Secrets 注入 RS_KEYSTORE_* 四个变量。
