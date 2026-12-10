# 恢复版源码说明

该 Android Studio 工程由 `猪猪生日提醒.apk` 反编译生成，不是开发时的原始源码。Java 文件由 JADX 1.5.7 恢复，AndroidManifest.xml 和资源从 APK 提取。

- 原 APK：`../猪猪生日提醒.apk`
- 原 APK SHA-256：`916DFFDCEBA5719993D647DEDE0A3011BD7922DF8C2034055A20D060F15B8F2F`
- 包名：`local.phonemirror.cursor`
- 反编译器：JADX 1.5.7
- 状态：源码和 Gradle 项目骨架已恢复；尚未在 Android SDK 环境中编译或运行验证。

当前恢复版将光标绘制为红色圆点、白色内描边和黑色外描边，并更新为 Esc 切换提示。原始 APK 未修改。

反编译不能还原原始注释、变量名、项目组织和完整 Gradle 设置。修改后应先编译，再与原 APK 对照 BLE 连接、悬浮窗、权限处理和光标输入。原 APK 保留不变，作为回退和行为参考。
