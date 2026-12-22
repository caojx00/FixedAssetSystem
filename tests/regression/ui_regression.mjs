#!/usr/bin/env node
/**
 * FixedAssetSystem「资产多图」前端交互回归
 *
 * 覆盖一条端到端 UI 用例：
 *   新建资产（API 造数）→ 浏览器登录 → 资产列表点“修改” → 上传 2 张图片
 *   → 拖拽把第 2 张排到第 1 张前 → 保存 → API 校验落库顺序 → 打开“详情”抽屉校验图片回填顺序
 *
 * 依赖：puppeteer-core（npm install），运行中的前端 dev server 与后端服务，
 * 以及一个已开启远程调试端口的 Chrome。
 * 运行方式见同目录 README.md。
 */

import fs from 'node:fs'
import os from 'node:os'
import path from 'node:path'
import { fileURLToPath } from 'node:url'
import puppeteer from 'puppeteer-core'

const HERE = path.dirname(fileURLToPath(import.meta.url))
const OUT_DIR = path.join(HERE, 'results', 'ui')

const API_BASE = (process.env.FAS_BASE_URL || 'http://127.0.0.1:8080').replace(/\/$/, '')
const UI_BASE = (process.env.FAS_UI_URL || 'http://localhost:8081').replace(/\/$/, '')
const CDP_URL = process.env.FAS_CHROME_URL || 'http://127.0.0.1:9222'
const USER = process.env.FAS_USER || 'admin'
const PASSWORD = process.env.FAS_PASSWORD || 'admin123'

const PNG_BYTES = Buffer.from(
  'iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAAC0lEQVR42mNkAAIAAAoAAv/lxKUAAAAASUVORK5CYII=',
  'base64'
)

function log(...args) {
  console.log(...args)
}

function assert(cond, msg) {
  if (!cond) {
    throw new Error(msg)
  }
}

async function api(method, urlPath, body, token) {
  const headers = {}
  if (body !== undefined) {
    headers['Content-Type'] = 'application/json;charset=UTF-8'
  }
  if (token) {
    headers.Authorization = 'Bearer ' + token
  }
  const resp = await fetch(API_BASE + urlPath, {
    method,
    headers,
    body: body === undefined ? undefined : JSON.stringify(body)
  })
  const text = await resp.text()
  try {
    return JSON.parse(text)
  } catch (e) {
    return { _raw: text, httpStatus: resp.status }
  }
}

function uniqueCode(prefix) {
  const now = new Date()
  const stamp =
    String(now.getMonth() + 1).padStart(2, '0') +
    String(now.getDate()).padStart(2, '0') +
    String(now.getHours()).padStart(2, '0') +
    String(now.getMinutes()).padStart(2, '0') +
    String(now.getSeconds()).padStart(2, '0')
  return prefix + stamp + String(Math.floor(Math.random() * 9000) + 1000)
}

async function apiLogin() {
  const res = await api('POST', '/login', { username: USER, password: PASSWORD })
  assert(res.code === 200 && res.token, '接口登录失败：' + JSON.stringify(res))
  return res.token
}

async function createAsset(token) {
  const code = uniqueCode('UIREG')
  const payload = {
    orgName: '回归测试机构',
    location: '回归测试位置',
    assetCategory: 'IT类',
    assetType: '办公设备类',
    assetName: '前端回归资产-' + code,
    assetCode: code,
    brandModel: 'UI-REG',
    purchaseDate: '2026-01-01',
    purchasePrice: 88.0,
    originalValue: 188.0,
    assetStatus: '在用',
    remark: '前端交互回归脚本创建'
  }
  const res = await api('POST', '/fixmanage/asset', payload, token)
  assert(res.code === 200, '新增测试资产失败：' + JSON.stringify(res))
  const list = await api('GET', `/fixmanage/asset/list?pageNum=1&pageSize=20&assetCode=${encodeURIComponent(code)}`, undefined, token)
  const row = (list.rows || []).find(r => r.assetCode === code)
  assert(row, '新增后列表未查到测试资产')
  return { assetId: row.assetId, code }
}

async function assetImages(token, assetId) {
  const res = await api('GET', `/fixmanage/asset/image/list/${assetId}`, undefined, token)
  assert(res.code === 200, '查询图片列表失败：' + JSON.stringify(res))
  return res.data || []
}

