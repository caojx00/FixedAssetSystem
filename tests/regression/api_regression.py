#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
FixedAssetSystem「资产多图」回归测试脚本（仅依赖 Python3 标准库）

覆盖范围：
  IMG-*  资产多图：上传、新建带图、详情顺序、排序、单张删除、追加、全量覆盖、清空、非法地址、级联删除
  BASE-* 资产台账基础回归：必填校验、列表、修改、唯一校验、删除
  AUTH-* 鉴权与权限隔离

运行方式见同目录 README.md。脚本只通过 HTTP 接口与（可选的）只读 SQL 访问系统，
不修改业务代码，也不依赖仓库内的任何测试框架。
"""

from __future__ import annotations

import base64
import datetime
import json
import os
import random
import string
import subprocess
import sys
import urllib.error
import urllib.parse
import urllib.request

BASE_URL = os.environ.get("FAS_BASE_URL", "http://127.0.0.1:8080").rstrip("/")
USERNAME = os.environ.get("FAS_USER", "admin")
PASSWORD = os.environ.get("FAS_PASSWORD", "admin123")

# 可选：用于库级断言（级联删除、清空是否落到库里）
MYSQL_BIN = os.environ.get("FAS_MYSQL_BIN", "")
MYSQL_CNF = os.environ.get("FAS_MYSQL_CNF", "")
MYSQL_USER = os.environ.get("FAS_MYSQL_USER", "root")
MYSQL_PASSWORD = os.environ.get("FAS_MYSQL_PASSWORD", "")
MYSQL_DB = os.environ.get("FAS_MYSQL_DB", "fas")

# 1x1 PNG，用于上传接口
PNG_BYTES = base64.b64decode(
    "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAAC0lEQVR42mNkAAIAAAoAAv/lxKUAAAAASUVORK5CYII="
)


class CaseFail(AssertionError):
    """用例断言失败"""


class CaseSkip(Exception):
    """用例跳过（环境能力不足，不计为失败）"""


def check(cond, msg):
    if not cond:
        raise CaseFail(msg)


# --------------------------------------------------------------------------
# HTTP 基础封装
# --------------------------------------------------------------------------

def http(method, path, body=None, token=None, headers=None, query=None, raw=False):
    url = BASE_URL + path
    if query:
        url += "?" + urllib.parse.urlencode(query)
    data = None
    hdrs = dict(headers or {})
    if body is not None:
        if isinstance(body, (dict, list)):
            data = json.dumps(body, ensure_ascii=False).encode("utf-8")
            hdrs.setdefault("Content-Type", "application/json;charset=UTF-8")
        elif isinstance(body, bytes):
            data = body
    if token:
        hdrs["Authorization"] = "Bearer " + token
    req = urllib.request.Request(url, data=data, headers=hdrs, method=method)
    try:
        with urllib.request.urlopen(req, timeout=30) as resp:
            content = resp.read()
            status = resp.status
    except urllib.error.HTTPError as e:
        content = e.read()
        status = e.code
    if raw:
        return status, content
    text = content.decode("utf-8", "replace")
    try:
        return status, json.loads(text)
    except ValueError:
        return status, {"_raw": text}


def db_rows(sql):
    """执行只读 SQL，返回二维字符串数组；环境未配置时返回 None（调用方应跳过库级断言）"""
    if not MYSQL_BIN:
        return None
    cmd = [MYSQL_BIN]
    if MYSQL_CNF:
        cmd.append("--defaults-file=" + MYSQL_CNF)
    cmd += ["-u" + MYSQL_USER, "-p" + MYSQL_PASSWORD, "-N", "-B", "-e", sql, MYSQL_DB]
    proc = subprocess.run(cmd, capture_output=True, text=True, timeout=60)
    if proc.returncode != 0:
        raise CaseSkip("数据库校验不可用：" + proc.stderr.strip().splitlines()[-1:][0] if proc.stderr.strip() else "mysql 执行失败")
    return [line.split("\t") for line in proc.stdout.strip().splitlines() if line.strip()]


def db_scalar(sql):
    rows = db_rows(sql)
    if rows is None:
        return None
    return rows[0][0] if rows else None


# --------------------------------------------------------------------------
# 业务封装
# --------------------------------------------------------------------------

class Ctx:
    def __init__(self):
        self.token = None
        self.created_assets = []
        self.created_user = None
        self.created_role = None
        self.upload_seq = 0

    def api(self, method, path, body=None, token="__default__", raw=False, query=None):
        if token == "__default__":
            token = self.token
        return http(method, path, body, token=token, raw=raw, query=query)

    def login(self, username=None, password=None):
        st, body = http("POST", "/login", {"username": username or USERNAME, "password": password or PASSWORD})
        check(st == 200 and body.get("code") == 200 and body.get("token"), "登录失败: http=%s body=%s" % (st, body))
        return body["token"]

    def unique_code(self, prefix="REG"):
        return "%s%s%s" % (prefix, datetime.datetime.now().strftime("%m%d%H%M%S"), "".join(random.choices(string.digits, k=4)))

    def upload_image(self, tag="img"):
        """调用 /common/upload 上传一张小图，返回 (fileName相对路径, url绝对地址, 原始文件名)"""
        self.upload_seq += 1
        filename = "reg_%s_%d_%d.png" % (tag, int(datetime.datetime.now().timestamp()), self.upload_seq)
        boundary = "----FasRegBoundary" + "".join(random.choices(string.hexdigits, k=16))
        parts = []
        parts.append(("--" + boundary + "\r\n").encode())
        parts.append(('Content-Disposition: form-data; name="file"; filename="%s"\r\n' % filename).encode())
        parts.append(b"Content-Type: image/png\r\n\r\n")
        parts.append(PNG_BYTES)
        parts.append(("\r\n--" + boundary + "--\r\n").encode())
        payload = b"".join(parts)
        st, body = http("POST", "/common/upload", payload, token=self.token,
                        headers={"Content-Type": "multipart/form-data; boundary=" + boundary})
        check(st == 200 and body.get("code") == 200, "上传图片失败: http=%s body=%s" % (st, body))
        return body["fileName"], body["url"], filename

    def find_asset_id(self, asset_code):
        st, body = self.api("GET", "/fixmanage/asset/list", query={"pageNum": 1, "pageSize": 50, "assetCode": asset_code})
        check(st == 200 and body.get("code") == 200, "列表查询失败: http=%s body=%s" % (st, body))
        for row in body.get("rows", []):
            if row.get("assetCode") == asset_code:
                return row.get("assetId")
        return None

    def create_asset(self, images=None, track=True, **overrides):
        code = overrides.pop("assetCode", None) or self.unique_code()
        payload = {
            "orgName": "回归测试机构",
            "location": "回归测试位置",
            "assetCategory": "IT类",
            "assetType": "办公设备类",
            "assetName": "回归资产-" + code,
            "assetCode": code,
            "brandModel": "REG-MODEL",
            "purchaseDate": "2026-01-01",
            "purchasePrice": 100.00,
            "originalValue": 200.00,
            "assetStatus": "在用",
            "remark": "自动化回归脚本创建",
        }
        payload.update(overrides)
        if images is not None:
            payload["images"] = images
        st, body = self.api("POST", "/fixmanage/asset", payload)
        check(st == 200 and body.get("code") == 200, "新增资产失败: http=%s body=%s" % (st, body))
        asset_id = self.find_asset_id(code)
        check(asset_id is not None, "新增后列表中未查到资产 assetCode=%s" % code)
        if track:
            self.created_assets.append(asset_id)
        return asset_id, code

    def detail(self, asset_id):
        st, body = self.api("GET", "/fixmanage/asset/%s" % asset_id)
        check(st == 200 and body.get("code") == 200, "查询资产详情失败: http=%s body=%s" % (st, body))
        return body.get("data") or {}

    def images(self, asset_id):
        return self.detail(asset_id).get("images") or []

    def image_list(self, asset_id):
        st, body = self.api("GET", "/fixmanage/asset/image/list/%s" % asset_id)
        check(st == 200 and body.get("code") == 200, "查询图片列表失败: http=%s body=%s" % (st, body))
        return body.get("data") or []

    def delete_asset(self, asset_id):
        st, body = self.api("DELETE", "/fixmanage/asset/%s" % asset_id)
        check(st == 200 and body.get("code") == 200, "删除资产失败: http=%s body=%s" % (st, body))
        if asset_id in self.created_assets:
            self.created_assets.remove(asset_id)


def urls_of(images):
    return [item.get("imageUrl") for item in images]


def sort_nos_of(images):
    return [item.get("sortNo") for item in images]


CASES = []


def case(cid, title, steps, expected):
    def wrapper(func):
        CASES.append({"id": cid, "title": title, "steps": steps.strip(), "expected": expected.strip(), "func": func})
        return func
    return wrapper


# --------------------------------------------------------------------------
# 资产多图用例
# --------------------------------------------------------------------------

@case("IMG-01", "/common/upload 上传单张图片",
      """
