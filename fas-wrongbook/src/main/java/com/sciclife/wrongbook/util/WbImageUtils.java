package com.sciclife.wrongbook.util;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import javax.imageio.ImageIO;
import org.springframework.stereotype.Component;
import com.sciclife.common.exception.ServiceException;

/**
 * 图片处理工具：按OCR返回的坐标切图
 *
 * @author ruoyi
 */
@Component
public class WbImageUtils
{
    /**
     * 读取图片
     *
     * @param data 图片字节
     * @return 图片对象
     */
    public BufferedImage read(byte[] data)
    {
        try
        {
            BufferedImage image = ImageIO.read(new java.io.ByteArrayInputStream(data));
            if (image == null)
            {
                throw new ServiceException("图片格式不支持，请上传jpg/png/bmp格式图片");
            }
            return image;
        }
        catch (IOException e)
        {
            throw new ServiceException("读取图片失败：" + e.getMessage());
        }
    }

    /**
     * 按坐标裁剪并转为PNG字节
     *
     * @param source 原图
     * @param left 横向偏移
     * @param top 纵向偏移
     * @param width 宽度
     * @param height 高度
     * @return PNG字节，坐标非法时返回null
     */
    public byte[] cropToPng(BufferedImage source, Integer left, Integer top, Integer width, Integer height)
    {
        if (source == null || left == null || top == null || width == null || height == null)
        {
            return null;
        }
        int x = Math.max(left, 0);
        int y = Math.max(top, 0);
        int w = Math.min(width, source.getWidth() - x);
        int h = Math.min(height, source.getHeight() - y);
        if (w <= 0 || h <= 0)
        {
            return null;
        }
        BufferedImage sub = source.getSubimage(x, y, w, h);
        return toPng(sub);
    }

    /**
     * 转为PNG字节
     *
     * @param image 图片
     * @return PNG字节
     */
    public byte[] toPng(BufferedImage image)
    {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream())
        {
            ImageIO.write(image, "png", out);
            return out.toByteArray();
        }
        catch (IOException e)
        {
            throw new ServiceException("图片转换失败：" + e.getMessage());
        }
    }
}
