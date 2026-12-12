# YX ROOT管理器 (RootSuite)

Android 本地 ROOT 环境管理工具。五页结构：主页 / 临时 / 永久 / 终端 / 设置。

## 技术栈

- Kotlin + Jetpack Compose (Material3)
- minSdk 33 (Android 13) / targetSdk 35 / compileSdk 35
- 仅 arm64-v8a

## 安全设计

- 所有功能只读优先，改动类操作二次确认
- 不写分区、不改 boot/vbmeta、不做永久 permissive
- SELinux 切换仅运行时生效，重启还原
- 不提供伪造设备标识、清除风控痕迹、隐藏 SU 的能力

## 构建

推送到 main 分支后 GitHub Actions 自动编译，产物在 Actions 的 Artifacts 中。

## 开发者

- 开发：一只凑亦安
- 团队：YX Studio
- 反馈：3393897867@qq.com
