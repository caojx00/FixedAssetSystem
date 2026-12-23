package com.sciclife.wrongbook.util;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;
import com.sciclife.common.config.RuoYiConfig;
import com.sciclife.common.constant.Constants;
import com.sciclife.common.exception.ServiceException;
import com.sciclife.common.utils.StringUtils;
import com.sciclife.common.utils.file.FileUploadUtils;
import com.sciclife.common.utils.file.MimeTypeUtils;

/**
 * 错题本文件存储：沿用若依上传目录与 /profile 映射，不另起存储
 *
 * @author ruoyi
 */
@Component
public class WbFileStorage
{
    /**
     * 上传图片到若依默认上传目录
     *
     * @param file 图片文件
     * @return 访问路径（/profile/upload/...）
     */
    public String uploadImage(MultipartFile file)
    {
        if (file == null || file.isEmpty())
        {
            throw new ServiceException("上传图片不能为空");
        }
        try
        {
            return FileUploadUtils.upload(RuoYiConfig.getUploadPath(), file, MimeTypeUtils.IMAGE_EXTENSION);
        }
        catch (Exception e)
        {
            throw new ServiceException("图片上传失败：" + e.getMessage());
        }
    }

    /**
     * 读取 /profile 下的文件
     *
     * @param profilePath 访问路径（/profile/...）
     * @return 文件字节
     */
    public byte[] read(String profilePath)
    {
        File file = resolve(profilePath);
        if (!file.isFile())
        {
            throw new ServiceException("文件不存在：" + profilePath);
        }
        try
        {
            return Files.readAllBytes(file.toPath());
        }
        catch (IOException e)
        {
            throw new ServiceException("读取文件失败：" + e.getMessage());
        }
    }

    /**
     * 保存文件到 /profile 下指定子目录
     *
     * @param data 文件字节
     * @param subDir 子目录，如 wrongbook/paper
     * @param fileName 文件名
     * @return 访问路径（/profile/wrongbook/paper/xxx）
     */
    public String save(byte[] data, String subDir, String fileName)
    {
        String baseDir = RuoYiConfig.getProfile() + "/" + subDir;
        try
        {
            File file = FileUploadUtils.getAbsoluteFile(baseDir, fileName);
            try (FileOutputStream out = new FileOutputStream(file))
            {
                out.write(data);
            }
            return FileUploadUtils.getPathFileName(baseDir, fileName);
        }
        catch (IOException e)
        {
            throw new ServiceException("保存文件失败：" + e.getMessage());
        }
    }

    /**
     * 解析 /profile 路径为本地文件，并做目录穿越校验
     *
     * @param profilePath 访问路径
     * @return 本地文件
     */
    public File resolve(String profilePath)
    {
        if (StringUtils.isEmpty(profilePath))
        {
            throw new ServiceException("文件路径不能为空");
        }
        String suffix = profilePath;
        if (suffix.startsWith(Constants.RESOURCE_PREFIX))
        {
            suffix = suffix.substring(Constants.RESOURCE_PREFIX.length());
        }
        File base = new File(RuoYiConfig.getProfile()).getAbsoluteFile();
        File target = new File(base, suffix).getAbsoluteFile();
        if (!target.toPath().normalize().startsWith(base.toPath().normalize()))
        {
            throw new ServiceException("非法的文件路径：" + profilePath);
        }
        return target;
    }

    /**
     * 删除 /profile 下的文件，失败不抛异常
     *
     * @param profilePath 访问路径
     */
    public void deleteQuietly(String profilePath)
    {
        if (StringUtils.isEmpty(profilePath))
        {
            return;
        }
        try
        {
            File file = resolve(profilePath);
            if (file.isFile())
            {
                file.delete();
            }
        }
        catch (Exception ignored)
        {
            // 文件清理失败不影响主流程
        }
    }
}
