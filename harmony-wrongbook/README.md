# 错题管理 HarmonyOS 客户端（第二版）

固定资产管理系统仓库内的独立鸿蒙工程。第一版完成「登录 → 拍照切题 → 去手写 → 保存」闭环，
第二版补上「错题本 → 组卷 → 试卷（下载/分享）」与首页底部导航。

技术栈：HarmonyOS NEXT、Stage 模型、ArkTS / ArkUI，最低 API 12。
后端 `/wrongbook/**` 的实现目前不在本仓库分支内，客户端按任务给定的接口契约实现；
字段命名与取值约定见第 6 节，标注为「假设」的部分需与后端实现对齐。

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
- 后端返回的图片是相对路径（如 `/profile/wrongbook/xxx.jpg`），由 `common/utils/UrlUtil.ets` 自动拼成 `BASE_URL + /profile/...`；如果后端返回完整 URL 则原样使用。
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
├── hvigorfile.ts / oh-package.json5 / hvigor/
└── entry/
    ├── build-profile.json5 / hvigorfile.ts / oh-package.json5 / obfuscation-rules.txt
    └── src/main/
        ├── module.json5                # 入口 Ability、页面、INTERNET 权限
        ├── ets/
        │   ├── entryability/EntryAbility.ets
        │   ├── pages/
        │   │   ├── Login.ets           # 登录
        │   │   ├── Home.ets            # 首页容器：底部导航（拍照/错题本/试卷）
        │   │   ├── SplitResult.ets     # 切题结果：题块勾选、去手写、保存
        │   │   ├── QuestionDetail.ets  # 错题详情：图片对比、编辑、删除
        │   │   ├── PaperCreate.ets     # 组卷：排序、分值、标题、附答案
        │   │   └── PaperDetail.ets     # 试卷详情：题目列表、下载 PDF/Word、分享、删除
        │   ├── components/
        │   │   ├── PhotoPanel.ets          # 拍照面板（首页 tab1）
        │   │   ├── QuestionListPanel.ets   # 错题本列表（首页 tab2）
        │   │   ├── PaperListPanel.ets      # 试卷列表（首页 tab3）
        │   │   └── TagSelector.ets         # 横向标签选择器
        │   └── common/
        │       ├── constants/AppConfig.ets    # 后端地址、超时、分页大小
        │       ├── constants/Theme.ets        # 颜色与圆角
        │       ├── constants/Options.ets      # 年级/科目/题型/难度（与后端白名单一致）
        │       ├── model/Types.ets            # 接口出入参类型
        │       ├── net/HttpClient.ets         # 统一请求、token 注入、multipart、表单、二进制下载
        │       ├── net/Api.ets                # 全部业务接口封装
        │       ├── store/UserStore.ets        # token 持久化（preferences）
        │       ├── store/SessionStore.ets     # 单次切题会话数据
        │       ├── store/PaperDraftStore.ets  # 组卷草稿（勾选的题目）
        │       ├── store/OptionsStore.ets     # 年级/科目选项（字典 + 学段联动 + 兜底）
        │       └── utils/{ImageUtil,UrlUtil,FileUtil,ShareUtil,Toast}.ets
        └── resources/base/{element,media,profile}