async function deleteAsset(token, assetId) {
  await api('DELETE', `/fixmanage/asset/${assetId}`, undefined, token)
}

/** 取当前可见对话框的句柄（多个 el-dialog 时只取 display 可见的那个） */
/** 取当前可见对话框的句柄（多个 el-dialog 时只取 display 可见的那个） */
async function visibleDialog(page) {
  const handle = await page.evaluateHandle(() => {
    return [...document.querySelectorAll('.el-dialog')].find(el => el.offsetParent !== null) || null
  })
  const el = handle.asElement()
  assert(el, '页面上没有可见的对话框')
  return el
}

/** 先全选清空再输入，避免登录页自动填充导致内容拼接 */
async function fillInput(page, selector, value) {
  await page.click(selector, { clickCount: 3 })
  await page.keyboard.down('Control')
  await page.keyboard.press('KeyA')
  await page.keyboard.up('Control')
  await page.keyboard.press('Backspace')
  await page.type(selector, value)
}

function writePngs() {
  const dir = fs.mkdtempSync(path.join(os.tmpdir(), 'fas-ui-'))
  const files = [
    path.join(dir, `ui_reg_a_${Date.now()}.png`),
    path.join(dir, `ui_reg_b_${Date.now() + 1}.png`)
  ]
  files.forEach(f => fs.writeFileSync(f, PNG_BYTES))
  return files
}

/** 读取可见对话框内上传列表的图片文件名顺序 */
async function uploadOrder(page) {
  return page.evaluate(() => {
    const dialog = [...document.querySelectorAll('.el-dialog')].find(el => el.offsetParent !== null)
    if (!dialog) return []
    return [...dialog.querySelectorAll('.el-upload-list__item img')].map(img =>
      (img.getAttribute('src') || '').split('/').pop()
    )
  })
}

/**
 * 把第 fromIdx 张图片拖到第 toIdx 张位置。
 * 组件使用 Sortable.js 的原生 HTML5 拖拽，必须由浏览器真正发起拖拽：这里用 CDP 拖拽拦截，
 * 以缩略图 <img> 作为拖拽起点（与用户按住图片拖动的行为一致）。
 */
async function dragUploadItem(page, fromIdx, toIdx) {
  const rects = await page.evaluate(() => {
    const dialog = [...document.querySelectorAll('.el-dialog')].find(el => el.offsetParent !== null)
    if (!dialog) throw new Error('对话框不可见')
    return [...dialog.querySelectorAll('.el-upload-list__item img')].map(img => {
      const r = img.getBoundingClientRect()
      return { x: r.x, y: r.y, w: r.width, h: r.height }
    })
  })
  assert(rects[fromIdx] && rects[toIdx], '拖拽所需的缩略图不存在')
  await page.setDragInterception(true)
  const drag = page.mouse.dragAndDrop(
    { x: rects[fromIdx].x + rects[fromIdx].w / 2, y: rects[fromIdx].y + rects[fromIdx].h / 2 },
    { x: rects[toIdx].x + 10, y: rects[toIdx].y + rects[toIdx].h / 2 },
    { delay: 150 }
  )
  // 拖拽在极少数情况下可能一直等待 dragIntercepted 事件，超时后继续由断言判定结果
  const timeout = new Promise(resolve => setTimeout(() => resolve('timeout'), 10000))
  await Promise.race([drag.then(() => 'done'), timeout])
  await new Promise(resolve => setTimeout(resolve, 800))
}

