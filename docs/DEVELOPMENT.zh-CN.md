# 开发指南

[English](DEVELOPMENT.md) · [玩家指南](../README.zh-CN.md)

## 本地构建与测试

安装 Java 21 开发工具包，在仓库根目录运行项目自带的 Gradle Wrapper。首次构建需要联网下载 Gradle、NeoForge 和 Minecraft 依赖，不需要另装 Gradle。

| 任务 | macOS 或 Linux | Windows PowerShell |
| --- | --- | --- |
| 构建模组文件 | `./gradlew build` | `.\gradlew.bat build` |
| 运行专用服务器测试 | `./gradlew runGameTestServer` | `.\gradlew.bat runGameTestServer` |
| 运行图形客户端自检 | `./gradlew runClientSmoke` | `.\gradlew.bat runClientSmoke` |
| 启动开发客户端 | `./gradlew runClient` | `.\gradlew.bat runClient` |

首个预览版的产物是 `build/libs/poisonousmushroom-0.0.1-preview.jar`，不包含测试模组和测试场地。专用服务器测试覆盖酿造、世界生成、伤害、方块破坏、环境效果和掉落物。客户端自检需要图形环境，会检查整屏镜像、隔墙探矿和超重裂纹等表现；发布工作流不会运行这项图形测试。

开发世界开启指令后，可以直接测试效果：

```mcfunction
/give @s poisonousmushroom:poisonous_mushroom 8
/effect give @s poisonousmushroom:hallucination 30 0
/effect give @s poisonousmushroom:paralysis 30 0
/effect give @s poisonousmushroom:heavy 90 0
/effect give @s poisonousmushroom:reach 60 2
/effect give @s poisonousmushroom:prospecting 60 0
/effect clear @s
```

手动检查时，确认镜像后的物品栏仍能正确点击、麻痹会延长用物时间、同一块方块上的移动不会中断裂纹，以及探矿能显示第二格但不显示第三格的矿石。测试触达三级时，检查攻击、放置距离，以及第一和第三人称的手臂表现。

## 项目目录

- `src/main/java/`：效果注册、服务端玩法、客户端渲染和操作。
- `src/main/resources/`：本地化文本、贴图、着色器、世界生成和数据包标签。`data/poisonousmushroom/tags/block/` 下的 `kindling`、`fertilizable` 和 `prospectable_ores` 分别标记可点燃、可施肥和可探测的方块。探矿名单包含通用矿石标签 `c:ores`。
- `src/gameTest/`：专用服务器测试、客户端自检和测试场地。
- `tools/`：用 `node tools/generate-resources.mjs` 重新生成资源，用 `node tools/generate-test-arena.mjs` 重新生成测试场地。仅构建已提交的文件不需要 Node.js。

## 发布到 GitHub

[发布工作流](../.github/workflows/release.yml)会在拉取请求或推送 `main` 分支时构建和测试。推送 `v*` 标签也会运行同一套检查；仅当测试通过且标签等于 `v` 加 `gradle.properties` 中的 `mod_version` 时，才会创建发行版并附上通过测试的模组文件。带 `-preview` 等后缀的版本会标为预发行版，不会成为最新正式版。

首次发布时，先在 GitHub 创建空仓库，把仓库的克隆地址设为 `origin`。确认已启用 GitHub Actions，且仓库或组织策略允许发布任务使用 `contents: write` 权限。工作流使用 GitHub 提供的内置令牌，不需要配置个人令牌或仓库密钥。

```bash
git remote add origin '在这里填入仓库克隆地址'
git push -u origin main
git push origin v0.0.1-preview
```

如果已有正确的 `origin`，跳过第一条命令。以上命令假定首发标签已在本地创建。如果当前克隆没有该标签，先确认已切换到要发布的提交，再用 `git tag -a v0.0.1-preview -m "Poisonous Mushroom 0.0.1-preview"` 创建并推送。

后续发布时，修改并提交 `mod_version`，为该提交添加对应的 `v<版本>` 标签，再分别推送分支和指定标签。在工作流页面查看失败原因，到发行版页面确认附件。若只是外部服务异常，排除后可以重跑；若需要修改标签对应的源码，请发布新版本，不要移动已发布的标签。

如果推送标签后未触发发版，在 GitHub 的工作流页面选择 **Build and release**，从 `main` 分支手动运行并输入已有标签。构建使用标签对应的源码，而不是 `main` 的最新提交。

模组维持现有的**保留所有权利**声明。[模板许可证](../TEMPLATE_LICENSE.txt)仅适用于 NeoForge 模板文件，不代表整个模组使用该许可。公开仓库不会改变这些条款。
