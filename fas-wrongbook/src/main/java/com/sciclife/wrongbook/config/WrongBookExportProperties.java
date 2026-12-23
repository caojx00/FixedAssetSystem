package com.sciclife.wrongbook.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 试卷导出配置
 *
 * @author ruoyi
 */
@Component
@ConfigurationProperties(prefix = "wrongbook.export")
public class WrongBookExportProperties
{
    /**
     * PDF中文字体文件路径，支持ttf/ttc（ttc可写 字体.ttc,0 指定索引）。
     * 为空时自动在常见系统字体目录中查找，找不到则回退OpenPDF内置宋体。
     */
    private String pdfFontPath;

    public String getPdfFontPath()
    {
        return pdfFontPath;
    }

    public void setPdfFontPath(String pdfFontPath)
    {
        this.pdfFontPath = pdfFontPath;
    }
}
