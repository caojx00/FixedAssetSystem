package com.sciclife.wrongbook.export;

import java.io.File;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import com.lowagie.text.pdf.BaseFont;
import com.sciclife.common.utils.StringUtils;
import com.sciclife.wrongbook.config.WrongBookExportProperties;

/**
 * PDF中文字体提供者
 *
 * <p>优先嵌入配置的中文字体（ttf/ttc），其次尝试常见系统中文字体，
 * 最后回退OpenPDF内置的宋体（STSong-Light）。</p>
 *
 * @author ruoyi
 */
@Component
public class WbPdfFontProvider
{
    private static final Logger log = LoggerFactory.getLogger(WbPdfFontProvider.class);

    /** 常见系统中文字体（ttc需带索引） */
    private static final String[] SYSTEM_FONT_CANDIDATES = {
            "/usr/share/fonts/truetype/wqy/wqy-zenhei.ttc,0",
            "/usr/share/fonts/opentype/noto/NotoSansCJK-Regular.ttc,2",
            "/usr/share/fonts/truetype/noto/NotoSansCJK-Regular.ttc,2",
            "/usr/share/fonts/opentype/noto/NotoSerifCJK-Regular.ttc,2",
            "/usr/share/fonts/truetype/arphic/uming.ttc,0",
            "/usr/share/fonts/truetype/simsun.ttc,0",
            "C:/Windows/Fonts/simsun.ttc,0",
            "C:/Windows/Fonts/msyh.ttc,0"
    };

    /** OpenPDF内置中文字体 */
    private static final String BUILTIN_FONT = "STSong-Light";

    /** OpenPDF内置中文字体编码 */
    private static final String BUILTIN_ENCODING = "UniGB-UCS2-H";

    @Autowired
    private WrongBookExportProperties properties;

    private volatile BaseFont baseFont;

    /**
     * 获取中文字体
     *
     * @return 字体
     */
    public BaseFont getBaseFont()
    {
        BaseFont font = baseFont;
        if (font != null)
        {
            return font;
        }
        synchronized (this)
        {
            if (baseFont == null)
            {
                baseFont = resolveBaseFont();
            }
            return baseFont;
        }
    }

    private BaseFont resolveBaseFont()
    {
        String configured = StringUtils.trim(properties.getPdfFontPath());
        if (StringUtils.isNotEmpty(configured))
        {
            BaseFont font = tryCreate(configured);
            if (font != null)
            {
                log.info("PDF导出使用配置字体：{}", configured);
                return font;
            }
            log.warn("PDF导出配置字体不可用，将尝试系统字体：{}", configured);
        }
        for (String candidate : SYSTEM_FONT_CANDIDATES)
        {
            if (!new File(stripIndex(candidate)).exists())
            {
                continue;
            }
            BaseFont font = tryCreate(candidate);
            if (font != null)
            {
                log.info("PDF导出使用系统字体：{}", candidate);
                return font;
            }
        }
        BaseFont font = tryCreate(BUILTIN_FONT);
        if (font != null)
        {
            log.info("PDF导出使用OpenPDF内置字体：{}", BUILTIN_FONT);
            return font;
        }
        log.error("PDF中文字体加载失败");
        throw new IllegalStateException("PDF中文字体加载失败，请通过 wrongbook.export.pdf-font-path 配置可用的ttf/ttc字体");
    }

    private BaseFont tryCreate(String fontPath)
    {
        try
        {
            if (BUILTIN_FONT.equals(fontPath))
            {
                return BaseFont.createFont(fontPath, BUILTIN_ENCODING, BaseFont.NOT_EMBEDDED);
            }
            return BaseFont.createFont(fontPath, BaseFont.IDENTITY_H, BaseFont.EMBEDDED);
        }
        catch (Exception e)
        {
            log.debug("字体加载失败：{}", fontPath, e);
            return null;
        }
    }

    /**
     * 去掉 字体路径,索引 中的索引部分
     *
     * @param fontPath 字体路径
     * @return 文件路径
     */
    private String stripIndex(String fontPath)
    {
        int index = fontPath.lastIndexOf(',');
        if (index > 0 && index > fontPath.lastIndexOf('/') && index > fontPath.lastIndexOf('\\'))
        {
            String suffix = fontPath.substring(index + 1);
            if (suffix.matches("\\d+"))
            {
                return fontPath.substring(0, index);
            }
        }
        return fontPath;
    }
}