1. 登录获取 token
2. POST /common/upload 上传 1x1 PNG
3. 用返回的 fileName 判断前缀，并用返回的 url 匿名访问""",
      "返回 code=200；fileName 以 /profile/ 开头；url 可匿名访问（HTTP 200）")
def case_img_01(ctx):
    rel, url, name = ctx.upload_image("single")
    check(rel.startswith("/profile/"), "fileName 未以 /profile/ 开头: %s" % rel)
    check(url.endswith(rel), "url 与 fileName 不匹配: url=%s fileName=%s" % (url, rel))
    st, content = http("GET", rel, raw=True) if rel.startswith("/") else (0, b"")
    check(st == 200 and len(content) > 0, "上传后的图片无法匿名访问: http=%s" % st)
    return "fileName=%s；url=%s；匿名 GET %s → HTTP %s，字节数=%d" % (rel, url, rel, st, len(content))


@case("IMG-02", "新建资产同时保存多张图片（含名称缺省规则）",
      """
1. 上传 2 张图片
2. POST /fixmanage/asset，images=[{imageUrl:图1,imageName:"图片A"},{imageUrl:图2}]
3. GET /fixmanage/asset/{assetId} 查看 images""",
      "新增成功；详情 images 共 2 张，顺序与入参一致；sortNo 依次为 1、2；第 1 张 imageName=图片A，第 2 张 imageName 取地址中的文件名；imageUrl 规整为 /profile/ 相对路径")
def case_img_02(ctx):
    u1, u2 = ctx.upload_image("new1")[1], ctx.upload_image("new2")[1]
    asset_id, _ = ctx.create_asset(images=[{"imageUrl": u1, "imageName": "图片A"}, {"imageUrl": u2}])
    images = ctx.images(asset_id)
    check(len(images) == 2, "详情图片数量期望 2，实际 %d" % len(images))
    check(sort_nos_of(images) == [1, 2], "sortNo 期望 [1, 2]，实际 %s" % sort_nos_of(images))
    check(images[0]["imageName"] == "图片A", "第 1 张 imageName 期望 图片A，实际 %s" % images[0]["imageName"])
    check(images[1]["imageName"] == images[1]["imageUrl"].rsplit("/", 1)[-1],
          "第 2 张 imageName 未取文件名: %s" % images[1]["imageName"])
    check(all(str(i["imageUrl"]).startswith("/profile/") for i in images), "imageUrl 未规整为 /profile/ 相对路径: %s" % urls_of(images))
    return "images=%s；sortNo=%s；imageName=%s" % ([i["imageUrl"] for i in images], sort_nos_of(images), [i["imageName"] for i in images])


@case("IMG-03", "详情回填顺序按 sortNo 升序",
      """
1. 新建资产时按 图1、图2、图3 顺序传入
2. GET 详情、GET /fixmanage/asset/image/list/{assetId}""",
      "详情与图片列表接口返回顺序均为 图1、图2、图3，sortNo=[1,2,3]")
def case_img_03(ctx):
    urls = [ctx.upload_image("ord%d" % i)[1] for i in range(3)]
    asset_id, _ = ctx.create_asset(images=[{"imageUrl": u} for u in urls])
    detail_images = ctx.images(asset_id)
    list_images = ctx.image_list(asset_id)
    normalized = [i["imageUrl"] for i in detail_images]
    expected = [u[u.index("/profile/"):] for u in urls]
    check(normalized == expected, "详情顺序期望 %s，实际 %s" % (expected, normalized))
    check([i["imageUrl"] for i in list_images] == expected, "图片列表接口顺序不一致: %s" % urls_of(list_images))
    check(sort_nos_of(detail_images) == [1, 2, 3], "sortNo 期望 [1,2,3]，实际 %s" % sort_nos_of(detail_images))
    return "详情顺序=%s；sortNo=%s" % (normalized, sort_nos_of(detail_images))


@case("IMG-04", "排序接口：不传 sortNo 时按数组顺序重排",
      """
1. 新建资产带 3 张图（图1、图2、图3）
2. PUT /fixmanage/asset/image/sort/{assetId}，body=[{imageId:图3},{imageId:图1},{imageId:图2}]
3. GET 详情""",
      "排序接口返回 200；详情顺序变为 图3、图1、图2；sortNo 重新编号为 1、2、3")
def case_img_04(ctx):
    urls = [ctx.upload_image("sort%d" % i)[1] for i in range(3)]
    asset_id, _ = ctx.create_asset(images=[{"imageUrl": u} for u in urls])
    images = ctx.images(asset_id)
    order = [images[2]["imageId"], images[0]["imageId"], images[1]["imageId"]]
    st, body = ctx.api("PUT", "/fixmanage/asset/image/sort/%s" % asset_id, [{"imageId": i} for i in order])
    check(st == 200 and body.get("code") == 200, "排序失败: http=%s body=%s" % (st, body))
    after = ctx.images(asset_id)
    expect = [images[2]["imageUrl"], images[0]["imageUrl"], images[1]["imageUrl"]]
    check(urls_of(after) == expect, "排序后顺序期望 %s，实际 %s" % (expect, urls_of(after)))
    check(sort_nos_of(after) == [1, 2, 3], "排序后 sortNo 期望 [1,2,3]，实际 %s" % sort_nos_of(after))
    return "排序后顺序=%s；sortNo=%s" % (urls_of(after), sort_nos_of(after))


@case("IMG-05", "排序接口：显式 sortNo 生效",
      """
