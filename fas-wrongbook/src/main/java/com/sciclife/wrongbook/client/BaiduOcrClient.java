package com.sciclife.wrongbook.client;

import java.io.IOException;
import java.net.ProxySelector;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.sciclife.common.exception.ServiceException;
import com.sciclife.common.utils.StringUtils;
import com.sciclife.wrongbook.config.BaiduOcrProperties;
import com.sciclife.wrongbook.domain.WbOcrResult;
import com.sciclife.wrongbook.domain.WbQuestionBlock;

/**
 * 百度OCR客户端：试卷分析与识别（切题）、试卷去手写
 *
 * <p>密钥缺失或接口返回错误时抛出业务异常，由全局异常处理器返回明确提示。</p>
 *
 * @author ruoyi
 */
@Component
public class BaiduOcrClient
{
    private static final Logger log = LoggerFactory.getLogger(BaiduOcrClient.class);

    /** 默认语言类型：中英文混合 */
    private static final String LANGUAGE_TYPE = "CHN_ENG";

    /** 题号：1. / 1、 / （1） / (1) 等，排除小数 */
    private static final Pattern QUESTION_START = Pattern.compile("^\\s*[(（]?\\s*\\d{1,3}\\s*[.．、)）](?!\\d)\\s*");

    /** 大题号：一、 二、 */
    private static final Pattern SECTION_START = Pattern.compile("^\\s*[一二三四五六七八九十]{1,3}\\s*[、.．]\\s*");

    private final BaiduOcrProperties properties;

    private final HttpClient httpClient;

    /** 缓存的access_token */
    private volatile String accessToken;

    /** access_token过期时间戳（毫秒） */
    private volatile long accessTokenExpireAt;

    public BaiduOcrClient(BaiduOcrProperties properties)
    {
        this.properties = properties;
        HttpClient.Builder builder = HttpClient.newBuilder()
                .connectTimeout(Duration.ofMillis(properties.getConnectTimeout()));
        // 支持JVM代理参数（-Dhttps.proxyHost/-Dhttps.proxyPort），未配置代理时按默认直连
        ProxySelector proxySelector = ProxySelector.getDefault();
        if (proxySelector != null)
        {
            builder.proxy(proxySelector);
        }
        this.httpClient = builder.build();
    }

    /**
     * 调用百度“试卷分析与识别”接口切题
     *
     * @param imageBytes 图片文件字节
     * @return 切题结果（图块坐标与文本）及原始返回
     */
    public WbOcrResult analyzePaper(byte[] imageBytes)
    {
        String imageBase64 = encodeImage(imageBytes);
        Map<String, String> form = new LinkedHashMap<String, String>();
        form.put("image", imageBase64);
        form.put("language_type", LANGUAGE_TYPE);
        JSONObject response = postForm(properties.getDocAnalysisUrl(), form);
        List<WbQuestionBlock> blocks = parseBlocks(response);
        if (blocks.isEmpty())
        {
            throw new ServiceException("百度OCR未识别到题目，请确认上传的是清晰、完整的试卷图片");
        }
        WbOcrResult result = new WbOcrResult();
        result.setBlocks(blocks);
        result.setRawJson(response.toJSONString());
        return result;
    }

    /**
     * 调用百度“试卷去手写”接口
     *
     * @param imageBytes 图片文件字节
     * @return 去手写后的图片字节
     */
    public byte[] removeHandwriting(byte[] imageBytes)
    {
        String imageBase64 = encodeImage(imageBytes);
        Map<String, String> form = new LinkedHashMap<String, String>();
        form.put("image", imageBase64);
        form.put("enable_detect", String.valueOf(properties.isEnableDetect()));
        form.put("enable_ori", String.valueOf(properties.getEnableOri()));
        JSONObject response = postForm(properties.getRemoveHandwritingUrl(), form);
        // 兼容文档去手写（image_processed）与其他版本（image）的返回结构
        String resultImage = response.getString("image_processed");
        if (StringUtils.isEmpty(resultImage))
        {
            resultImage = response.getString("image");
        }
        if (StringUtils.isEmpty(resultImage) && response.getJSONObject("result") != null)
        {
            JSONObject result = response.getJSONObject("result");
            resultImage = StringUtils.isNotEmpty(result.getString("image_processed"))
                    ? result.getString("image_processed") : result.getString("image");
        }
        if (StringUtils.isEmpty(resultImage))
        {
            throw new ServiceException("百度试卷去手写接口未返回图片，原始返回：" + abbreviate(response.toJSONString()));
        }
        resultImage = stripBase64Prefix(resultImage);
        try
        {
            return Base64.getDecoder().decode(resultImage);
        }
        catch (IllegalArgumentException e)
        {
            throw new ServiceException("百度试卷去手写接口返回的图片数据无法解析");
        }
    }

