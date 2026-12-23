package com.sciclife.wrongbook.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 百度OCR配置
 *
 * <p>支持环境变量与启动参数覆盖，禁止把密钥写入代码或提交到仓库：</p>
 * <pre>
 * 环境变量：BAIDU_OCR_APP_ID / BAIDU_OCR_API_KEY / BAIDU_OCR_SECRET_KEY
 * 启动参数：--wrongbook.baidu.app-id=... --wrongbook.baidu.api-key=... --wrongbook.baidu.secret-key=...
 * </pre>
 *
 * @author ruoyi
 */
@Component
@ConfigurationProperties(prefix = "wrongbook.baidu")
public class BaiduOcrProperties
{
    /** 应用APPID */
    private String appId;

    /** 应用API Key */
    private String apiKey;

    /** 应用Secret Key */
    private String secretKey;

    /** 获取access_token地址 */
    private String tokenUrl = "https://aip.baidubce.com/oauth/2.0/token";

    /** 试卷分析与识别地址 */
    private String docAnalysisUrl = "https://aip.baidubce.com/rest/2.0/ocr/v1/doc_analysis";

    /** 试卷去手写地址 */
    private String removeHandwritingUrl = "https://aip.baidubce.com/rest/2.0/ocr/v1/remove_handwriting";

    /** 连接超时（毫秒） */
    private int connectTimeout = 5000;

    /** 读取超时（毫秒） */
    private int readTimeout = 30000;

    /** 百度接口要求的图片base64最大长度（4M） */
    private int maxImageBase64Length = 4 * 1024 * 1024;

    public String getAppId()
    {
        return appId;
    }

    public void setAppId(String appId)
    {
        this.appId = appId;
    }

    public String getApiKey()
    {
        return apiKey;
    }

    public void setApiKey(String apiKey)
    {
        this.apiKey = apiKey;
    }

    public String getSecretKey()
    {
        return secretKey;
    }

    public void setSecretKey(String secretKey)
    {
        this.secretKey = secretKey;
    }

    public String getTokenUrl()
    {
        return tokenUrl;
    }

    public void setTokenUrl(String tokenUrl)
    {
        this.tokenUrl = tokenUrl;
    }

    public String getDocAnalysisUrl()
    {
        return docAnalysisUrl;
    }

    public void setDocAnalysisUrl(String docAnalysisUrl)
    {
        this.docAnalysisUrl = docAnalysisUrl;
    }

    public String getRemoveHandwritingUrl()
    {
        return removeHandwritingUrl;
    }

    public void setRemoveHandwritingUrl(String removeHandwritingUrl)
    {
        this.removeHandwritingUrl = removeHandwritingUrl;
    }

    public int getConnectTimeout()
    {
        return connectTimeout;
    }

    public void setConnectTimeout(int connectTimeout)
    {
        this.connectTimeout = connectTimeout;
    }

    public int getReadTimeout()
    {
        return readTimeout;
    }

    public void setReadTimeout(int readTimeout)
    {
        this.readTimeout = readTimeout;
    }

    public int getMaxImageBase64Length()
    {
        return maxImageBase64Length;
    }

    public void setMaxImageBase64Length(int maxImageBase64Length)
    {
        this.maxImageBase64Length = maxImageBase64Length;
    }
}