1. 新建资产带 2 张图
2. PUT /fixmanage/asset/image/sort/{assetId}，图1 传 sortNo=30，图2 传 sortNo=10
3. GET 详情""",
      "详情顺序按 sortNo 升序：图2(10)、图1(30)")
def case_img_05(ctx):
    u1, u2 = ctx.upload_image("srt-a")[1], ctx.upload_image("srt-b")[1]
    asset_id, _ = ctx.create_asset(images=[{"imageUrl": u1}, {"imageUrl": u2}])
    images = ctx.images(asset_id)
    st, body = ctx.api("PUT", "/fixmanage/asset/image/sort/%s" % asset_id,
                       [{"imageId": images[0]["imageId"], "sortNo": 30}, {"imageId": images[1]["imageId"], "sortNo": 10}])
    check(st == 200 and body.get("code") == 200, "排序失败: http=%s body=%s" % (st, body))
    after = ctx.images(asset_id)
    check(urls_of(after) == [images[1]["imageUrl"], images[0]["imageUrl"]],
          "排序后顺序期望 [图2,图1]，实际 %s" % urls_of(after))
    check(sort_nos_of(after) == [10, 30], "sortNo 期望 [10,30]，实际 %s" % sort_nos_of(after))
    return "排序后顺序=%s；sortNo=%s" % (urls_of(after), sort_nos_of(after))


@case("IMG-06", "单张删除图片",
      """
1. 新建资产带 3 张图
2. DELETE /fixmanage/asset/image/{中间那张的imageId}
3. GET 详情、GET 图片列表""",
      "删除成功；详情剩 2 张，顺序为 图1、图3；被删图片不再出现")
def case_img_06(ctx):
    urls = [ctx.upload_image("del%d" % i)[1] for i in range(3)]
    asset_id, _ = ctx.create_asset(images=[{"imageUrl": u} for u in urls])
    images = ctx.images(asset_id)
    st, body = ctx.api("DELETE", "/fixmanage/asset/image/%s" % images[1]["imageId"])
    check(st == 200 and body.get("code") == 200, "删除图片失败: http=%s body=%s" % (st, body))
    after = ctx.images(asset_id)
    expect = [images[0]["imageUrl"], images[2]["imageUrl"]]
    check(urls_of(after) == expect, "删除后顺序期望 %s，实际 %s" % (expect, urls_of(after)))
    check(images[1]["imageId"] not in [i["imageId"] for i in after], "被删图片仍在详情中")
    return "删除 imageId=%s；剩余=%s" % (images[1]["imageId"], urls_of(after))


@case("IMG-07", "追加图片：单张与批量追加到末尾",
      """
1. 新建资产带 2 张图
2. POST /fixmanage/asset/image/{assetId} 追加 1 张
3. 再追加 2 张
4. GET 详情""",
      "每次返回 200；共 5 张，顺序为原有 2 张 + 依次追加；sortNo 连续 1..5")
def case_img_07(ctx):
    urls = [ctx.upload_image("app%d" % i)[1] for i in range(2)]
    asset_id, _ = ctx.create_asset(images=[{"imageUrl": u} for u in urls])
    add1 = ctx.upload_image("app-add1")[1]
    st, body = ctx.api("POST", "/fixmanage/asset/image/%s" % asset_id, [{"imageUrl": add1}])
    check(st == 200 and body.get("code") == 200, "单张追加失败: http=%s body=%s" % (st, body))
    add2 = [ctx.upload_image("app-add2")[1], ctx.upload_image("app-add3")[1]]
    st, body = ctx.api("POST", "/fixmanage/asset/image/%s" % asset_id, [{"imageUrl": u} for u in add2])
    check(st == 200 and body.get("code") == 200, "批量追加失败: http=%s body=%s" % (st, body))
    after = ctx.images(asset_id)
    expect_tail = [add1[add1.index("/profile/"):]] + [u[u.index("/profile/"):] for u in add2]
    check(len(after) == 5, "图片数量期望 5，实际 %d" % len(after))
    check(urls_of(after)[2:] == expect_tail, "追加顺序期望 %s，实际 %s" % (expect_tail, urls_of(after)[2:]))
    check(sort_nos_of(after) == [1, 2, 3, 4, 5], "sortNo 期望 1..5，实际 %s" % sort_nos_of(after))
    return "追加后共 %d 张；sortNo=%s" % (len(after), sort_nos_of(after))


@case("IMG-08", "修改资产时不传 images：图片保持不变",
      """
1. 新建资产带 2 张图，记录 imageId/imageUrl/sortNo
2. PUT /fixmanage/asset 只改 brandModel，body 中不带 images 字段
3. GET 详情对比图片""",
      "修改成功；brandModel 已更新；图片的 imageId、imageUrl、sortNo 与修改前完全一致")
def case_img_08(ctx):
    u1, u2 = ctx.upload_image("keep1")[1], ctx.upload_image("keep2")[1]
    asset_id, code = ctx.create_asset(images=[{"imageUrl": u1}, {"imageUrl": u2}])
    before = ctx.images(asset_id)
    payload = {"assetId": asset_id, "orgName": "回归测试机构", "location": "回归测试位置", "assetCategory": "IT类",
               "assetType": "办公设备类", "assetName": "回归资产-" + code, "assetCode": code,
               "brandModel": "REG-MODEL-UPDATED", "assetStatus": "在用"}
    st, body = ctx.api("PUT", "/fixmanage/asset", payload)
    check(st == 200 and body.get("code") == 200, "修改资产失败: http=%s body=%s" % (st, body))
    after = ctx.images(asset_id)
    check(ctx.detail(asset_id).get("brandModel") == "REG-MODEL-UPDATED", "brandModel 未更新")
    key = lambda items: [(i["imageId"], i["imageUrl"], i["sortNo"]) for i in items]
    check(key(before) == key(after), "图片发生变化：修改前 %s，修改后 %s" % (key(before), key(after)))
    return "修改前后图片一致：%s" % key(after)


@case("IMG-09", "修改资产时 images=null：图片保持不变",
      """
1. 新建资产带 1 张图
2. PUT /fixmanage/asset，body 中显式 images=null
3. GET 详情""",
      "修改成功；图片仍为原来 1 张（null 表示不改动图片）")
def case_img_09(ctx):
    u1 = ctx.upload_image("null1")[1]
    asset_id, code = ctx.create_asset(images=[{"imageUrl": u1}])
    before = ctx.images(asset_id)
    payload = {"assetId": asset_id, "orgName": "回归测试机构", "location": "回归测试位置", "assetCategory": "IT类",
               "assetType": "办公设备类", "assetName": "回归资产-" + code, "assetCode": code,
               "assetStatus": "在用", "images": None}
    st, body = ctx.api("PUT", "/fixmanage/asset", payload)
    check(st == 200 and body.get("code") == 200, "修改资产失败: http=%s body=%s" % (st, body))
    after = ctx.images(asset_id)
    check(urls_of(before) == urls_of(after), "图片发生变化：修改前 %s，修改后 %s" % (urls_of(before), urls_of(after)))
    return "images=null 后图片仍为 %s" % urls_of(after)


@case("IMG-10", "修改资产时 images=[]：清空图片",
      """