    /**
     * 解析识别结果：doc_analysis按行返回，这里按题号或行间距归并为“题”。
     *
     * @param response 接口返回
     * @return 题目图块
     */
    private List<WbQuestionBlock> parseBlocks(JSONObject response)
    {
        List<OcrLine> lines = extractLines(response);
        if (lines.isEmpty())
        {
            return new ArrayList<WbQuestionBlock>();
        }
        lines.sort(Comparator.comparingInt((OcrLine line) -> line.top).thenComparingInt(line -> line.left));
        List<List<OcrLine>> groups = groupByQuestionNumber(lines);
        if (groups.isEmpty())
        {
            groups = groupByVerticalGap(lines);
        }
        List<WbQuestionBlock> blocks = new ArrayList<WbQuestionBlock>();
        for (List<OcrLine> group : groups)
        {
            WbQuestionBlock block = buildBlock(blocks.size() + 1, group);
            if (block != null)
            {
                blocks.add(block);
            }
        }
        return blocks;
    }

    /**
     * 提取识别行，兼容 results[].words（对象或数组）与 words_result 两种结构
     *
     * @param response 接口返回
     * @return 识别行
     */
    private List<OcrLine> extractLines(JSONObject response)
    {
        List<OcrLine> lines = new ArrayList<OcrLine>();
        JSONArray results = response.getJSONArray("results");
        if (results != null)
        {
            for (int i = 0; i < results.size(); i++)
            {
                JSONObject item = results.getJSONObject(i);
                if (item == null)
                {
                    continue;
                }
                Object words = item.get("words");
                if (words instanceof JSONObject)
                {
                    addLine(lines, (JSONObject) words);
                }
                else if (words instanceof JSONArray)
                {
                    JSONArray wordArray = (JSONArray) words;
                    for (int j = 0; j < wordArray.size(); j++)
                    {
                        Object word = wordArray.get(j);
                        if (word instanceof JSONObject)
                        {
                            addLine(lines, (JSONObject) word);
                        }
                    }
                }
                else
                {
                    String text = firstNonEmpty(item.getString("word"), item.getString("text"));
                    if (StringUtils.isNotEmpty(text))
                    {
                        lines.add(new OcrLine(text, item));
                    }
                }
            }
        }
        if (lines.isEmpty())
        {
            JSONArray wordsResult = response.getJSONArray("words_result");
            if (wordsResult != null)
            {
                for (int i = 0; i < wordsResult.size(); i++)
                {
                    JSONObject item = wordsResult.getJSONObject(i);
                    if (item == null)
                    {
                        continue;
                    }
                    String text = firstNonEmpty(item.getString("words"), item.getString("word"));
                    if (StringUtils.isNotEmpty(text))
                    {
                        lines.add(new OcrLine(text, item));
                    }
                }
            }
        }
        return lines;
    }

    /**
     * 追加一行识别结果
     *
     * @param lines 识别行集合
     * @param words 行节点
     */
    private void addLine(List<OcrLine> lines, JSONObject words)
    {
        String text = firstNonEmpty(words.getString("word"), words.getString("text"));
        if (StringUtils.isEmpty(text))
        {
            return;
        }
        JSONObject rect = words.getJSONObject("words_location");
        if (rect == null)
        {
            rect = words.getJSONObject("rect");
        }
        if (rect == null)
        {
            rect = words.getJSONObject("location");
        }
        lines.add(new OcrLine(text, rect));
    }

