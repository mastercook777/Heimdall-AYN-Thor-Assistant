# 隐私与能力边界

[English](PRIVACY.md) | 简体中文

Heimdall 不提供云端账户，也不运营自己的分析服务。

## 本地数据

Profile、宏、布局数据、地图、攻略、Canvas 图片、设置、导入图标、翻译选区和自动 Profile 恢复快照均保存在应用本机。玩家可主动导出或分享数据。下文所述的可选 AI 功能会发送处理该次请求所需的内容。

本 Alpha 默认关闭 Android 平台备份。卸载、更换签名通道或迁移到其他设备前，玩家应使用明确的 Profile 导出功能。

当前 Profile 导出使用自包含的 `.heimdall-profile` 迁移包。除 Profile 配置外，迁移包还可包含受支持的 Profile 图标、地图、文件 Guide、用户导入的 Macro 图标和 Canvas 图片；文件只会写入玩家主动选择的位置。旧版仅配置 JSON 仍可导入，但无法恢复旧版从未打包的源资源。格式与安全边界见 [Profile 迁移包格式](PROFILE_BUNDLE_FORMAT.zh-CN.md)。

## 无障碍服务

基础触控使用无障碍服务发送兼容的上屏触控操作，并为可选的 Profile 匹配取得保守的上屏应用与窗口上下文。Heimdall 不应把任意无障碍事件文本作为游戏或 ROM 身份。

## Shizuku

Shizuku 是可选的高级控制路线，提供原生手柄录制/回放、虚拟右摇杆、精准瞄准和受支持的上屏输入；Thor 直连不可用时仍可作为备用方案。Heimdall 不捆绑 Shizuku。

## Thor 直连

在受支持的 AYN Thor 固件上，玩家可主动启用 Thor 直连，用于高级控制、游戏上下文及两块已识别实体屏幕的联动亮度。它通过 Thor 自带服务启动本机特权助手；助手只接受来自本应用、经本机套接字传入的有限操作。Profile 内容不能提供命令或套接字名称。关闭 Thor 直连会停止助手。手柄输入和亮度数据不会因此上传。

## 媒体控制

可选的 Quick Actions 媒体控制使用 Android 通知使用权发现当前媒体会话、显示播放信息并发送播放指令。媒体会话详情留在设备本机，不会包含在 Profile 导出中。

## 屏幕捕获与音频

在系统支持时，截图使用 Android 可识别显示屏的无障碍 API。录屏和实时界门需要明确的 Android MediaProjection 授权。游戏声音录制使用 Android Audio Playback Capture，不选择麦克风输入；上屏应用可以拒绝播放音频捕获。

## 本地 OCR 与 ML Kit 指标

实时翻译 OCR 使用随 App 打包的 Google ML Kit 拉丁、中、日、韩文字识别库。玩家选择的图像区域与 OCR 结果在设备本机处理，ML Kit API 不会把这些内容发送给 Google。

Google 说明 ML Kit SDK 可能为获取修复、模型或硬件加速兼容信息而连接 Google，并可能发送 SDK 性能与使用指标。其 Android 披露包括用于诊断与使用分析的设备信息、App 包名/版本信息，以及每次安装的标识符。这些 SDK 数据与 Heimdall 发给玩家所选翻译服务的游戏文字相互独立。详见 Google 官方 [ML Kit 条款与隐私](https://developers.google.com/ml-kit/terms)及 [Android 数据披露](https://developers.google.com/ml-kit/android-data-disclosure)。

## 网络

联网和网络状态权限用于玩家自行配置的 Interactive Map 页面及连接状态。为保证页面兼容性，Interactive Map 页面可以运行 JavaScript，但 Heimdall 不向页面暴露 JavaScript 接口。

玩家打开社区 Profile 时，Heimdall 会通过 HTTPS 从官方 GitHub 仓库获取精选目录；打开条目时可能下载预览图，选择“下载并导入”后会从目录列出的 HTTPS 来源下载 Profile 迁移包。目录保存在应用存储中，预览和下载内容使用临时缓存。迁移包在进入正常导入流程前，会按目录中的字节大小和 SHA-256 校验。浏览或导入社区 Profile 不会上传玩家已有的 Profile。

可选的实时翻译模块通过 Android 无障碍服务捕获玩家选定的上屏区域，并使用应用内置的 ML Kit 识别器在本机完成 OCR。Heimdall 会把已识别文字、目标语言和简短翻译指令通过 HTTPS 发送给已配置的 SiliconFlow 或自定义 OpenAI 兼容 `/chat/completions` 接口；截图本身不会发送。翻译服务商自己的隐私、保留、账户和计费条款仍然适用。

翻译服务设置属于 App 全局数据。API Key 使用 Android Keystore 密钥加密，不会写入 Profile JSON 或导出的 Profile 迁移包。自定义接口必须使用 HTTPS。清除 Heimdall 数据或卸载应用会移除本机保存的服务配置与加密 API Key。

### 问 Heimdall

攻略问答初次使用本地攻略。玩家可以在 AI 服务里选择复用翻译服务，或配置单独的 HTTPS 对话接口。使用玩家配置的服务处理问题时，Heimdall 可能发送问题、游戏标题、相关攻略片段和相关对话上下文。问上屏时可以选择本机识别文字或分享截图。选择本机识别时，服务可能收到识别出的文字。选择分享截图时，服务可能收到该次上屏画面。可在 AI 服务里更改选择。

联网查找时，Heimdall 可能向公开目录或攻略站点发送检索词并读取相关页面。当前对话保留在内存中，玩家保存回答时才会写入本机的问答存档。攻略服务的 API Key 使用 Android Keystore 加密，不会写入导出的 Profile。

## 问题报告

分享日志、截图、录屏或 Profile 导出前，请移除不应公开的姓名、路径、URL、令牌、账户信息、翻译对话和游戏数据。`.heimdall-profile` 迁移包可能包含玩家导入的地图、Guide、图标和 Canvas 图片；未检查内容前应按私密文件处理。
