# PakePlus Android v2.1.3

这是原生 Kotlin / WebView 工程。直接构建使用当前 `app/src/main/assets/app.json`。运行生成器会按 `scripts/ppconfig.json` 改写工作区中的应用名称、包名、展示版本、图标、明文网络开关和运行配置，请先保存自己的改动。

这个版本直接构建时打开本地自检页。随仓库提供的生成配置选择了在线模式。离线使用时先将 `android.isHtml` 设为 `true`。

## 从配置到手机

1. 在 `scripts/ppconfig.json` 的 `android` 段填写 `id`、`name`、`showName`、`version` 与 `input`。图标使用仓库内的 PNG、JPEG 或 WebP。`phone.webview.userAgent` 留空时用系统默认值。发版前还需自行递增 `app/build.gradle.kts` 中的 `versionCode`。
2. `isHtml: true` 读取 `scripts/www/index.html` 和相对资源，写入独立的 `assets/pp-web/`。示例页能测量视口、检查脚本并试读写本地存储。它不请求外部服务。改网页请改源目录，生成目录一旦与上次清单不符，脚本会停下。保留自改文件并核对差异后再恢复生成目录和匹配的清单。
3. `isHtml: false` 读取不含账号密码的 `webUrl`，推荐 HTTPS。脚本只给显式 HTTP 入口开启应用级明文访问，切换回本地或 HTTPS 时会关闭。HTTP 页面即使只是测试也要避免传输敏感数据。
4. `scripts/ppworker.cjs` 和 `worker-utils.cjs` 先校验、准备临时文件，再写 Gradle、XML、JSON、五档图标与网页。出错会返回非零状态并尝试回滚本次写入。重复执行不需要先清空资源目录。不要在同一工作区并发执行两个生成器。
5. `MainActivity.kt` 读取配置，选择起始页，按 `safeArea` 处理系统栏、屏幕切口和键盘。可选值为 `all`、`top`、`bottom`、`left`、`right`、`horizontal`、`vertical`、`none`、`fullscreen`。横滑切换历史，返回键先回退网页，重建活动时恢复历史。
6. `WebPolicy.kt` 区分网页、本地资源、外部应用和拦截。只有用户点击的主页面链接能唤起支持的外部协议。自定义脚本限于起始站点或本地起始目录。`debug` 还需要可调试构建才启用网页调试。旧的导航 Fragment 和 ViewModel 是工程模板，当前启动页走 `single_main.xml`。
7. `scripts/optimize_assets.sh` 只生成独立的文本资源预览，打印 `app/build/` 下的输出目录。压缩器可选，找不到时原样复制。历史 `packages/` 和 `.github/back/` 分别是旧产物和旧工作流，不参与当前构建。

## 本地验证

使用 Node.js 20.9 或更高版本、pnpm 10.34.10、JDK 17、Android SDK 34。Gradle Wrapper 固定 8.4 和分发包校验值。最低运行版本为 Android API 24。

```sh
pnpm install --ignore-scripts --frozen-lockfile
pnpm test
pnpm run pp:worker
./gradlew --no-daemon :app:testDebugUnitTest :app:assembleDebug
```

Node 测试用临时工程检查两种网页模式、转义、图标、重跑、异常和回滚。Gradle 单测覆盖来源、外部跳转、安全区和 Robolectric 活动重建。调试包位于 `app/build/outputs/apk/debug/`。有测试设备时可再运行 `./gradlew :app:connectedDebugAndroidTest`，并打开调试包实测页面、输入法、旋转、返回和外部链接。

`.github/workflows/build.yml` 仅手动或推送 `v*` 标签时检查原生构建，权限为只读，不创建 Release。普通升级分支推送不会发布。以下为上游通用介绍，本仓的命令与目录以上文为准。

---

<p align="center">
    <img src="https://github.com/Sjj1024/PakePlus/raw/main/docs/static/imgs/pakeplus.png" width=138/>
</p>  
<h1 align="center">PakePlus-Android</h1>  
<p align="center"><strong>Turn any webpage into a desktop or mobile app in just 9 minutes. Simple and easy to use.</strong></p>


