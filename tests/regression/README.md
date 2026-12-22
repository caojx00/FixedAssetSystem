# 资产多图回归测试脚本

本目录是 FixedAssetSystem「资产多图」改动的回归测试资产，独立于业务代码，可直接在仓库中运行。

## 目录结构

```
tests/regression/
├── api_regression.py     # 接口级回归（Python3 标准库，无第三方依赖）
├── ui_regression.mjs     # 前端交互回归（Node + puppeteer-core，CDP 驱动 Chrome）
├── package.json          # UI 用例依赖（仅 puppeteer-core）
├── results/              # 执行产物：latest.md / latest.json / ui/ 截图
├── 回归测试报告.md        # 用例文档 + 实际结果 + 缺陷清单
└── README.md             # 本文件
```

## 环境要求

| 组件 | 版本/说明 |
| --- | --- |
| 后端 | JDK 17、Maven 3.9+，端口 8080；数据库 MySQL、缓存 Redis 需已启动 |
| 前端（仅 UI 用例） | Node 18+（实测 22），dev server 端口可自定义（默认配置为 80，非 root 建议 `--port 8081`） |
| 浏览器（仅 UI 用例） | Chrome 开启远程调试端口（如 `--remote-debugging-port=9222`） |
| Python | 3.8+，仅用标准库（urllib/json/threading/subprocess） |

后端启动时用启动参数覆盖数据源、Redis 与上传目录，**不要修改 `application*.yml`**：

```bash
java -jar fas-admin/target/fas-admin.jar \
  --spring.datasource.druid.master.url="jdbc:mysql://127.0.0.1:3306/fas?useUnicode=true&characterEncoding=utf8&zeroDateTimeBehavior=convertToNull&useSSL=false&serverTimezone=GMT%2B8&allowPublicKeyRetrieval=true" \
  --spring.datasource.druid.master.username=root \
  --spring.datasource.druid.master.password='<你的密码>' \
  --spring.data.redis.host=127.0.0.1 --spring.data.redis.port=6379 --spring.data.redis.password= \
  --ruoyi.profile=/path/to/uploadPath
```

登录验证码需在 `sys_config` 中关闭（`sys.account.captchaEnabled=false`），脚本使用 `admin/admin123` 登录。

## 一、接口回归 `api_regression.py`

```bash
cd tests/regression
python3 api_regression.py
```

可选环境变量：

| 变量 | 默认值 | 说明 |
| --- | --- | --- |
| `FAS_BASE_URL` | `http://127.0.0.1:8080` | 后端地址 |
| `FAS_USER` / `FAS_PASSWORD` | `admin` / `admin123` | 登录账号 |
| `FAS_MYSQL_BIN` | 空 | mysql 客户端路径；设置后启用库级断言（级联删除、清空是否落库） |
| `FAS_MYSQL_CNF` | 空 | mysql 客户端 `--defaults-file` 参数 |
| `FAS_MYSQL_USER` / `FAS_MYSQL_PASSWORD` / `FAS_MYSQL_DB` | `root` / 空 / `fas` | 数据库连接信息（只执行只读 SQL） |

启用库级断言的例子：

```bash
FAS_MYSQL_BIN=/usr/bin/mysql FAS_MYSQL_USER=root FAS_MYSQL_PASSWORD='******' python3 api_regression.py
```

输出：

- 控制台：逐条用例 PASS/FAIL 与统计；
- `results/latest.md`：用例步骤、预期、实际结果、结论（可直接作为用例文档附件）；
- `results/latest.json`：机器可读结果，便于接入流水线。

退出码：全部通过为 0，存在失败为 1。

用例均为自造数：每个用例新建自己的资产并在结束时清理（`AUTH-04` 的测试角色/用户同样会清理），
不会改动既有资产数据（基线资产 `TEST-IMG-001` 仅用于无权限用户的鉴权校验）。

## 二、前端交互回归 `ui_regression.mjs`

```bash
cd tests/regression
npm install                 # 首次执行，仅安装 puppeteer-core
FAS_UI_URL=http://localhost:8081 node ui_regression.mjs
```

前置条件：

1. 后端已启动（同上）；
2. 前端 dev server 已启动，例如 `cd fas-vue3 && npx vite --port 8081 --strictPort`；
3. Chrome 已开启远程调试端口，脚本默认连接 `http://127.0.0.1:9222`（可用 `FAS_CHROME_URL` 覆盖）。

用例动作：接口造数（新建资产）→ 浏览器登录 → 资产列表点“修改” → 上传 2 张图片 →
拖拽把第 2 张排到第 1 张之前 → 保存 → 接口校验落库顺序 → 打开“详情”抽屉校验图片回填顺序 → 清理数据。

拖拽使用 CDP 拖拽拦截（`page.setDragInterception(true)` + `page.mouse.dragAndDrop`），
以缩略图 `<img>` 为拖拽起点，等价于用户按住图片拖动，可真实触发 Sortable.js 的 HTML5 拖拽。

产物：`results/ui/latest.json` 与 `results/ui/asset-image-ui-detail.png` 截图；退出码同上。

## 三、只跑某类用例

脚本按 `IMG-*`（多图）、`BASE-*`（资产基础）、`AUTH-*`（鉴权权限）编号，
如需只跑某一类，可临时在 `api_regression.py` 的 `main()` 循环里按 `meta["id"]` 过滤，或直接复制对应函数单独调用。
