# 拾日 · DayNote

**[下载 Android 安装包（APK · 0.9）](https://github.com/zhongjianhui666666/DayNote/releases/download/v0.9/DayNote-0.9.apk)**　·　[查看更新说明](https://github.com/zhongjianhui666666/DayNote/releases/tag/v0.9)　·　[查看所有版本](https://github.com/zhongjianhui666666/DayNote/releases)

拾日是一款原生 Android 日程应用。看到群聊里的活动通知、课程表或海报时，截张图或拍张照，就可以把里面的安排整理成日程。保存前可以核对日期、修改时间、设置提醒，之后随时能点开原图。

<p align="center">
  <img src="docs/images/forest.png" width="31%" alt="拾日月历与当天安排">
  <img src="docs/images/cropreview.png" width="31%" alt="确认识别结果并设置提醒">
  <img src="docs/images/night.png" width="31%" alt="深色模式下的海岸灯塔">
</p>

## 主要功能

- **新手引导**　通过内置图文教程配置 DeepSeek 密钥，跟着动画将截图和拍照按钮添加到控制中心。可跳过，也可从设置里重看。
- **快捷记录**　从下拉菜单直接截图或拍照，也可以从相册导入，只选取需要识别的区域。
- **黑屏检测**　截图持续黑屏时，拾日会停止上传并显示对应品牌的排查建议。也可在设置中查看「截图黑屏或模糊？」。
- **日期推算**　遇到「下周二」「14 号下午」等说法，按手机日期推算，保留备选项供确认。
- **日程管理**　支持月历、未来七天、待办、分类、重复日程和桌面小组件。提前完成可以取消本次提醒。
- **个性化**　支持明暗模式、内置插画和自选首页背景。

## 开始使用

支持 Android 8.0 及以上。用 Android Studio 打开项目，使用 JDK 17、Gradle 8.9 和 Android SDK 35 构建。详见[使用、构建与测试指南](docs/guide.md)。

手动记录和一句话解析可以离线使用。图片识别需要在设置中填写自己的 DeepSeek API Key，费用由个人 API 账户承担。识别时会将整图或选区及本地时间发送至 DeepSeek。开启截屏自动发送后会直接发送整张截屏。日程和原图保存在本机，卸载前请注意保存数据。

## 开源许可

本项目采用 [MIT 许可证](LICENSE)。
