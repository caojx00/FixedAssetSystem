package com.sciclife.fixmanage.audit;

import java.util.Arrays;
import jakarta.servlet.http.HttpServletRequest;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import com.sciclife.common.utils.SecurityUtils;
import com.sciclife.common.utils.ServletUtils;
import com.sciclife.common.utils.StringUtils;
import com.sciclife.common.utils.ip.IpUtils;
import com.sciclife.fixmanage.domain.AssetInfo;

/**
 * 固定资产审计日志工具
 *
 * <p>审计日志使用 log4j2 输出，logger 名称与 log4j2.xml 中的 ASSET_AUDIT 配置对应，
 * 单独写入 asset-audit.log，记录操作人、操作类型、资产标识、操作结果、客户端 IP 与请求地址。</p>
 *
 * @author ruoyi
 */
public final class AssetAuditLog
{
    /** 审计日志 logger 名称，需与 log4j2.xml 中的 logger 配置保持一致 */
    public static final String AUDIT_LOGGER_NAME = "ASSET_AUDIT";

    private static final Logger AUDIT = LogManager.getLogger(AUDIT_LOGGER_NAME);

    private static final String UNKNOWN = "unknown";

    /** 单条审计明细最大长度，避免日志被超大内容撑爆 */
    private static final int MAX_DETAIL_LENGTH = 1000;

    private AssetAuditLog()
    {
    }

    /**
     * 记录成功审计日志，操作人取当前登录用户
     *
     * @param operation 操作类型（新增、修改、删除、导入、导出等）
     * @param target 资产标识
     * @param detail 详细说明
     */
    public static void success(String operation, String target, String detail)
    {
        write(currentOperator(), operation, target, true, detail);
    }

    /**
     * 记录失败审计日志，操作人取当前登录用户
     *
     * @param operation 操作类型（新增、修改、删除、导入、导出等）
     * @param target 资产标识
     * @param detail 失败原因
     */
    public static void failure(String operation, String target, String detail)
    {
        write(currentOperator(), operation, target, false, detail);
    }

    /**
     * 记录成功审计日志，操作人由调用方指定（适用于导入等已持有操作人的场景）
     *
     * @param operator 操作人
     * @param operation 操作类型
     * @param target 资产标识
     * @param detail 详细说明
     */
    public static void successBy(String operator, String operation, String target, String detail)
    {
        write(defaultOperator(operator), operation, target, true, detail);
    }

    /**
     * 记录失败审计日志，操作人由调用方指定
     *
     * @param operator 操作人
     * @param operation 操作类型
     * @param target 资产标识
     * @param detail 失败原因
     */
    public static void failureBy(String operator, String operation, String target, String detail)
    {
        write(defaultOperator(operator), operation, target, false, detail);
    }

    /**
     * 拼装单个资产的审计标识
     *
     * @param assetInfo 资产信息
     * @return 资产标识
     */
    public static String target(AssetInfo assetInfo)
    {
        if (assetInfo == null)
        {
            return "asset=null";
        }
        return "assetId=" + assetInfo.getAssetId() + ", assetCode=" + assetInfo.getAssetCode()
                + ", assetName=" + assetInfo.getAssetName();
    }

    /**
     * 拼装批量资产ID的审计标识
     *
     * @param assetIds 资产ID数组
     * @return 资产标识
     */
    public static String target(Long[] assetIds)
    {
        return "assetIds=" + (assetIds == null ? "[]" : Arrays.toString(assetIds));
    }

    private static void write(String operator, String operation, String target, boolean success, String detail)
    {
        String ip = currentIp();
        String uri = currentUri();
        String detailText = abbreviate(detail);
        if (success)
        {
            AUDIT.info("operation={} | operator={} | target={} | result=成功 | ip={} | uri={} | detail={}",
                    operation, operator, target, ip, uri, detailText);
        }
        else
        {
            AUDIT.warn("operation={} | operator={} | target={} | result=失败 | ip={} | uri={} | detail={}",
                    operation, operator, target, ip, uri, detailText);
        }
    }

    /**
     * 获取当前登录用户，脱离 Web 请求上下文时返回 unknown，避免审计日志影响主流程
     */
    private static String currentOperator()
    {
        try
        {
            return defaultOperator(SecurityUtils.getUsername());
        }
        catch (Exception e)
        {
            return UNKNOWN;
        }
    }

    private static String defaultOperator(String operator)
    {
        return StringUtils.isEmpty(operator) ? UNKNOWN : operator;
    }

    private static String currentIp()
    {
        try
        {
            return StringUtils.defaultString(IpUtils.getIpAddr(), UNKNOWN);
        }
        catch (Exception e)
        {
            return UNKNOWN;
        }
    }

    private static String currentUri()
    {
        try
        {
            HttpServletRequest request = ServletUtils.getRequest();
            return request == null ? UNKNOWN : StringUtils.defaultString(request.getRequestURI(), UNKNOWN);
        }
        catch (Exception e)
        {
            return UNKNOWN;
        }
    }

    private static String abbreviate(String detail)
    {
        String value = StringUtils.defaultString(detail).replace('\r', ' ').replace('\n', ' ');
        if (value.length() > MAX_DETAIL_LENGTH)
        {
            return value.substring(0, MAX_DETAIL_LENGTH) + "...";
        }
        return value;
    }
}