async function main() {
  fs.mkdirSync(OUT_DIR, { recursive: true })
  const startedAt = new Date().toISOString()
  const evidence = { uiUrl: UI_BASE, apiBase: API_BASE, steps: [] }
  const token = await apiLogin()
  const { assetId, code } = await createAsset(token)
  const [fileA, fileB] = writePngs()
  // 服务端会保留原文件名并追加时间戳，例如 ui_reg_a_xxx.png -> ui_reg_a_xxx_20261222....png，
  // 因此用去掉扩展名的主干做匹配
  const stemA = path.basename(fileA, '.png')
  const stemB = path.basename(fileB, '.png')
  let browser
  let page
  try {
    browser = await puppeteer.connect({ browserURL: CDP_URL, defaultViewport: null })
    page = await browser.newPage()
    await page.setViewport({ width: 1440, height: 900 })
    page.on('pageerror', err => log('[页面脚本错误]', err.message))

    // 1. 打开登录页（若已有会话会直接跳转首页）
    await page.goto(UI_BASE + '/login', { waitUntil: 'networkidle2', timeout: 60000 })
    if (page.url().includes('/login')) {
      await page.waitForSelector('input[placeholder="账号"]', { timeout: 30000 })
      // 登录页可能记住上次账号/密码，先清空再输入，避免拼接成 adminadmin
      await fillInput(page, 'input[placeholder="账号"]', USER)
      await fillInput(page, 'input[placeholder="密码"]', PASSWORD)
      await Promise.all([
        page.waitForFunction(() => !location.pathname.includes('/login'), { timeout: 60000 }),
        page.evaluate(() => {
          const btn = [...document.querySelectorAll('button')].find(b => b.innerText.replace(/\s/g, '') === '登录')
          if (!btn) throw new Error('未找到登录按钮')
          btn.click()
        })
      ])
    }
    evidence.steps.push('浏览器登录成功，当前地址：' + page.url())
    log('登录成功：' + page.url())

    // 2. 进入资产管理列表（列表按 asset_id 倒序，新建资产在首行）
    await page.goto(UI_BASE + '/fixmanage/asset', { waitUntil: 'networkidle2', timeout: 60000 })
    await page.waitForFunction(() => document.querySelectorAll('.el-table__row').length > 0, { timeout: 60000 })
    const rowText = await page.evaluate(() => document.querySelectorAll('.el-table__row')[0].innerText)
    assert(rowText.includes(code), `列表首行不是本次测试资产（期望包含 ${code}，实际 ${rowText.replace(/\n/g, ' | ')}）`)

    // 3. 点击“修改”，打开编辑对话框
    await page.evaluate(() => {
      const row = document.querySelectorAll('.el-table__row')[0]
      const btn = [...row.querySelectorAll('button')].find(b => b.innerText.replace(/\s/g, '') === '修改')
      if (!btn) throw new Error('未找到修改按钮')
      btn.click()
    })
    await page.waitForFunction(() => {
      const dialog = [...document.querySelectorAll('.el-dialog')].find(el => el.offsetParent !== null)
      return dialog && dialog.innerText.includes('修改固定资产')
    }, { timeout: 30000 })
    evidence.steps.push('已打开“修改固定资产”对话框')
    log('已打开修改对话框')

    // 4. 通过对话框内的 file input 上传 2 张图片
    const dialog = await visibleDialog(page)
    const input = await dialog.$('input[type="file"]')
    assert(input, '编辑对话框内未找到图片上传 input')
    await input.uploadFile(fileA, fileB)
    // 等到两张图片都上传完成：列表项数量正好 2、全部 is-success、且预览图不再是 blob
    await page.waitForFunction(
      names => {
        const dlg = [...document.querySelectorAll('.el-dialog')].find(el => el.offsetParent !== null)
        if (!dlg) return false
        const items = [...dlg.querySelectorAll('.el-upload-list__item')]
        if (items.length !== names.length) return false
        return items.every(item => {
          if (!item.classList.contains('is-success')) return false
          const src = item.querySelector('img')?.getAttribute('src') || ''
          return !src.startsWith('blob:') && names.some(n => src.includes(n))
        })
      },
      { timeout: 60000 },
      [stemA, stemB]
    )
    const orderAfterUpload = await uploadOrder(page)
    evidence.steps.push('上传后上传框内顺序：' + orderAfterUpload.join(' , '))
    log('上传后顺序：', orderAfterUpload.join(' , '))

    // 5. 拖拽：把第 2 张拖到第 1 张之前
    await dragUploadItem(page, 1, 0)
    const orderAfterDrag = await uploadOrder(page)
    evidence.steps.push('拖拽后上传框内顺序：' + orderAfterDrag.join(' , '))
    log('拖拽后顺序：', orderAfterDrag.join(' , '))

    // 6. 保存
    await page.evaluate(() => {
      const dlg = [...document.querySelectorAll('.el-dialog')].find(el => el.offsetParent !== null)
      const btn = [...dlg.querySelectorAll('.el-dialog__footer button')].find(b => b.innerText.replace(/\s/g, '') === '确定')
      if (!btn) throw new Error('未找到确定按钮')
      btn.click()
    })
    await page.waitForFunction(() => ![...document.querySelectorAll('.el-dialog')].some(el => el.offsetParent !== null), { timeout: 30000 })
    evidence.steps.push('保存成功，对话框已关闭')
    log('保存成功')

    // 7. API 校验落库顺序
    const images = await assetImages(token, assetId)
    const apiNames = images.map(i => i.imageUrl.split('/').pop())
    evidence.steps.push('接口返回图片顺序：' + apiNames.join(' , ') + '，sortNo=' + images.map(i => i.sortNo).join(','))
    assert(images.length === 2, '保存后图片数量期望 2，实际 ' + images.length)
    assert(apiNames[0].includes(stemB) && apiNames[1].includes(stemA),
      `拖拽排序未落库：期望 [${stemB}, ${stemA}]，实际 [${apiNames.join(', ')}]`)
    assert(images[0].sortNo === 1 && images[1].sortNo === 2, '排序序号期望 [1,2]，实际 ' + images.map(i => i.sortNo).join(','))
    assert(orderAfterDrag[0].includes(stemB), '上传框内拖拽未生效：' + orderAfterDrag.join(' , '))

    // 8. 打开“详情”抽屉，校验图片回填顺序
    await page.evaluate(() => {
      const row = document.querySelectorAll('.el-table__row')[0]
      const btn = [...row.querySelectorAll('button')].find(b => b.innerText.replace(/\s/g, '') === '详情')
      if (!btn) throw new Error('未找到详情按钮')
      btn.click()
    })
    await page.waitForFunction(() => {
      const drawer = [...document.querySelectorAll('.el-drawer')].find(el => el.offsetParent !== null)
      return drawer && drawer.querySelectorAll('.asset-image').length >= 2
    }, { timeout: 30000 })
    const detailOrder = await page.evaluate(() => {
      const drawer = [...document.querySelectorAll('.el-drawer')].find(el => el.offsetParent !== null)
      return [...drawer.querySelectorAll('.asset-image img')].map(img => (img.getAttribute('src') || '').split('/').pop())
    })
    evidence.steps.push('详情抽屉图片顺序：' + detailOrder.join(' , '))
    assert(detailOrder.length === 2, '详情抽屉图片数量期望 2，实际 ' + detailOrder.length)
    assert(detailOrder[0].includes(stemB) && detailOrder[1].includes(stemA),
      `详情回填顺序不符：期望 [${stemB}, ${stemA}]，实际 [${detailOrder.join(', ')}]`)

    const shot = path.join(OUT_DIR, 'asset-image-ui-detail.png')
    await page.screenshot({ path: shot, fullPage: false })
    evidence.screenshot = shot
    log('详情抽屉顺序：', detailOrder.join(' , '))
    log('截图：', shot)

    evidence.result = 'PASS'
    evidence.detail = {
      assetId,
      assetCode: code,
      orderAfterUpload,
      orderAfterDrag,
      apiOrder: apiNames,
      detailOrder
    }
  } catch (err) {
    evidence.result = 'FAIL'
    evidence.error = err.message
    if (page) {
      try {
        const shot = path.join(OUT_DIR, 'asset-image-ui-fail.png')
        await page.screenshot({ path: shot, fullPage: false })
        evidence.screenshot = shot
      } catch (e) {
        /* ignore */
      }
    }
    throw err
  } finally {
    try {
      if (page) await page.close()
    } catch (e) {
      /* ignore */
    }
    try {
      if (browser) await browser.disconnect()
    } catch (e) {
      /* ignore */
    }
    await deleteAsset(token, assetId)
    evidence.finishedAt = new Date().toISOString()
    evidence.startedAt = startedAt
    fs.writeFileSync(path.join(OUT_DIR, 'latest.json'), JSON.stringify(evidence, null, 2))
  }
}

main()
  .then(() => {
    log('\nUI 用例结果：PASS')
    process.exit(0)
  })
  .catch(err => {
    log('\nUI 用例结果：FAIL - ' + err.message)
    process.exit(1)
  })