1. 新建资产带 2 张图
2. PUT /fixmanage/asset，body 中 images=[]
3. GET 详情；若可访问数据库，核对 fas_asset_image 剩余行数""",
      "修改成功；详情 images 为空（或字段缺省）；库中该资产图片记录为 0")
def case_img_10(ctx):
    u1, u2 = ctx.upload_image("clr1")[1], ctx.upload_image("clr2")[1]
    asset_id, code = ctx.create_asset(images=[{"imageUrl": u1}, {"imageUrl": u2}])
    payload = {"assetId": asset_id, "orgName": "回归测试机构", "location": "回归测试位置", "assetCategory": "IT类",
               "assetType": "办公设备类", "assetName": "回归资产-" + code, "assetCode": code,
               "assetStatus": "在用", "images": []}
    st, body = ctx.api("PUT", "/fixmanage/asset", payload)
    check(st == 200 and body.get("code") == 200, "修改资产失败: http=%s body=%s" % (st, body))
    after = ctx.images(asset_id)
    check(after == [], "清空后详情仍返回图片: %s" % urls_of(after))
    count = db_scalar("select count(*) from fas.fas_asset_image where asset_id=%s" % asset_id)
    if count is not None:
        check(count == "0", "库中仍残留 %s 条图片记录" % count)
    return "详情 images=%s；库中图片记录数=%s" % (after, "未校验" if count is None else count)


@case("IMG-11", "修改资产时传图片数组：全量覆盖并重建排序",
      """
1. 新建资产带 图1、图2
2. PUT /fixmanage/asset，images=[图3, 图4]
3. GET 详情；若可访问数据库，核对旧 imageId 是否被删除""",
      "修改成功；详情只剩 图3、图4（顺序一致，sortNo=1、2），imageId 为新生成；旧图片记录已删除")
def case_img_11(ctx):
    old = [ctx.upload_image("ovr-old%d" % i)[1] for i in range(2)]
    asset_id, code = ctx.create_asset(images=[{"imageUrl": u} for u in old])
    before = ctx.images(asset_id)
    new = [ctx.upload_image("ovr-new%d" % i)[1] for i in range(2)]
    payload = {"assetId": asset_id, "orgName": "回归测试机构", "location": "回归测试位置", "assetCategory": "IT类",
               "assetType": "办公设备类", "assetName": "回归资产-" + code, "assetCode": code,
               "assetStatus": "在用", "images": [{"imageUrl": u, "imageName": "覆盖图%d" % (i + 1)} for i, u in enumerate(new)]}
    st, body = ctx.api("PUT", "/fixmanage/asset", payload)
    check(st == 200 and body.get("code") == 200, "修改资产失败: http=%s body=%s" % (st, body))
    after = ctx.images(asset_id)
    expect = [u[u.index("/profile/"):] for u in new]
    check(urls_of(after) == expect, "覆盖后顺序期望 %s，实际 %s" % (expect, urls_of(after)))
    check(sort_nos_of(after) == [1, 2], "覆盖后 sortNo 期望 [1,2]，实际 %s" % sort_nos_of(after))
    check([i["imageName"] for i in after] == ["覆盖图1", "覆盖图2"], "覆盖后 imageName 不符: %s" % [i["imageName"] for i in after])
    old_ids = set(i["imageId"] for i in before)
    check(not (old_ids & set(i["imageId"] for i in after)), "旧 imageId 仍存在: %s" % old_ids)
    count = db_scalar("select count(*) from fas.fas_asset_image where asset_id=%s" % asset_id)
    if count is not None:
        check(count == "2", "库中图片记录数期望 2，实际 %s" % count)
    return "覆盖后顺序=%s；sortNo=%s；库中记录数=%s" % (urls_of(after), sort_nos_of(after), "未校验" if count is None else count)


@case("IMG-12", "修改资产时传入非 /profile 地址：被拒绝且不清空原图",
      """
1. 新建资产带 2 张图
2. PUT /fixmanage/asset，images=[{imageUrl:"http://example.com/a.png"}]
3. GET 详情""",
      "接口返回失败（非 200，提示图片地址不合法）；原有 2 张图片保持不变（先校验后删除）")
def case_img_12(ctx):
    u1, u2 = ctx.upload_image("bad1")[1], ctx.upload_image("bad2")[1]
    asset_id, code = ctx.create_asset(images=[{"imageUrl": u1}, {"imageUrl": u2}])
    before = ctx.images(asset_id)
    payload = {"assetId": asset_id, "orgName": "回归测试机构", "location": "回归测试位置", "assetCategory": "IT类",
               "assetType": "办公设备类", "assetName": "回归资产-" + code, "assetCode": code,
               "assetStatus": "在用", "images": [{"imageUrl": "http://example.com/a.png"}]}
    st, body = ctx.api("PUT", "/fixmanage/asset", payload)
    check(not (st == 200 and body.get("code") == 200), "非法地址未被拒绝: http=%s body=%s" % (st, body))
    msg = str(body.get("msg", ""))
    check("不合法" in msg or "profile" in msg, "拒绝提示未说明地址不合法: %s" % msg)
    after = ctx.images(asset_id)
    check(urls_of(before) == urls_of(after), "非法地址请求把原图清空了：修改前 %s，修改后 %s" % (urls_of(before), urls_of(after)))
    return "接口拒绝（http=%s, msg=%s）；原图保持 %s" % (st, msg, urls_of(after))


@case("IMG-13", "修改资产时合法与非法地址混传：整体失败且原图不变",
      """
1. 新建资产带 2 张图
2. PUT /fixmanage/asset，images=[合法图, {imageUrl:"ftp://x/y.png"}]
3. GET 详情""",
      "接口返回失败；原有 2 张图片保持不变，不出现部分覆盖")
def case_img_13(ctx):
    u1, u2 = ctx.upload_image("mix1")[1], ctx.upload_image("mix2")[1]
    asset_id, code = ctx.create_asset(images=[{"imageUrl": u1}, {"imageUrl": u2}])
    before = ctx.images(asset_id)
    ok_url = ctx.upload_image("mix-ok")[1]
    payload = {"assetId": asset_id, "orgName": "回归测试机构", "location": "回归测试位置", "assetCategory": "IT类",
               "assetType": "办公设备类", "assetName": "回归资产-" + code, "assetCode": code,
               "assetStatus": "在用", "images": [{"imageUrl": ok_url}, {"imageUrl": "ftp://x/y.png"}]}
    st, body = ctx.api("PUT", "/fixmanage/asset", payload)
    check(not (st == 200 and body.get("code") == 200), "混传非法地址未被拒绝: http=%s body=%s" % (st, body))
    after = ctx.images(asset_id)
    check(urls_of(before) == urls_of(after), "混传请求导致图片被改动：前 %s，后 %s" % (urls_of(before), urls_of(after)))
    return "接口拒绝（http=%s, msg=%s）；原图保持 %s" % (st, body.get("msg"), urls_of(after))


@case("IMG-14", "新建资产带非 /profile 地址：整体失败且资产不落库",
      """
