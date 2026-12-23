# 错题管理 HarmonyOS 客户端（第一版）

固定资产管理系统仓库内的独立鸿蒙工程，用于「拍照 → 自动切题 → 去手写 → 保存错题」的核心闭环。
技术栈：HarmonyOS NEXT、Stage 模型、ArkTS / ArkUI，最低 API 12。

本轮不含错题本列表与组卷，下一轮补充。

## 1. 环境版本

| 项 | 版本 |
| --- | --- |
| DevEco Studio | 5.0.3 Release 及以上（支持 API 12 的 5.0.x 版本） |
| HarmonyOS SDK | HarmonyOS NEXT 5.0.0 Release（API 12），`compatibleSdkVersion = 5.0.0(12)` |
| hvigor / modelVersion | 5.0.0 |
| 运行设备 | Phone / Tablet，真机需 HarmonyOS NEXT（API 12+） |

工程内没有 `node_modules`、`oh_modules` 与任何构建产物，首次打开由 DevEco 自动执行 Sync / `ohpm install`。
本工程未声明第三方依赖，不需要额外仓库配置。

## 2. 修改后端地址

只改一处：`entry/src/main/ets/common/constants/AppConfig.ets` 里的 `BASE_URL`。

```ts
static readonly BASE_URL: string = 'http://192.168.1.100:8080';
```

- 结尾不要带 `/`，接口路径内部已按 `/login`、`/wrongbook/...` 拼接。
- 真机：填电脑在同一局域网内的 IP，手机与电脑同网段，且后端 8080 端口可访问。
- 模拟器：宿主机的回环地址一般用 `http://10.0.2.2:8080`。
- 后端返回的图片是相对路径（如 `/profile/wrongbook/xxx.jpg`），由 `common/utils/UrlUtil.ets` 自动拼成 `BASE_URL + /profile/...`；如果后端返回的是完整 URL 则原样使用。
- 当前为 HTTP 明文访问，HarmonyOS 默认允许明文 HTTP（`cleartextTrafficPermitted` 默认 true），因此没有额外加 `network_config`。

## 3. 构建与运行

1. 用 DevEco Studio 打开本目录 `harmony-wrongbook/`（File → Open）。
2. 等待 Sync 完成；若提示 SDK 缺失，在 Settings → SDK 中安装 API 12（HarmonyOS NEXT 5.0.0 Release）。
3. 配置签名：Project Structure → Signing Configs → 勾选 Automatically generate signature（需登录华为账号）。
4. 连接真机或启动模拟器，选择 `entry` 模块，点击 Run。
5. 命令行构建（可选）：本工程未包含 hvigor 包装脚本（`hvigorw` / `hvigorw.bat` / `hvigor/hvigor-wrapper.js`，通常由 DevEco 创建工程时生成），首次用 DevEco 打开并 Sync 后即可用其生成的 wrapper 执行：

```bash
cd harmony-wrongbook
./hvigorw assembleHap --mode module -p product=default -p buildMode=debug
```

产物在 `entry/build/default/outputs/default/entry-default-unsigned.hap`（未配置签名时为 unsigned）。

## 4. 目录结构

```
harmony-wrongbook/
├── AppScope/
│   ├── app.json5                       # bundleName / 版本 / 图标
│   └── resources/base/                 # 应用级 string 与图标
├── build-profile.json5                 # 工程级构建配置（compatibleSdkVersion 5.0.0(12)）
├── hvigorfile.ts
├── oh-package.json5
├── hvigor/hvigor-config.json5
└── entry/
    ├── build-profile.json5
    ├── hvigorfile.ts
    ├── oh-package.json5
    ├── obfuscation-rules.txt
    └── src/main/
        ├── module.json5                # 入口 Ability、页面、INTERNET 权限
        ├── ets/
        │   ├── entryability/EntryAbility.ets
        │   ├── pages/
        │   │   ├── Login.ets           # 登录页
        │   │   ├── Home.ets            # 首页：拍照/选图 + 年级科目 + 上传切题
        │   │   └── SplitResult.ets     # 切题结果：题块卡片、去手写、保存
        │   ├── components/TagSelector.ets
        │   └── common/
        │       ├── constants/AppConfig.ets    # 后端地址等常量
        │       ├── constants/Theme.ets        # 颜色与圆角
        │       ├── constants/Options.ets      # 年级/科目/题型/难度
        │       ├── model/Types.ets            # 接口出入参类型
        │       ├── net/HttpClient.ets         # 统一请求、token 注入、错误提示
        │       ├── net/Api.ets                # 四个业务接口封装
        │       ├── store/UserStore.ets        # token 持久化（preferences）
        │       ├── store/SessionStore.ets     # 单次切题会话数据
        │       └── utils/{ImageUtil,UrlUtil,Toast}.ets
        └── resources/base/{element,media,profile}
```

## 5. 接口对接

后端基址 `BASE_URL`，所有请求自动带 `Authorization: Bearer <token>`（与 RuoYi `Constants.TOKEN_PREFIX` 一致）。

| 功能 | 方法与路径 | 请求 | 使用到的返回 |
| --- | --- | --- | --- |
| 登录 | `POST /login` | JSON `{ username, password }` | 顶层 `token`（RuoYi 约定 `code=200` 为成功） |
| 拍照切题 | `POST /wrongbook/photo/split` | multipart：`file`（jpg）、`grade`、`subject` | `data.photo`、`data.photoId`（可选）、`data.blocks[]`（`index`/`text`/`imagePath`/`left`/`top`/`width`/`height`） |
| 去手写 | `POST /wrongbook/photo/deHandwriting` | JSON `{ imagePath }` | `data.imagePath` |
| 保存错题 | `POST /wrongbook/question` | JSON `{ grade, subject, content, answer, analysis, questionType, difficulty, originalImage, cleanImage, photoId }` | `code` / `msg` |

