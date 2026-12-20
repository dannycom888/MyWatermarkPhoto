# 我的水印照 / My Watermark Photo

安卓水印相机：拍照时在左下角烧入大时间、日期星期、完整地址和备注（粗体白字、黑描边、黄竖线），专为仓库出货留档照片设计。

An Android watermark camera: burns a large time, date + weekday, full street address, and a remark into the bottom-left corner of every photo (bold white text, black outline, yellow side bar).

## 功能 / Features

- **水印样式**：大号时间 + 黄竖线 + 日期星期 + 完整地址（自动换行）+ 备注最后一行，粗体白字加黑色描边，左下角。
- **备注**：打开软件后即时输入，输入才有备注行，不输入就没有。预置 GOFO / UPS / USPS 快捷标签（可增删，长按删除），也可自由打字，输入时水印预览实时更新；同一次使用中连拍多张时备注保留，可随时改或清空。备注写得长会自动换行，不会冲出照片边缘。
- **地点（完全离线）**：App 不申请联网权限。GPS 定位 +「已保存地点」：你填过或改过的地址会按 GPS 位置记住，回到同一地点（约 200 米内）自动带出；没匹配到时显示坐标。地址可随时修改，改过的文字优先；点「重新定位」重新匹配。时间、日期、地点永不清空。
- **设置**：右上角「设置」里可切换地点模式——自动定位，或固定地点（始终用设置里填的文字，如仓库地址，不受 GPS 影响）；已保存地点也在设置里管理（使用/删除）。
- **保存**：不留无水印原图，只存成品到 `DCIM/My Watermark Photo`，文件名 `IMG_yyyyMMdd_HHmmss.jpg`，JPEG 质量 95，写入 EXIF 拍摄时间（有定位时含 GPS）。
- **相机**：前后摄切换、闪光灯（关/开/自动）、点按对焦、预览实时水印叠加；拍完可再改地址/备注后保存或重拍。
- **双语**：中 / EN 圆形切换按钮，选中金色。

## 权限 / Permissions

只有相机和定位。无 INTERNET 权限——定位和地址记忆全部在本机完成，照片不会上传任何地方。

Camera and location only. No INTERNET permission: positioning and saved places stay on the device.

## 安装 / Install

从 [Releases](https://github.com/dannycom888/MyWatermarkPhoto/releases) 下载 APK 安装（Android 8.0 及以上）。

首次使用：允许相机与定位权限，在地址行填一次仓库地址并保存一张照片；之后在同一地点打开 App，地址会自动带出。

## 构建 / Build

Kotlin + CameraX，Gradle 9.6.0 / AGP 9.4.0，compileSdk 36，minSdk 26。

```bash
./gradlew test assembleRelease
```