1. POST /fixmanage/asset，images=[{imageUrl:"D:/tmp/a.png"}]
2. 用该 assetCode 查询列表""",
      "接口返回失败；列表中查不到该资产（事务回滚，不产生半成品数据）")
def case_img_14(ctx):
    code = ctx.unique_code("BADIMG")
    payload = {"orgName": "回归测试机构", "location": "回归测试位置", "assetCategory": "IT类",
               "assetType": "办公设备类", "assetName": "回归资产-" + code, "assetCode": code,
               "assetStatus": "在用", "images": [{"imageUrl": "D:/tmp/a.png"}]}
    st, body = ctx.api("POST", "/fixmanage/asset", payload)
    check(not (st == 200 and body.get("code") == 200), "非法地址新增未被拒绝: http=%s body=%s" % (st, body))
    asset_id = ctx.find_asset_id(code)
    check(asset_id is None, "非法地址新增失败后资产仍落库，assetId=%s" % asset_id)
    return "接口拒绝（http=%s, msg=%s）；列表确认资产未创建" % (st, body.get("msg"))


@case("IMG-15", "删除资产级联删除图片",
      """
1. 新建资产带 2 张图（记录 imageId）
2. DELETE /fixmanage/asset/{assetId}
3. GET /fixmanage/asset/image/list/{assetId}；若可访问数据库，核对 fas_asset_image""",
      "删除成功；图片列表返回空；库中该资产图片记录为 0（级联删除生效）")
def case_img_15(ctx):
    u1, u2 = ctx.upload_image("cas1")[1], ctx.upload_image("cas2")[1]
    asset_id, code = ctx.create_asset(images=[{"imageUrl": u1}, {"imageUrl": u2}], track=False)
    images = ctx.images(asset_id)
    check(len(images) == 2, "前置条件失败：图片数量 %d" % len(images))
    before_count = db_scalar("select count(*) from fas.fas_asset_image where asset_id=%s" % asset_id)
    st, body = ctx.api("DELETE", "/fixmanage/asset/%s" % asset_id)
    check(st == 200 and body.get("code") == 200, "删除资产失败: http=%s body=%s" % (st, body))
    remain_api = ctx.image_list(asset_id)
    check(remain_api == [], "删除资产后图片列表接口仍有数据: %s" % urls_of(remain_api))
    after_count = db_scalar("select count(*) from fas.fas_asset_image where asset_id=%s" % asset_id)
    if after_count is not None:
        check(after_count == "0", "库中仍残留 %s 条图片记录（级联删除未生效）" % after_count)
    return "删除前库中图片=%s；删除后库中图片=%s；图片列表接口=%s" % (
        "未校验" if before_count is None else before_count,
        "未校验" if after_count is None else after_count,
        remain_api)


@case("IMG-16", "追加图片传空数组：被拒绝",
      """
1. 新建资产（不带图片）
2. POST /fixmanage/asset/image/{assetId}，body=[]""",
      "接口返回失败，提示图片不能为空")
def case_img_16(ctx):
    asset_id, _ = ctx.create_asset()
    st, body = ctx.api("POST", "/fixmanage/asset/image/%s" % asset_id, [])
    check(not (st == 200 and body.get("code") == 200), "空数组未被拒绝: http=%s body=%s" % (st, body))
    check("图片" in str(body.get("msg", "")), "提示信息不符合预期: %s" % body.get("msg"))
    return "接口拒绝（http=%s, msg=%s）" % (st, body.get("msg"))


@case("IMG-17", "向不存在的资产追加图片：被拒绝",
      """
1. POST /fixmanage/asset/image/999999999，body=[{imageUrl:"/profile/upload/x.png"}]""",
      "接口返回失败，提示资产不存在")
def case_img_17(ctx):
    st, body = ctx.api("POST", "/fixmanage/asset/image/999999999", [{"imageUrl": "/profile/upload/reg_x.png"}])
    check(not (st == 200 and body.get("code") == 200), "不存在的资产未被拒绝: http=%s body=%s" % (st, body))
    check("资产不存在" in str(body.get("msg", "")), "提示信息不符合预期: %s" % body.get("msg"))
    return "接口拒绝（http=%s, msg=%s）" % (st, body.get("msg"))


@case("IMG-18", "排序接口传空数组/无效 imageId：被拒绝",
      """
1. PUT /fixmanage/asset/image/sort/{assetId}，body=[]
2. PUT /fixmanage/asset/image/sort/{assetId}，body=[{imageId:999999999}]""",
      "两次均返回失败：分别为“排序数据不能为空”与“图片不存在”")
def case_img_18(ctx):
    asset_id, _ = ctx.create_asset()
    st1, body1 = ctx.api("PUT", "/fixmanage/asset/image/sort/%s" % asset_id, [])
    check(not (st1 == 200 and body1.get("code") == 200), "空排序数据未被拒绝: %s" % body1)
    st2, body2 = ctx.api("PUT", "/fixmanage/asset/image/sort/%s" % asset_id, [{"imageId": 999999999}])
    check(not (st2 == 200 and body2.get("code") == 200), "无效 imageId 未被拒绝: %s" % body2)
    return "空数组 → http=%s msg=%s；无效 imageId → http=%s msg=%s" % (
        st1, body1.get("msg"), st2, body2.get("msg"))


@case("IMG-19", "图片地址超长（>500）：被拒绝",
      """
1. 新建资产
2. PUT /fixmanage/asset，images=[{imageUrl:"/profile/" + 600 个 a + ".png"}]""",
      "接口返回失败，提示图片地址长度不能超过 500 个字符")
def case_img_19(ctx):
    asset_id, code = ctx.create_asset()
    long_url = "/profile/upload/" + ("a" * 600) + ".png"
    payload = {"assetId": asset_id, "orgName": "回归测试机构", "location": "回归测试位置", "assetCategory": "IT类",
               "assetType": "办公设备类", "assetName": "回归资产-" + code, "assetCode": code,
               "assetStatus": "在用", "images": [{"imageUrl": long_url}]}
    st, body = ctx.api("PUT", "/fixmanage/asset", payload)
    check(not (st == 200 and body.get("code") == 200), "超长地址未被拒绝: http=%s body=%s" % (st, body))
    check("500" in str(body.get("msg", "")), "提示信息不符合预期: %s" % body.get("msg"))
    return "接口拒绝（http=%s, msg=%s）" % (st, body.get("msg"))


@case("IMG-20", "并发追加图片时排序号唯一且连续",
      """