    /**
     * 按题号归并：阿拉伯数字题号开启新题，中文数字大题号作为下一题的前缀
     *
     * @param lines 已排序的识别行
     * @return 分组
     */
    private List<List<OcrLine>> groupByQuestionNumber(List<OcrLine> lines)
    {
        List<List<OcrLine>> groups = new ArrayList<List<OcrLine>>();
        List<OcrLine> current = null;
        String pendingSection = null;
        for (OcrLine line : lines)
        {
            if (SECTION_START.matcher(line.text).find() && !QUESTION_START.matcher(line.text).find())
            {
                pendingSection = line.text;
                current = null;
                continue;
            }
            if (QUESTION_START.matcher(line.text).find())
            {
                current = new ArrayList<OcrLine>();
                if (pendingSection != null)
                {
                    current.add(new OcrLine(pendingSection, null));
                    pendingSection = null;
                }
                groups.add(current);
                current.add(line);
                continue;
            }
            if (current != null)
            {
                current.add(line);
            }
        }
        return groups;
    }

    /**
     * 无题号时按行间距归并，避免整页被当成一题
     *
     * @param lines 已排序的识别行
     * @return 分组
     */
    private List<List<OcrLine>> groupByVerticalGap(List<OcrLine> lines)
    {
        List<List<OcrLine>> groups = new ArrayList<List<OcrLine>>();
        List<Integer> heights = new ArrayList<Integer>();
        for (OcrLine line : lines)
        {
            if (line.hasRect && line.height > 0)
            {
                heights.add(line.height);
            }
        }
        int median = median(heights);
        int threshold = Math.max(24, (int) (median * 1.4));
        List<OcrLine> current = new ArrayList<OcrLine>();
        int lastBottom = -1;
        for (OcrLine line : lines)
        {
            if (!current.isEmpty() && line.hasRect && lastBottom > 0 && line.top - lastBottom > threshold)
            {
                groups.add(current);
                current = new ArrayList<OcrLine>();
            }
            current.add(line);
            if (line.hasRect)
            {
                lastBottom = line.top + line.height;
            }
        }
        if (!current.isEmpty())
        {
            groups.add(current);
        }
        return groups;
    }

    /**
     * 合并一题的文本与包围盒
     *
     * @param index 题目序号
     * @param lines 题目包含的行
     * @return 题目图块
     */
    private WbQuestionBlock buildBlock(int index, List<OcrLine> lines)
    {
        StringBuilder text = new StringBuilder();
        Integer left = null;
        Integer top = null;
        Integer right = null;
        Integer bottom = null;
        for (OcrLine line : lines)
        {
            if (StringUtils.isNotEmpty(line.text))
            {
                if (text.length() > 0)
                {
                    text.append("\n");
                }
                text.append(line.text);
            }
            if (!line.hasRect)
            {
                continue;
            }
            left = left == null ? line.left : Math.min(left, line.left);
            top = top == null ? line.top : Math.min(top, line.top);
            right = right == null ? line.left + line.width : Math.max(right, line.left + line.width);
            bottom = bottom == null ? line.top + line.height : Math.max(bottom, line.top + line.height);
        }
        if (text.length() == 0 && left == null)
        {
            return null;
        }
        WbQuestionBlock block = new WbQuestionBlock();
        block.setIndex(index);
        block.setText(text.toString());
        if (left != null && right != null && top != null && bottom != null)
        {
            // 四周留4像素，避免裁掉笔画
            block.setLeft(Math.max(0, left - 4));
            block.setTop(Math.max(0, top - 4));
            block.setWidth(right - left + 8);
            block.setHeight(bottom - top + 8);
        }
        return block;
    }

    private int median(List<Integer> values)
    {
        if (values.isEmpty())
        {
            return 20;
        }
        List<Integer> sorted = new ArrayList<Integer>(values);
        sorted.sort(Comparator.naturalOrder());
        return sorted.get(sorted.size() / 2);
    }

    private String firstNonEmpty(String first, String second)
    {
        return StringUtils.isNotEmpty(first) ? first : second;
    }

    /**
     * OCR识别行
     */
    private static class OcrLine
    {
        private final String text;

        private final boolean hasRect;

        private final int left;

        private final int top;

        private final int width;

        private final int height;

        OcrLine(String text, JSONObject rect)
        {
            this.text = StringUtils.trim(text);
            Integer rectLeft = rect == null ? null : getInt(rect, "left");
            Integer rectTop = rect == null ? null : getInt(rect, "top");
            Integer rectWidth = rect == null ? null : getInt(rect, "width");
            Integer rectHeight = rect == null ? null : getInt(rect, "height");
            this.hasRect = rectLeft != null && rectTop != null && rectWidth != null && rectHeight != null;
            this.left = hasRect ? rectLeft : 0;
            this.top = hasRect ? rectTop : 0;
            this.width = hasRect ? rectWidth : 0;
            this.height = hasRect ? rectHeight : 0;
        }
    }

