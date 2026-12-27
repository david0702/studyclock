### v1.14.0 更新内容

- 新增 **离线 WebView 资源包热更新底座（`WebBundleManager`）**，图鉴页率先迁入热更新架构：
  - 计时、闹钟、`TimerService`、防忘关通知、周历、清单、设置和云备份全部保留原生 Kotlin/Compose
  - 图鉴界面通过安全虚拟域 `https://codex.local/` 加载本地离线 HTML/CSS/SVG/JS（禁外网、防 zip-slip、`sha256` 校验、严格 CSP）
  - 独立拉取 GitHub prerelease 标签 `codex-bundle`（约 15 KB，不干扰 APK 的 `/releases/latest` 更新），支持直连 + 镜像回退、原子切换与 `markReady` 启动握手自动回滚（失败自动退回内置底包）
  - 设置页新增「图鉴热更新（免重装）」卡片，支持查看当前资源版本、手动检查热更新与一键「回退内置」
- 图鉴页升级为 **真 CSS `perspective()` + `preserve-3d` + `translateZ`** 多层实体 3D 浮雕展牌与 24 枚立体分层 SVG 纹章（配滚动隔离与物理弹簧回弹），后续改图鉴样式、动效、文案免重装 APK，秒级热更新生效