1. 新建资产（不带图片）
2. 并发（6 个线程）各调用一次 POST /fixmanage/asset/image/{assetId} 追加 1 张图
3. GET 详情/图片列表查看 sortNo""",
      "6 张图片全部追加成功，sortNo 唯一且为 1..6（并发下不应重复）")
def case_img_20(ctx):
    import threading
    asset_id, _ = ctx.create_asset()
    results = []

    def add(index):
        results.append(ctx.api("POST", "/fixmanage/asset/image/%s" % asset_id,
                               [{"imageUrl": "/profile/upload/reg/concurrent_%d.png" % index}]))

    threads = [threading.Thread(target=add, args=(i,)) for i in range(6)]
    for t in threads:
        t.start()
    for t in threads:
        t.join()
    codes = [r[1].get("code") for r in results]
    check(all(c == 200 for c in codes), "并发追加存在失败请求: %s" % codes)
    images = ctx.images(asset_id)
    sort_nos = sort_nos_of(images)
    check(len(images) == 6, "图片数量期望 6，实际 %d" % len(images))
    check(len(set(sort_nos)) == len(sort_nos), "并发追加后 sortNo 出现重复: %s" % sort_nos)
    check(sorted(sort_nos) == list(range(1, 7)), "sortNo 期望 1..6，实际 %s" % sort_nos)
    return "并发追加 %d 次均成功；sortNo=%s" % (len(codes), sort_nos)


@case("IMG-21", "排序接口应限定在目标资产范围内",
      """
1. 资产 A、B 各建 2 张图
2. 以资产 A 为路径参数调用 PUT /fixmanage/asset/image/sort/{assetId}，但 body 中携带资产 B 的两张图片ID
3. GET 资产 B 的图片列表""",
      "接口整单拒绝（图片不属于该资产）；资产 B 的图片顺序不被改动")
def case_img_21(ctx):
    asset_a, _ = ctx.create_asset(images=[{"imageUrl": ctx.upload_image("sc-a1")[1]},
                                          {"imageUrl": ctx.upload_image("sc-a2")[1]}])
    asset_b, _ = ctx.create_asset(images=[{"imageUrl": ctx.upload_image("sc-b1")[1]},
                                          {"imageUrl": ctx.upload_image("sc-b2")[1]}])
    before_b = ctx.images(asset_b)
    st, body = ctx.api("PUT", "/fixmanage/asset/image/sort/%s" % asset_a,
                       [{"imageId": before_b[1]["imageId"]}, {"imageId": before_b[0]["imageId"]}])
    check(not (st == 200 and body.get("code") == 200), "跨资产排序未被拒绝: http=%s body=%s" % (st, body))
    check("不属于该资产" in str(body.get("msg", "")), "拒绝原因不符合预期: %s" % body.get("msg"))
    after_b = ctx.images(asset_b)
    check(urls_of(before_b) == urls_of(after_b),
          "资产 B 的图片顺序被无关的排序请求改动：前 %s，后 %s（排序接口未校验图片归属资产）" % (
              urls_of(before_b), urls_of(after_b)))
    return "跨资产排序被拒绝（msg=%s）；资产 B 顺序未变" % body.get("msg")


# --------------------------------------------------------------------------
# 资产基础回归
# --------------------------------------------------------------------------

@case("BASE-01", "新增资产必填校验",
      """
1. POST /fixmanage/asset 缺少 assetName（其余字段齐全）
2. POST /fixmanage/asset 缺少 assetCode""",
      "两次均返回失败，提示“资产名称不能为空”“资产编号不能为空”，且不产生数据")
def case_base_01(ctx):
    base = {"orgName": "回归测试机构", "location": "回归测试位置", "assetCategory": "IT类",
            "assetType": "办公设备类", "assetStatus": "在用"}
    code1 = ctx.unique_code("NONAME")
    payload1 = dict(base, assetCode=code1)
    st1, body1 = ctx.api("POST", "/fixmanage/asset", payload1)
    check(not (st1 == 200 and body1.get("code") == 200), "缺少资产名称未拦截: %s" % body1)
    check("资产名称不能为空" in str(body1.get("msg", "")), "提示信息不符合预期: %s" % body1.get("msg"))
    payload2 = dict(base, assetName="回归资产-无编号")
    st2, body2 = ctx.api("POST", "/fixmanage/asset", payload2)
    check(not (st2 == 200 and body2.get("code") == 200), "缺少资产编号未拦截: %s" % body2)
    check("资产编号不能为空" in str(body2.get("msg", "")), "提示信息不符合预期: %s" % body2.get("msg"))
    check(ctx.find_asset_id(code1) is None, "校验失败后仍产生资产数据")
    return "缺名称 → http=%s msg=%s；缺编号 → http=%s msg=%s" % (st1, body1.get("msg"), st2, body2.get("msg"))


@case("BASE-02", "新增资产（不带图片）并列表查询",
      """
1. POST /fixmanage/asset 新增完整资产
2. GET /fixmanage/asset/list?assetCode=xxx
3. GET /fixmanage/asset/{assetId}""",
      "新增成功；列表按编号可查到 1 条且字段完整（orgName/assetName/assetStatus 等）；详情 images 为空或缺省")
def case_base_02(ctx):
    asset_id, code = ctx.create_asset()
    st, body = ctx.api("GET", "/fixmanage/asset/list", query={"pageNum": 1, "pageSize": 10, "assetCode": code})
    check(st == 200 and body.get("code") == 200, "列表查询失败: http=%s body=%s" % (st, body))
    rows = [r for r in body.get("rows", []) if r.get("assetCode") == code]
    check(len(rows) == 1, "列表命中条数期望 1，实际 %d" % len(rows))
    row = rows[0]
    for field in ("orgName", "location", "assetCategory", "assetName", "assetCode", "assetStatus"):
        check(row.get(field), "列表字段 %s 为空" % field)
    detail = ctx.detail(asset_id)
    check(detail.get("assetCode") == code, "详情 assetCode 不一致")
    check(not (detail.get("images") or []), "未传图片时详情不应有图片: %s" % detail.get("images"))
    return "列表命中 1 条：%s/%s；详情 images=%s" % (row.get("assetCode"), row.get("assetName"), detail.get("images"))


@case("BASE-03", "资产列表按名称模糊查询",
      """
1. 新建资产（名称含固定关键字）
2. GET /fixmanage/asset/list?assetName=关键字""",
      "查询结果包含该资产，total >= 1")
def case_base_03(ctx):
    keyword = "回归资产-" + ctx.unique_code("KW")
    asset_id, code = ctx.create_asset(assetName=keyword)
    st, body = ctx.api("GET", "/fixmanage/asset/list", query={"pageNum": 1, "pageSize": 10, "assetName": keyword})
    check(st == 200 and body.get("code") == 200, "列表查询失败: http=%s body=%s" % (st, body))
    check(int(body.get("total", 0)) >= 1, "模糊查询 total 期望 >=1，实际 %s" % body.get("total"))
    check(any(r.get("assetCode") == code for r in body.get("rows", [])), "模糊查询未命中目标资产")
    return "total=%s，命中 assetCode=%s" % (body.get("total"), code)


@case("BASE-04", "修改资产基础字段",
      """