    private static Integer getInt(JSONObject object, String key)
    {
        Object value = object.get(key);
        if (value == null)
        {
            return null;
        }
        try
        {
            return (int) Math.round(Double.parseDouble(String.valueOf(value)));
        }
        catch (NumberFormatException e)
        {
            return null;
        }
    }

    /**
     * 图片转为base64并校验大小
     *
     * @param imageBytes 图片字节
     * @return base64字符串
     */
    private String encodeImage(byte[] imageBytes)
    {
        if (imageBytes == null || imageBytes.length == 0)
        {
            throw new ServiceException("图片内容不能为空");
        }
        String base64 = Base64.getEncoder().encodeToString(imageBytes);
        if (base64.length() > properties.getMaxImageBase64Length())
        {
            throw new ServiceException("图片过大，百度OCR要求base64编码后不超过4M，请压缩后重试");
        }
        return base64;
    }

    private String stripBase64Prefix(String base64)
    {
        int index = base64.indexOf("base64,");
        return index >= 0 ? base64.substring(index + 7) : base64;
    }

    /**
     * 调用百度接口（application/x-www-form-urlencoded）
     *
     * @param url 接口地址
     * @param form 表单参数
     * @return 接口返回JSON
     */
    private JSONObject postForm(String url, Map<String, String> form)
    {
        String token = getAccessToken();
        StringBuilder body = new StringBuilder();
        for (Map.Entry<String, String> entry : form.entrySet())
        {
            if (body.length() > 0)
            {
                body.append("&");
            }
            body.append(encode(entry.getKey())).append("=").append(encode(entry.getValue()));
        }
        HttpRequest request = HttpRequest.newBuilder(URI.create(url + "?access_token=" + encode(token)))
                .timeout(Duration.ofMillis(properties.getReadTimeout()))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(body.toString(), StandardCharsets.UTF_8))
                .build();
        try
        {
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (response.statusCode() != 200)
            {
                throw new ServiceException("百度OCR接口请求失败，HTTP状态码：" + response.statusCode());
            }
            JSONObject json = JSON.parseObject(response.body());
            if (json == null)
            {
                throw new ServiceException("百度OCR接口返回内容为空");
            }
            checkApiError(json, "百度OCR接口");
            return json;
        }
        catch (IOException e)
        {
            log.error("调用百度OCR接口异常, url={}", url, e);
            throw new ServiceException("调用百度OCR接口失败：" + e.getMessage());
        }
        catch (InterruptedException e)
        {
            Thread.currentThread().interrupt();
            throw new ServiceException("调用百度OCR接口被中断");
        }
    }

    /**
     * 获取access_token，带内存缓存与提前过期
     *
     * @return access_token
     */
    private String getAccessToken()
    {
        long now = System.currentTimeMillis();
        if (StringUtils.isNotEmpty(accessToken) && now < accessTokenExpireAt)
        {
            return accessToken;
        }
        synchronized (this)
        {
            if (StringUtils.isNotEmpty(accessToken) && System.currentTimeMillis() < accessTokenExpireAt)
            {
                return accessToken;
            }
            assertConfigured();
            String url = properties.getTokenUrl() + "?grant_type=client_credentials"
                    + "&client_id=" + encode(properties.getApiKey())
                    + "&client_secret=" + encode(properties.getSecretKey());
            HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                    .timeout(Duration.ofMillis(properties.getReadTimeout()))
                    .GET()
                    .build();
            try
            {
                HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
                if (response.statusCode() != 200)
                {
                    throw new ServiceException("获取百度OCR access_token失败，HTTP状态码：" + response.statusCode());
                }
                JSONObject json = JSON.parseObject(response.body());
                if (json == null)
                {
                    throw new ServiceException("获取百度OCR access_token失败，返回内容为空");
                }
                checkApiError(json, "获取百度OCR access_token");
                String token = json.getString("access_token");
                if (StringUtils.isEmpty(token))
                {
                    throw new ServiceException("获取百度OCR access_token失败：" + abbreviate(response.body()));
                }
                long expiresIn = json.getLongValue("expires_in", 2592000L);
                // 提前5分钟过期，避免边界失效
                accessTokenExpireAt = System.currentTimeMillis() + Math.max(expiresIn - 300, 60) * 1000L;
                accessToken = token;
                return token;
            }
            catch (IOException e)
            {
                log.error("获取百度OCR access_token异常", e);
                throw new ServiceException("获取百度OCR access_token失败：" + e.getMessage());
            }
            catch (InterruptedException e)
            {
                Thread.currentThread().interrupt();
                throw new ServiceException("获取百度OCR access_token被中断");
            }
        }
    }

    /**
     * 校验密钥配置
     */
    private void assertConfigured()
    {
        if (StringUtils.isEmpty(properties.getApiKey()) || StringUtils.isEmpty(properties.getSecretKey()))
        {
            throw new ServiceException("百度OCR密钥未配置：请设置环境变量 BAIDU_OCR_API_KEY、BAIDU_OCR_SECRET_KEY，"
                    + "或启动参数 --wrongbook.baidu.api-key=xxx --wrongbook.baidu.secret-key=xxx");
        }
    }

    /**
     * 校验百度接口业务错误
     *
     * @param json 返回JSON
     * @param action 操作描述
     */
    private void checkApiError(JSONObject json, String action)
    {
        String error = json.getString("error");
        if (StringUtils.isNotEmpty(error))
        {
            String description = json.getString("error_description");
            throw new ServiceException(action + "失败：[" + error + "] " + StringUtils.defaultString(description));
        }
        Integer code = json.getInteger("error_code");
        if (code != null && code.intValue() != 0)
        {
            String message = json.getString("error_msg");
            throw new ServiceException(action + "失败：" + friendlyMessage(code, message));
        }
    }

    /**
     * 常见错误码转可读提示
     *
     * @param code 错误码
     * @param message 原始错误信息
     * @return 提示
     */
    private String friendlyMessage(int code, String message)
    {
        String hint;
        switch (code)
        {
            case 1:
                hint = "百度服务未知错误";
                break;
            case 2:
                hint = "百度服务暂不可用，请稍后重试";
                break;
            case 3:
                hint = "不支持的接口";
                break;
            case 4:
                hint = "请求总量超限";
                break;
            case 6:
                hint = "无该接口权限（未开通或未购买），请到百度智能云控制台开通对应OCR服务";
                break;
            case 14:
                hint = "IAM认证失败，请检查账号权限";
                break;
            case 17:
                hint = "当日调用量已超限";
                break;
            case 18:
                hint = "请求频率超限（QPS），请稍后重试";
                break;
            case 19:
                hint = "调用总量已达上限";
                break;
            case 100:
            case 216100:
                hint = "请求参数不合法";
                break;
            case 110:
            case 111:
                hint = "access_token无效或已过期，请检查密钥配置";
                break;
            case 216200:
                hint = "图片内容为空";
                break;
            case 216201:
            case 282810:
                hint = "图片格式不支持，请上传jpg/png/bmp格式图片";
                break;
            case 216202:
                hint = "图片大小超出限制";
                break;
            case 216630:
                hint = "图片识别失败，请更换清晰图片";
                break;
            case 282003:
                hint = "缺少必要参数";
                break;
            case 282000:
                hint = "百度服务内部错误，请稍后重试";
                break;
            case 282102:
                hint = "未检测到目标，请确认图片包含完整试卷内容";
                break;
            case 282103:
                hint = "接口权限不足，请检查账号是否开通该服务";
                break;
            case 282110:
            case 282111:
            case 282112:
            case 282113:
            case 282114:
                hint = "图片URL不可访问或响应异常";
                break;
            case 283300:
                hint = "返回结果解析失败";
                break;
            default:
                hint = "接口返回错误";
                break;
        }
        return "[" + code + "] " + hint + (StringUtils.isEmpty(message) ? "" : "，" + message);
    }

    private String encode(String value)
    {
        return URLEncoder.encode(StringUtils.defaultString(value), StandardCharsets.UTF_8);
    }

    private String abbreviate(String text)
    {
        if (text == null)
        {
            return "";
        }
        return text.length() > 300 ? text.substring(0, 300) + "..." : text;
    }
}