```

## 5. 功能范围

本轮新增：

- **学段联动**：年级按前缀（小学/初中/高中）决定科目集合——小学 3 科、初中 6 科、高中 9 科；
  切换年级后已选科目不在新集合中会自动清空。选项优先取后端字典，取不到用本地兜底列表。
- **错题本**：年级/科目标签筛选 + 关键字搜索 + 上拉自动分页；卡片展示缩略图、题干（为空时显示占位）与标签；勾选题目后可「去组卷」。
- **错题详情**：带笔迹原图与去手写图左右对比、题干、答案、解析；支持编辑（题干/答案/解析/题型/难度）与删除。
- **组卷**：从错题本勾选的题目进入，可上移/下移调整顺序、逐题设分值，填写标题、年级、科目、是否附答案，
  并可设置「题间空白」（无 / 小 10mm / 中 20mm / 大 30mm，默认小），生成后跳转试卷详情展示试卷信息与题目列表。
- **单题空白**：组卷页每道已选题下方可单独设置题间空白（默认 / 无 / 小 10 / 中 20 / 大 30），
  默认「默认」即跟随全局设置；改全局时只有「默认」的题跟着变，单独设过的题保持不变。
  提交时单独设过的题带 `questions[].gap`（整数毫米），跟随全局的题不传该字段。
- **试卷**：试卷列表（分页、删除）、详情、下载 PDF / Word 到应用缓存目录并拉起系统分享面板、删除。
- **首页**：底部导航串起「拍照 / 错题本 / 试卷」，切换 tab 或页面重新显示时自动刷新列表。
- **切题结果页**：只展示切好的题块图片（可查看去手写前后对比），不展示 OCR 识别文字；
  保存错题时 `content` 传空字符串，题干由用户后续在后台管理里补充。

未包含：错题统计图表、批量导入导出、离线缓存、多图连拍。

## 6. 接口对接

后端基址 `BASE_URL`，所有请求自动带 `Authorization: Bearer <token>`（与 RuoYi `Constants.TOKEN_PREFIX` 一致）。

| 功能 | 方法与路径 | 请求 | 使用到的返回 |
| --- | --- | --- | --- |
| 登录 | `POST /login` | JSON `{ username, password }` | 顶层 `token` |
| 字典选项 | `GET /system/dict/data/type/{dictType}` | 路径参数：`wb_grade`、`wb_subject` | `data[]`（取 `dictLabel`） |
| 拍照切题 | `POST /wrongbook/photo/split` | multipart：`file`、`grade`、`subject` | `data.photo`（拍照记录对象）、`data.blocks[]` |
| 去手写 | `POST /wrongbook/photo/deHandwriting` | 表单参数 `imagePath` | 顶层 `imagePath`（兼容 `data.imagePath`） |
| 新增错题 | `POST /wrongbook/question` | JSON `{ grade, subject, content(空串), answer, analysis, questionType, difficulty, originalImage, cleanImage, photoId }` | `code` / `msg` |
| 错题列表 | `GET /wrongbook/question/list` | query `pageNum`、`pageSize`、`grade`、`subject`、`keyword` | `rows[]`、`total` |
| 错题详情 | `GET /wrongbook/question/{questionId}` | 路径参数 | `data`（`WbQuestion`） |
| 修改错题 | `PUT /wrongbook/question` | JSON `WbQuestion`，主键 `questionId` | `code` / `msg` |
| 删除错题 | `DELETE /wrongbook/question/{questionIds}` | 路径参数，可逗号分隔 | `code` / `msg` |
| 组卷 | `POST /wrongbook/paper/generate` | JSON `{ title, grade, subject, includeAnswer("1"/"0"), questionGap(毫米), questions: [{ questionId, sortNo, score, gap? }] }`，`gap` 为单题空白（整数毫米），跟随全局时省略 | `data`（`WbPaper`，含 `paperId`，不含题目明细） |
| 试卷列表 | `GET /wrongbook/paper/list` | query `pageNum`、`pageSize`、`title` | `rows[]`、`total` |
| 试卷详情 | `GET /wrongbook/paper/{paperId}` | 路径参数 | `data`（`WbPaper`，`questions[]` 内每题带 `question` 明细） |
| 下载试卷 | `GET /wrongbook/paper/download/{paperId}?format=pdf\|word` | 需 token（请求头） | 二进制流（pdf / docx） |
| 删除试卷 | `DELETE /wrongbook/paper/{paperIds}` | 路径参数，可逗号分隔 | `code` / `msg` |

实现要点：

- 假设：列表响应按 RuoYi `TableDataInfo` 解析（`rows` + `total`），分页参数 `pageNum` / `pageSize`。
- 假设：错题主键为 `questionId`、试卷主键为 `paperId`、组卷题序字段为 `sortNo`（若后端用 `id` / `sort`，只需改 `Types.ets` 与相关页面取值）。
- 假设：`deHandwriting` 以普通表单参数接收 `imagePath`，客户端用 `application/x-www-form-urlencoded` 提交；若后端收 JSON，改 `Api.deHandwriting` 一处即可。
- 切题返回的 `data.photo` 是拍照记录对象（`photoId`、`imagePath`），保存错题时回传 `photoId`。
- 年级/科目优先取字典（`wb_grade` / `wb_subject` 为假设的字典类型名），拉取失败或返回不合法时退回
  `constants/Options.ets` 的兜底列表；两套取值保持一致，科目始终按学段过滤。
- 保存错题不提交 OCR 文本：`content` 恒为空串，端上只在结果页展示题块图。
- 假设：年级/科目/题型/难度的取值落在后端白名单内，具体文案见下表，对齐后只需改 `constants/Options.ets`。
- 下载走 `http` 的 `ARRAY_BUFFER` 返回类型，同样带 `Authorization` 头；拿到二进制后写入 `context.cacheDir`。
- 分享用 Share Kit：`fileUri.getUriFromPath()` 转应用文件 uri，`systemShare.ShareController` 拉起系统面板。
- 删除失败（例如错题已被试卷引用）时，客户端直接展示后端返回的 `msg`。

### 字段与取值约定

以下取值是客户端约定，后端校验规则需对齐（不一致时只改 `constants/Options.ets`）：

| 项 | 取值 |
| --- | --- |
| 年级 `grade` | 小学一年级 ~ 小学六年级、初中一年级 ~ 初中三年级、高中一年级 ~ 高中三年级 |
| 科目 `subject` | 按学段：小学「语文、数学、英语」；初中「语文、数学、英语、物理、化学、政治」；高中「语文、数学、英语、物理、化学、生物、历史、政治、地理」 |
| 题型 `questionType` | 单选题、多选题、填空题、判断题、解答题、作文题、其他（默认「其他」） |
| 难度 `difficulty` | 简单、中等、困难（默认「中等」） |
| 附答案 `includeAnswer` | `"1"` 附答案，`"0"` 不附答案 |

### 仍需注意

1. 若后端按 RuoYi 习惯给 `/wrongbook/**` 加了 `@PreAuthorize`，需给登录账号分配对应菜单权限，否则返回 403。
2. 登录验证码：`sql/ry_20260417.sql` 的 `sys_config` 里 `sys.account.captchaEnabled` 默认 `true`，本版登录只传账号密码，联调前需要改为 `false`。
3. 下载文件名由客户端拼接（`paper_<id>_<时间戳>.<pdf|docx>`），未解析 `Content-Disposition`；`format=word` 的实际文件后缀需与后端确认。
4. 组卷返回的 `data.paperId` 用于跳转试卷详情；若返回缺失，客户端提示「试卷已生成」后返回上一页。

## 7. 页面与自测路径

1. **登录**：账号密码登录 → 进入首页；再次冷启动直接进首页（token 已落盘）；密码错误展示后端 `msg`。
2. **拍照**（tab1）：先选年级，科目会按学段收窄（如切到「高中一年级」后科目变为 9 科，原科目不在集合内会被清空）；
   拍照/相册 → 预览 → 「上传并切题」→ 切题结果页只显示题块图片。默认全选，可逐题勾选、
   补充答案解析、去手写（原图/去手写左右对比）、保存（`content` 为空）；保存成功可「继续拍下一张」。
3. **错题本**（tab2）：切换年级/科目标签或输入关键字后点「搜索」；列表上拉到底自动加载下一页；
   点卡片进入详情；勾选若干题后底部出现「已选 N 题 / 去组卷」。
4. **错题详情**：查看原图与去手写对比、题干、答案、解析；点「编辑」修改题干/答案/解析与题型难度，
   「保存」调用 PUT；「删除这道错题」二次确认后删除并返回（被试卷引用时展示后端提示）。
5. **组卷**：错题本勾选 →「去组卷」→ 填标题、选年级科目、设置是否附答案 → 逐题改分值、
   用 ↑/↓ 调整顺序（总分实时汇总）→ 需要时按题设置「题间空白」（默认跟随上面的全局值）→「生成试卷」→ 跳转试卷详情。
6. **试卷**（tab3）：列表分页；点卡片进详情；详情底部「下载 PDF / 下载 Word」→ 下载到缓存后拉起系统分享；
   详情右上「删除」二次确认后删除并返回。
7. **退出登录**：首页右上角「退出」→ 确认后清除 token 回到登录页。

## 8. 分享能力依赖

- **Share Kit**：`import { systemShare } from '@kit.ShareKit'`，使用 `systemShare.SharedData` 与
  `systemShare.ShareController.show(context, options)` 拉起系统分享面板（起始版本 API 11，API 12 可用）。
- **Core File Kit**：`fileUri.getUriFromPath()` 把应用沙箱文件转成可分享的应用文件 uri。
- **ArkData**：`uniformTypeDescriptor` 提供 utd 类型（`PDF`、`WORDPROCESSINGML_DOCUMENT`）。
- 权限：分享与系统 Picker 均不需要额外权限，工程只声明 `ohos.permission.INTERNET`。

## 9. 真机联调步骤

1. 后端启动 `fas-admin`（8080），MySQL / Redis 就绪；把 `sys.account.captchaEnabled` 改为 `false`。
2. 执行 `sql/wb_init.sql` 初始化错题表；确认当前分支已包含 `fas-wrongbook` 模块。
3. 在系统管理 → 角色里给登录账号勾选错题拍照、错题管理、组卷、试卷下载/删除等菜单权限（对应 `wb:*` 权限串）。
4. 手机与电脑连同一 Wi-Fi，改 `AppConfig.BASE_URL` 为电脑局域网 IP。
5. DevEco 打开工程 → Sync → 自动签名 → Run 到真机。
6. 依次验证：登录 → 拍照切题 → 保存 → 错题本出现该题 → 详情编辑/删除（未被引用时）→ 勾选组卷 → 试卷列表 → 下载 PDF → 分享。
7. 关注 HiLog 中 `WrongBook` 标签与后端访问日志，核对请求体字段（重点：`questionId`、`paperId`、`includeAnswer`、`sortNo`）。
8. 若下载失败，确认响应是二进制流而非 JSON 错误体（403 时多为权限缺失）。

## 10. 已知未验证项

沙箱内没有 DevEco Studio 与 HarmonyOS SDK，本工程**未经过编译与真机运行**，以下内容需重点验证：

1. 工程能否 Sync / 编译通过（`build-profile.json5`、`hvigorfile.ts`、`module.json5` 按 API 12 规范手写）。
2. 后端 `/wrongbook/**` 不在本仓库分支，`questionId` / `paperId` / `sortNo` / `includeAnswer` / `questions[].gap` / 试卷明细嵌套 `question` / 下载文件格式均为按契约推断，需与后端实现核对。
3. 字典类型名 `wb_grade` / `wb_subject` 为假设值；若字典不存在或 `dictLabel` 不是「小学一年级」「语文」这类文案，
   客户端会自动回退到本地兜底列表（`constants/Options.ets`），此时学段联动仍然可用。
4. 工程未包含 hvigor 包装脚本，首次 Sync 若提示缺少 `hvigorw`，按 IDE 提示生成或用 DevEco 自带工具链构建。
5. `cameraPicker.pick()` 在模拟器上可能不可用；用户取消时 `resultCode = -1`，代码按取消处理。
6. Picker 返回的 `file://media/...` uri 用 `fileIo.openSync` 复制的兼容性；个别机型读取失败需改用 `photoAccessHelper.getAssets` 取 fd。
7. `http` 的 `multiFormDataList` 上传 multipart 时，文本字段默认 `text/plain` 且未显式声明 charset；若后端出现年级/科目乱码需改为带 charset 的写法。
8. RuoYi 的 `/login` 默认开启验证码，未关闭时 App 登录会被拦截，见第 6 节。
9. 分享面板在真机上的表现（`systemShare` 类型匹配、目标应用接收）未验证。
10. 二进制下载大小限制与超时（当前读取超时 120s），超大试卷需调大 `AppConfig.UPLOAD_TIMEOUT`。
11. 列表上拉加载依赖 `List.onReachEnd`，数据不足一屏时不会触发；此时可用搜索/切换标签刷新。
12. 底部导航切换 tab 会触发两个列表面板各刷新一次（`tick` 递增），未做请求去抖。
13. 从详情页返回列表会重新加载并清空勾选（`reload` 时 `selectedItems` 置空），如需保留勾选需把选择状态上提。
14. 未实现 token 自动续期；token 失效（HTTP 401）时仅清空本地 token 并提示，不自动跳转登录页。
15. 页面未做平板/折叠屏专项适配；应用图标为脚本生成的纯色 PNG（非分层图标）。

## 11. 代码约定

- 文案全部中文；颜色、圆角集中在 `Theme.ets`，不散落在页面里。
- 不写死账号密码、token、密钥；接口地址只出现在 `AppConfig.BASE_URL`。
- 使用 API 12 可用接口：`photoAccessHelper.PhotoViewPicker`（未用 API 12 已废弃的 `@ohos.file.picker`）、
  `cameraPicker`、`http.multiFormDataList`、`preferences`、`systemShare`。
- 列表页统一 `pageNum` / `pageSize` 分页，空结果与加载中都有占位提示。