1. 新建资产
2. PUT /fixmanage/asset 修改 assetName、brandModel、assetStatus
3. GET 详情""",
      "修改成功；详情返回修改后的值")
def case_base_04(ctx):
    asset_id, code = ctx.create_asset()
    payload = {"assetId": asset_id, "orgName": "回归测试机构", "location": "回归测试位置", "assetCategory": "IT类",
               "assetType": "办公设备类", "assetName": "回归资产-已修改", "assetCode": code,
               "brandModel": "MODEL-X", "assetStatus": "闲置"}
    st, body = ctx.api("PUT", "/fixmanage/asset", payload)
    check(st == 200 and body.get("code") == 200, "修改失败: http=%s body=%s" % (st, body))
    detail = ctx.detail(asset_id)
    check(detail.get("assetName") == "回归资产-已修改", "assetName 未更新: %s" % detail.get("assetName"))
    check(detail.get("brandModel") == "MODEL-X", "brandModel 未更新: %s" % detail.get("brandModel"))
    check(detail.get("assetStatus") == "闲置", "assetStatus 未更新: %s" % detail.get("assetStatus"))
    return "修改后 assetName=%s，brandModel=%s，assetStatus=%s" % (
        detail.get("assetName"), detail.get("brandModel"), detail.get("assetStatus"))


@case("BASE-05", "资产编号重复校验",
      """
1. 新建资产 A
2. 用相同 assetCode 再新增资产 B""",
      "第二次新增失败，提示资产编号已存在，新增数据不落库")
def case_base_05(ctx):
    _, code = ctx.create_asset()
    payload = {"orgName": "回归测试机构", "location": "回归测试位置", "assetCategory": "IT类",
               "assetType": "办公设备类", "assetName": "重复编号资产", "assetCode": code, "assetStatus": "在用"}
    st, body = ctx.api("POST", "/fixmanage/asset", payload)
    check(not (st == 200 and body.get("code") == 200), "重复编号未被拒绝: http=%s body=%s" % (st, body))
    check("已存在" in str(body.get("msg", "")), "提示信息不符合预期: %s" % body.get("msg"))
    st2, body2 = ctx.api("GET", "/fixmanage/asset/list", query={"pageNum": 1, "pageSize": 20, "assetCode": code})
    rows = [r for r in body2.get("rows", []) if r.get("assetCode") == code]
    check(len(rows) == 1, "同一编号出现 %d 条记录" % len(rows))
    return "接口拒绝（msg=%s），该编号仍只有 1 条记录" % body.get("msg")


@case("BASE-06", "删除资产并从列表消失",
      """
1. 新建资产
2. DELETE /fixmanage/asset/{assetId}
3. GET /fixmanage/asset/list?assetCode=xxx""",
      "删除成功；列表查询 total=0；详情接口不再返回数据")
def case_base_06(ctx):
    asset_id, code = ctx.create_asset()
    st, body = ctx.api("DELETE", "/fixmanage/asset/%s" % asset_id)
    check(st == 200 and body.get("code") == 200, "删除失败: http=%s body=%s" % (st, body))
    if asset_id in ctx.created_assets:
        ctx.created_assets.remove(asset_id)
    st2, body2 = ctx.api("GET", "/fixmanage/asset/list", query={"pageNum": 1, "pageSize": 10, "assetCode": code})
    check(int(body2.get("total", 0)) == 0, "删除后列表仍能查到，total=%s" % body2.get("total"))
    st3, body3 = ctx.api("GET", "/fixmanage/asset/%s" % asset_id)
    check(body3.get("data") in (None, {}) or st3 != 200, "删除后详情仍返回数据: %s" % body3.get("data"))
    return "删除成功；列表 total=%s；详情 data=%s" % (body2.get("total"), body3.get("data"))


# --------------------------------------------------------------------------
# 鉴权与权限隔离
# --------------------------------------------------------------------------

@case("AUTH-01", "不带 token 访问资产列表",
      """
1. GET /fixmanage/asset/list（不带 Authorization）""",
      "返回鉴权失败（code=401，提示认证失败）")
def case_auth_01(ctx):
    st, body = http("GET", "/fixmanage/asset/list", query={"pageNum": 1, "pageSize": 10}, token=None)
    check(body.get("code") == 401, "未返回 401: http=%s body=%s" % (st, body))
    check("认证失败" in str(body.get("msg", "")), "提示信息不符合预期: %s" % body.get("msg"))
    return "http=%s, code=%s, msg=%s" % (st, body.get("code"), body.get("msg"))


@case("AUTH-02", "不带 token 访问图片接口",
      """
1. GET /fixmanage/asset/image/list/1（无 token）
2. POST /fixmanage/asset/image/1（无 token）
3. DELETE /fixmanage/asset/image/1（无 token）""",
      "三个接口均返回 code=401 鉴权失败")
def case_auth_02(ctx):
    results = []
    for method, path, body in (("GET", "/fixmanage/asset/image/list/1", None),
                               ("POST", "/fixmanage/asset/image/1", [{"imageUrl": "/profile/upload/x.png"}]),
                               ("DELETE", "/fixmanage/asset/image/1", None)):
        st, res = http(method, path, body, token=None)
        results.append("%s %s → http=%s code=%s" % (method, path, st, res.get("code")))
        check(res.get("code") == 401, "%s %s 未返回 401: %s" % (method, path, res))
    return "；".join(results)


@case("AUTH-03", "使用伪造 token 访问",
      """
1. GET /fixmanage/asset/list，Authorization: Bearer invalid.token.value""",
      "返回 code=401 鉴权失败")
def case_auth_03(ctx):
    st, body = http("GET", "/fixmanage/asset/list", token="invalid.token.value")
    check(body.get("code") == 401, "伪造 token 未被拒绝: http=%s body=%s" % (st, body))
    return "http=%s, code=%s, msg=%s" % (st, body.get("code"), body.get("msg"))


@case("AUTH-04", "无固定资产权限的用户访问资产与图片接口",
      """
