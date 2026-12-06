# 课表通 · Class Timetable

一个纯前端 + 安卓 WebView 壳的课表应用：周课表、今日课程、实时上下课倒计时、每节课下课关怀提醒、桌面小组件，界面为液态玻璃（Liquid Glass）风格。

- 网页版：单文件 `index.html`，零依赖、不联网
- 安卓版：`apk/课表通-1.0.0.apk`，Android 5.0+，原生通知提醒 + 桌面小组件
- 数据全部保存在本机浏览器 / App 的 localStorage，不上传服务器

在线体验：<https://guojei.github.io/class-timetable/>

> 本项目为个人学习作品，与任何学校或门户官方无关。

## 截图

| 课表 | 今日 | 我的 |
| --- | --- | --- |
| ![](screenshots/shot-02-timetable.png) | ![](screenshots/shot-03-today.png) | ![](screenshots/shot-04-me.png) |

| 添加课程 | 7 天视图 | 首次录入 |
| --- | --- | --- |
| ![](screenshots/shot-05-add-course.png) | ![](screenshots/shot-06-weekend.png) | ![](screenshots/shot-01-setup.png) |

| 提醒与小组件设置 | 宽屏 / 门户 iframe 适配 |
| --- | --- |
| ![](screenshots/shot-07-settings.png) | ![](screenshots/shot-08-embed.png) |

## 功能

- 学期信息录入：姓名、学校、专业班级、学号、开学第一周周一、总周数
- 周课表：周次自动计算、上下周切换、5 天 / 7 天视图、点课程直接编辑
- 实时倒计时：上课中显示“距下课”，未上课显示“距上课”，秒级刷新；今日页每节课显示距上课 / 距下课
- 上课提醒：提前 5 / 10 / 15 / 20 / 30 分钟系统通知
- 下课关怀：下课后 30 秒推送“下课啦”，并提示下一节课；可单独关闭
- 桌面小组件：4×2 原生 AppWidget，显示正在上的课 / 下一节课和实时倒计时
- 备份：导出 / 导入 JSON，清空数据
- 颜色、单双周、周次范围、备注等课程字段齐全

## 网页版

直接用浏览器打开 `index.html`，或部署到任意静态服务器。

- 首次打开会要求录入信息
- 浏览器通知需要 HTTPS / localhost，并且页面保持打开
- 手机浏览器可“添加到主屏幕”，当作轻应用使用

## 安卓版

安装 `apk/课表通-1.0.0.apk`（允许未知来源）。

首次启动请允许通知权限；Android 12+ 如提示精确闹钟限制，在「我的 → 精确提醒」中授权。部分手机的省电策略会延迟提醒，建议加入后台运行白名单。

桌面小组件：`我的 → 显示与桌面 → 桌面小组件`，或桌面长按空白处 → 小组件 → 课表通。

包名 `com.timetable.app`，minSdk 21，targetSdk 34。提醒使用 AlarmManager + NotificationChannel；小组件使用 AppWidgetProvider + Chronometer 秒级倒计时。

## 嵌入学校门户

`index.html` 支持被 iframe 内嵌，自动识别嵌入环境并适配：

- 内容区 ≥ 820px 时自动切换宽屏布局：右上角玻璃标签栏、7 天课表、内容限宽居中
- 手机宽度保持底部悬浮玻璃导航
- 页面内没有任何外链跳转，不会打开新窗口或唤起其他 App

示例：

```html
<iframe src="/apps/timetable/index.html?embed=1"
        style="width:100%;height:100%;border:0;border-radius:12px"></iframe>
```

也可以参考 `embed-example.html`。

注意事项：

- 建议把页面部署到与门户同域的静态目录，避免 `X-Frame-Options` / CSP 拦截
- 课表数据按浏览器域名存储在 localStorage，更换访问地址后数据不互通，请先导出备份
- 真正的门户菜单接入需要平台管理员在后台添加应用 / 路由，普通账号无法完成

## 数据与隐私

- 所有数据仅保存在本机 localStorage，无后端、无统计、无网络请求
- 示例数据（姓名、学校、学号等）均为虚构，仅用于演示
- 不会读取或同步学校教务系统数据

## 源码结构

```
index.html                 网页版 / 嵌入版（单文件，含全部样式与逻辑）
embed-example.html         iframe 嵌入示例
apk/课表通-1.0.0.apk        已签名安装包
screenshots/                界面截图
android/
  AndroidManifest.xml
  java/com/timetable/app/   WebView 壳、通知、闹钟、桌面小组件
  res/                      图标、布局、小组件配置
  assets/index.html         与根目录 index.html 相同
```

安卓工程为 aapt + d8 + apksigner 的轻量构建方式，未包含 Gradle 配置和签名密钥；重新打包请使用自己的 keystore。

## 已知限制

- 网页版没有系统级后台提醒和桌面小组件，仅在页面打开时用浏览器通知兜底
- 小组件倒计时在 12 小时内按秒跳动，超过 12 小时显示“N 天后上课”
- 精确提醒受系统省电策略影响，可能延迟数分钟
- 未附带开源许可证；如需再分发，请自行补充 License

> AI生成