实现要点：

- 网络层统一走 `@kit.NetworkKit` 的 `http`，`multiFormDataList` 实现 multipart（API 11+），不需要额外上传权限，只需 `ohos.permission.INTERNET`。
- 相机用 `cameraPicker.pick()`（系统相机 Picker，无相机权限）、相册用 `photoAccessHelper.PhotoViewPicker`（无相册权限）；返回的媒体库 uri 会先用 `fileIo` 复制到 `context.cacheDir`，再把沙箱路径交给 `filePath` 上传（`http` 的 `filePath` 只支持应用沙箱路径）。
- token 用 `@kit.ArkData` 的 `preferences` 持久化，登录页启动时判断：有 token 直接进首页。
- 所有异常统一抛 `ApiError`，页面用 `Toast` 展示中文提示；HTTP 401 会清除本地 token 并提示重新登录。

### 需要后端确认的假设

1. `photoId` 优先取 `data.photoId`；若没有该字段，且 `data.photo` 是纯数字则当作 id，否则传 0。
2. 未做去手写的题，`cleanImage` 传空字符串（不会把原图重复传给 `cleanImage`）。
3. `questionType` / `difficulty` 默认值为「未分类」「未标注」，可在结果页每题内修改。
4. 登录验证码：仓库 `sql/ry_20260417.sql` 的 `sys_config` 里 `sys.account.captchaEnabled` 默认是 `true`，`SysLoginService.validateCaptcha` 会校验 `code`/`uuid`。本版登录只传账号密码，联调前需要把该参数改为 `false`（系统管理 → 参数设置），或后端为 App 提供免验证码登录接口。
5. 当前仓库分支中未包含 `/wrongbook/**` 接口实现，本客户端按上述契约开发，联调前请确认字段名一致。

## 6. 页面与自测路径

1. 登录页：输入账号密码 → 提示「登录成功」→ 进入首页；再次冷启动应直接进首页（token 已落盘）；密码错误时展示后端 `msg`。
2. 首页：顶部横向标签选年级、科目；点「拍照」或「从相册选择」得到预览图；未选图时「上传并切题」为禁用态。
3. 上传：全屏 loading「正在上传并切题…」→ 成功后进入切题结果页；无题块时提示「没有识别到题目，请换个角度重拍」。
4. 结果页：默认全选，可逐题勾选/取消；卡片显示题块图与识别文本（超长可展开）；点「补充答案与解析」可填答案、解析并选题型/难度。
5. 去手写：勾选后点「去手写」，卡片变为「原图 / 去手写」左右对比。
6. 保存：点「保存错题」逐题保存，成功后弹窗提示「已保存 N 道错题」，可「继续拍下一张」回到首页并清空上一张照片。
7. 退出登录：首页右上角「退出」→ 确认后清除 token 回到登录页。

## 7. 已知未验证项

沙箱内没有 DevEco Studio 与 HarmonyOS SDK，本工程**未经过编译与真机运行**，以下内容在落地时需重点验证：

1. 工程能否 Sync / 编译通过（`build-profile.json5`、`hvigorfile.ts`、`module.json5` 的字段按 API 12 规范手写）。
2. 工程未包含 hvigor 包装脚本，首次 Sync 若提示缺少 `hvigorw`，按 IDE 提示生成或用 DevEco 自带工具链构建。
3. `cameraPicker.pick()` 在模拟器上可能不可用（模拟器无相机），需真机验证；用户取消时 `resultCode = -1`，代码按取消处理。
4. 从 `photoAccessHelper` 返回的 `file://media/...` uri 用 `fileIo.openSync` 复制的兼容性；若个别机型读取失败，需要改为 `photoAccessHelper.getAssets` 获取 fd。
5. `http` 的 `multiFormDataList` 上传 multipart 时，文本字段默认 `text/plain` 且未显式声明 charset，后端若强校验编码需微调。
6. RuoYi 的 `/login` 默认开启验证码（`sys.account.captchaEnabled=true`），未关闭时 App 登录会被拦截，见上一节假设 4。
7. `VITE`/`/prod-api` 这类 Web 端基址概念在 App 内不适用，全部由 `BASE_URL` 统一控制。
8. 未实现 token 自动续期、下拉刷新、错题本列表、组卷（后续版本）；token 失效（HTTP 401）时仅清空本地 token 并提示，不自动跳转登录页。
9. 大图（>10MB）上传耗时与后台切题超时（当前上传读取超时 120s）；如后端切题更慢，需调大 `AppConfig.UPLOAD_TIMEOUT`。
10. 页面未做平板/折叠屏专项适配，仅按手机竖屏排版。
11. 应用图标为脚本生成的纯色 PNG（非分层图标），若上架审核要求 layered_image 需替换 `AppScope/resources/base/media/app_icon.png`。

## 8. 代码约定

- 文案全部中文；颜色、圆角集中在 `Theme.ets`，不散落在页面里。
- 不写死账号密码、token、密钥；接口地址只出现在 `AppConfig.BASE_URL`。
- 使用 API 12 可用的接口：`photoAccessHelper.PhotoViewPicker`（未用 API 12 已废弃的 `@ohos.file.picker`）、`cameraPicker`、`http.multiFormDataList`、`preferences`。