1. 管理员创建无 fixmanage 权限的测试角色与用户，并登录该用户
2. 该用户 GET /fixmanage/asset/list
3. 该用户 GET /fixmanage/asset/image/list/1
4. 清理测试用户与角色""",
      "接口返回 403（没有权限），不会泄露资产或图片数据")
def case_auth_04(ctx):
    suffix = "".join(random.choices(string.digits, k=6))
    role_key = "reg_role_" + suffix
    user_name = "reg_user_" + suffix
    st, body = ctx.api("POST", "/system/role", {"roleName": "回归测试角色" + suffix, "roleKey": role_key,
                                                "roleSort": 99, "status": "0", "menuIds": [], "deptIds": []})
    if not (st == 200 and body.get("code") == 200):
        raise CaseSkip("测试角色创建失败，跳过权限隔离用例: %s" % body.get("msg"))
    st, body = ctx.api("GET", "/system/role/list", query={"pageNum": 1, "pageSize": 10, "roleKey": role_key})
    role = next((r for r in body.get("rows", []) if r.get("roleKey") == role_key), None)
    check(role is not None, "未查询到测试角色")
    role_id = role["roleId"]
    ctx.created_role = role_id
    st, body = ctx.api("POST", "/system/user", {"userName": user_name, "nickName": "回归测试用户", "password": "Reg@12345",
                                                "deptId": 105, "status": "0", "roleIds": [role_id], "postIds": []})
    if not (st == 200 and body.get("code") == 200):
        raise CaseSkip("测试用户创建失败，跳过权限隔离用例: %s" % body.get("msg"))
    st, body = ctx.api("GET", "/system/user/list", query={"pageNum": 1, "pageSize": 10, "userName": user_name})
    user = next((u for u in body.get("rows", []) if u.get("userName") == user_name), None)
    check(user is not None, "未查询到测试用户")
    ctx.created_user = user["userId"]
    try:
        token = ctx.login(user_name, "Reg@12345")
    except CaseFail as exc:
        raise CaseSkip("测试用户登录失败（可能需改密），跳过权限隔离用例: %s" % exc)
    st1, body1 = http("GET", "/fixmanage/asset/list", token=token, query={"pageNum": 1, "pageSize": 10})
    st2, body2 = http("GET", "/fixmanage/asset/image/list/1", token=token)
    check(body1.get("code") == 403, "资产列表未返回 403: http=%s body=%s" % (st1, body1))
    check(body2.get("code") == 403, "图片列表未返回 403: http=%s body=%s" % (st2, body2))
    return "无权限用户：资产列表 http=%s code=%s msg=%s；图片列表 http=%s code=%s" % (
        st1, body1.get("code"), body1.get("msg"), st2, body2.get("code"))


# --------------------------------------------------------------------------
# 执行与报告
# --------------------------------------------------------------------------

def cleanup(ctx):
    for asset_id in list(ctx.created_assets):
        try:
            ctx.api("DELETE", "/fixmanage/asset/%s" % asset_id)
        except Exception:
            pass
    if ctx.created_user:
        try:
            ctx.api("DELETE", "/system/user/%s" % ctx.created_user)
        except Exception:
            pass
    if ctx.created_role:
        try:
            ctx.api("DELETE", "/system/role/%s" % ctx.created_role)
        except Exception:
            pass


def write_reports(results, out_dir, started_at, finished_at):
    os.makedirs(out_dir, exist_ok=True)
    payload = {
        "environment": {"baseUrl": BASE_URL, "user": USERNAME, "dbCheck": bool(MYSQL_BIN)},
        "startedAt": started_at, "finishedAt": finished_at,
        "cases": [{k: v for k, v in r.items() if k != "func"} for r in results],
    }
    with open(os.path.join(out_dir, "latest.json"), "w", encoding="utf-8") as fh:
        json.dump(payload, fh, ensure_ascii=False, indent=2)

    total = len(results)
    passed = sum(1 for r in results if r["status"] == "PASS")
    failed = [r for r in results if r["status"] == "FAIL"]
    skipped = [r for r in results if r["status"] == "SKIP"]
    lines = []
    lines.append("# FixedAssetSystem 资产多图回归测试执行结果")
    lines.append("")
    lines.append("- 执行时间：%s ~ %s" % (started_at, finished_at))
    lines.append("- 被测服务：%s" % BASE_URL)
    lines.append("- 登录账号：%s" % USERNAME)
    lines.append("- 数据库断言：%s" % ("已启用（级联删除/清空等库级校验）" if MYSQL_BIN else "未启用（仅接口级校验）"))
    lines.append("- 用例总数：%d，通过 %d，失败 %d，跳过 %d" % (total, passed, len(failed), len(skipped)))
    lines.append("")
    lines.append("## 用例执行明细")
    lines.append("")
    lines.append("| 用例ID | 用例名称 | 步骤 | 预期结果 | 实际结果 | 结论 |")
    lines.append("| --- | --- | --- | --- | --- | --- |")
    for r in results:
        steps = r["steps"].replace("\n", "<br>").replace("|", "\\|")
        expected = r["expected"].replace("\n", "<br>").replace("|", "\\|")
        actual = str(r["actual"]).replace("\n", "<br>").replace("|", "\\|")
        lines.append("| %s | %s | %s | %s | %s | %s |" % (r["id"], r["title"], steps, expected, actual, r["status"]))
    lines.append("")
    if failed:
        lines.append("## 失败用例")
        lines.append("")
        for r in failed:
            lines.append("- **%s %s**：%s" % (r["id"], r["title"], r["actual"]))
        lines.append("")
    if skipped:
        lines.append("## 跳过用例")
        lines.append("")
        for r in skipped:
            lines.append("- **%s %s**：%s" % (r["id"], r["title"], r["actual"]))
        lines.append("")
    with open(os.path.join(out_dir, "latest.md"), "w", encoding="utf-8") as fh:
        fh.write("\n".join(lines) + "\n")
    return os.path.join(out_dir, "latest.md")


def main():
    started_at = datetime.datetime.now().strftime("%Y-%m-%d %H:%M:%S")
    out_dir = os.path.join(os.path.dirname(os.path.abspath(__file__)), "results")
    ctx = Ctx()
    results = []
    print("=" * 78)
    print("FixedAssetSystem 资产多图回归测试  base=%s user=%s" % (BASE_URL, USERNAME))
    print("=" * 78)
    try:
        ctx.token = ctx.login()
        print("登录成功\n")
    except Exception as exc:  # noqa: BLE001
        print("登录失败，终止执行：%s" % exc)
        return 2

    for meta in CASES:
        entry = {"id": meta["id"], "title": meta["title"], "steps": meta["steps"], "expected": meta["expected"]}
        try:
            actual = meta["func"](ctx)
            entry.update(status="PASS", actual=actual)
        except CaseSkip as exc:
            entry.update(status="SKIP", actual="跳过：%s" % exc)
        except CaseFail as exc:
            entry.update(status="FAIL", actual="失败：%s" % exc)
        except Exception as exc:  # noqa: BLE001
            entry.update(status="FAIL", actual="异常：%s: %s" % (type(exc).__name__, exc))
        results.append(entry)
        print("[%s] %-8s %s" % (entry["status"], entry["id"], entry["title"]))
        print("        实际：%s" % str(entry["actual"]).replace("\n", " ")[:400])

    cleanup(ctx)
    finished_at = datetime.datetime.now().strftime("%Y-%m-%d %H:%M:%S")
    report = write_reports(results, out_dir, started_at, finished_at)

    passed = sum(1 for r in results if r["status"] == "PASS")
    failed = sum(1 for r in results if r["status"] == "FAIL")
    skipped = sum(1 for r in results if r["status"] == "SKIP")
    print("\n" + "=" * 78)
    print("用例总数 %d，通过 %d，失败 %d，跳过 %d" % (len(results), passed, failed, skipped))
    print("结果文件：%s" % report)
    print("=" * 78)
    return 0 if failed == 0 else 1


if __name__ == "__main__":
    sys.exit(main())