The examples below come from the upstream project. [Upstream releases](https://github.com/Sjj1024/PakePlus/releases) use a separate build and version. For this branch, follow the local setup instructions in this README.


https://github.com/user-attachments/assets/b88bf541-0b26-4020-9eec-da79e1734fc9

## Features

-   🎐 Approximately 20 times smaller than Electron (less than 5MB!) and 10 times faster.
-   🚀 Built with Rust Tauri, PakePlus is lighter and faster than JavaScript-based frameworks.
-   📦 Comes with rich built-in features — supports shortcuts, immersive windows, and minimalist customization.
-   👻 PakePlus is a minimalist tool that replaces traditional packaging with Tauri for cross-platform desktop apps.
-   📲 Uses native frameworks to package Android and iOS apps — smaller and faster than Tauri2.
-   🤗 Easy to use — just one GitHub Token is all you need to get a desktop app.
-   🌹 No need to install complex dependencies locally — use GitHub Actions for cloud-based automatic packaging.
-   🧑‍🤝‍🧑 Internationalization support — automatically follows your system language.
-   💡 Supports custom JavaScript injection — write your own JS to inject into the page.
-   🎨 Beautiful and user-friendly UI — better experience for beginners, supports Chinese names for packaging.
-   📡 Usable directly via the web, but the client offers stronger functionality and is recommended.
-   🔐 Data security — your token is stored only locally, and your project stays safely in your own Git repo.
-   🍀 Supports static file packaging — drop in a compiled dist folder or index.html from Vue/React to create a client app.
-   🐞 Debug mode supported — find and eliminate bugs during preview or release.
-   💬 If you run into any issues, feel free to join our technical community for help.

## Use Cases

-   Have a website? Instantly turn it into a app and elevate its appearance.
-   Have a Vue/React project and don’t want to buy a server? Package it as a desktop app.
-   Want your Cocos game to run as a cross-platform client? No problem.
-   Need to build your Unity project as a cross-platform client? Also no problem.
-   Hide your website address from casual sharing or bots scraping your content.
-   For internal company platforms — restrict access to your site via a dedicated client only.
-   Turn any website into your custom client — inject JS for automation and custom features.
-   Annoyed by website ads? Hide them with powerful JS.
-   Want to use Tauri2 but the environment is too heavy? Use PakePlus instead!

## Popular Packages

<img src=https://sjj1024.github.io/PakePlus/static/imgs/preview.webp  width=1920/>

PakePlus supports installation packages for both ARM and Intel architectures. Most popular program installation packages only include the ARM architecture for macOS and the Intel architecture for Windows. If you need installation packages for additional architectures, please use PakePlus to compile the required package separately.

<table>
    <tr>
        <td>DeepSeek
            <a href="https://github.com/Sjj1024/PakePlus/releases/download/OtherFiles/DeepSeek_0.0.1_aarch64.dmg">Mac(Arm)</a>
            <a href="https://github.com/Sjj1024/PakePlus/releases/download/OtherFiles/DeepSeek_0.0.1_x64-setup.exe">Windows(x64)</a>
            <a href="https://github.com/Sjj1024/PakePlus/releases/download/OtherFiles/DeepSeek_0.0.1_amd64.deb">Linux(x64)</a>
        </td>
        <td>X (Twitter)
            <a href="https://github.com/codegirle/PakePlus/releases/download/Twitter/Twitter_0.0.1_aarch64.dmg">Mac(Arm)</a>
            <a href="https://github.com/codegirle/PakePlus/releases/download/Twitter/Twitter_0.0.1_x64-setup.exe">Windows(x64)</a>
            <a href="https://github.com/codegirle/PakePlus/releases/download/Twitter/twitter_0.0.1_amd64.deb">Linux(x64)</a>
        </td>
    </tr>
    <tr>
        <td><img src=https://sjj1024.github.io/PakePlus/static/imgs/deepseek.png width=600/></td>
        <td><img src=https://sjj1024.github.io/PakePlus/static/imgs/xtwitter.png width=600/></td>
    </tr>
    <tr>
        <td>YouTube
            <a href="https://github.com/codegirle/PakePlus/releases/download/YouTube/YouTube_0.0.2_aarch64.dmg">Mac(Arm)</a>
            <a href="https://github.com/codegirle/PakePlus/releases/download/YouTube/YouTube_0.0.2_x64-setup.exe">Windows(x64)</a>
            <a href="https://github.com/codegirle/PakePlus/releases/download/YouTube/you-tube_0.0.2_amd64.deb">Linux(x64)</a>
        </td>
        <td>小红书
            <a href="https://github.com/Sjj1024/PakePlus/releases/download/OtherFiles/_0.0.1_aarch64.dmg">Mac(Arm)</a>
            <a href="https://github.com/Sjj1024/PakePlus/releases/download/OtherFiles/_0.0.1_x64-setup.exe">Windows(x64)</a>
            <a href="https://github.com/Sjj1024/PakePlus/releases/download/OtherFiles/_0.0.1_amd64.deb">Linux(x64)</a>
        </td>
    </tr>
    <tr>
        <td><img src=https://sjj1024.github.io/PakePlus/static/imgs/youtube.png width=600/></td>
        <td><img src=https://sjj1024.github.io/PakePlus/static/imgs/hongshu.png width=600/></td>
    </tr>
        <tr>
        <td>Tiktok
            <a href="https://github.com/codegirle/PakePlus/releases/download/Tiktok/Tiktok_0.0.2_aarch64.dmg">Mac(Arm)</a>
            <a href="https://github.com/codegirle/PakePlus/releases/download/Tiktok/Tiktok_0.0.2_x64-setup.exe">Windows(x64)</a>
            <a href="https://github.com/codegirle/PakePlus/releases/download/Tiktok/tiktok_0.0.2_amd64.deb">Linux(x64)</a>
        </td>
        <td>抖音
            <a href="https://github.com/codegirle/PakePlus/releases/download/Douyin/Douyin_0.0.2_aarch64.dmg">Mac(Arm)</a>
            <a href="https://github.com/codegirle/PakePlus/releases/download/Douyin/Douyin_0.0.2_x64-setup.exe">Windows(x64)</a>
            <a href="https://github.com/codegirle/PakePlus/releases/download/Douyin/douyin_0.0.2_amd64.deb">Linux(x64)</a>
        </td>
    </tr>
    <tr>
        <td><img src=https://sjj1024.github.io/PakePlus/static/imgs/tiktok.png width=600/></td>
        <td><img src=https://sjj1024.github.io/PakePlus/static/imgs/douyin.png width=600/></td>
    </tr>
</table>

## Build this Android branch

Use Node.js 20.9 or newer, pnpm 10.34.10, JDK 17 and Android SDK 34. The wrapper uses Gradle 8.4. To test the checked-in application, run the following commands from the repository root.

~~~sh
pnpm install --ignore-scripts --frozen-lockfile
pnpm test
./gradlew --no-daemon :app:testDebugUnitTest :app:assembleDebug
~~~

To generate a different app first, back up the project, edit `android` in `scripts/ppconfig.json` and run `pnpm run pp:worker` before Gradle. Local pages go in `scripts/www/`. The generator updates the app ID, configuration and resources. It can change the starting page. Check `app/src/main/assets/app.json` before installing a debug build. Local builds do not require a GitHub token.

## Support

1. wechat and group，my wechat is lanxingme，welcome to join the wechat group.
 <p align="center" style="display:flex; justify-content: flex-start;" >
    <img src="https://github.com/Sjj1024/PakePlus/raw/main/docs/static/imgs/mywx.png" width=200/>
    <img src="https://github.com/Sjj1024/PakePlus/raw/main/docs/static/imgs/wxcode.png" width=200/>
    <img src="https://github.com/Sjj1024/PakePlus/raw/main/docs/static/imgs/qq.jpg" width=200/>
 </p>

2. 💖If PakePlus has brought joy to your life, feel free to support it.
 <p align="center" style="display:flex; justify-content: flex-start;">
    <img src="https://github.com/Sjj1024/PakePlus/raw/main/docs/static/imgs/sponsor.webp" width=620/>
 </p>
