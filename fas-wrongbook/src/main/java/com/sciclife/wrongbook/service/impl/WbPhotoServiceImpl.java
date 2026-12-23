package com.sciclife.wrongbook.service.impl;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import com.sciclife.common.exception.ServiceException;
import com.sciclife.common.utils.StringUtils;
import com.sciclife.common.utils.uuid.IdUtils;
import com.sciclife.wrongbook.client.BaiduOcrClient;
import com.sciclife.wrongbook.constant.WbConstants;
import com.sciclife.wrongbook.domain.WbOcrResult;
import com.sciclife.wrongbook.domain.WbPhoto;
import com.sciclife.wrongbook.domain.WbQuestionBlock;
import com.sciclife.wrongbook.domain.WbSplitResult;
import com.sciclife.wrongbook.mapper.WbPhotoMapper;
import com.sciclife.wrongbook.service.IWbPhotoService;
import com.sciclife.wrongbook.util.WbFileStorage;
import com.sciclife.wrongbook.util.WbImageUtils;

/**
 * 拍照与切题 服务层处理
 *
 * @author ruoyi
 */
@Service
public class WbPhotoServiceImpl implements IWbPhotoService
{
    /** 题目切图保存目录 */
    private static final String SPLIT_DIR = "wrongbook/split";

    /** 去手写图片保存目录 */
    private static final String CLEAN_DIR = "wrongbook/clean";

    @Autowired
    private WbPhotoMapper wbPhotoMapper;

    @Autowired
    private BaiduOcrClient baiduOcrClient;

    @Autowired
    private WbFileStorage wbFileStorage;

    @Autowired
    private WbImageUtils wbImageUtils;

    @Override
    public WbSplitResult split(MultipartFile file, String grade, String subject, String createBy, Long deptId)
    {
        String gradeValue = normalizeOptional("年级", grade, WbConstants.GRADES);
        String subjectValue = normalizeOptional("科目", subject, WbConstants.SUBJECTS);

        String imagePath = wbFileStorage.uploadImage(file);
        byte[] imageBytes = wbFileStorage.read(imagePath);
        WbOcrResult ocrResult;
        try
        {
            ocrResult = baiduOcrClient.analyzePaper(imageBytes);
        }
        catch (RuntimeException e)
        {
            // 识别失败时清理已上传的原图，避免产生无主文件
            wbFileStorage.deleteQuietly(imagePath);
            throw e;
        }

        BufferedImage source = wbImageUtils.read(imageBytes);
        for (WbQuestionBlock block : ocrResult.getBlocks())
        {
            byte[] png = wbImageUtils.cropToPng(source, block.getLeft(), block.getTop(), block.getWidth(), block.getHeight());
            if (png != null)
            {
                block.setImagePath(wbFileStorage.save(png, SPLIT_DIR, "split_" + IdUtils.fastSimpleUUID() + ".png"));
            }
        }

        WbPhoto photo = new WbPhoto();
        photo.setImagePath(imagePath);
        photo.setImageName(truncate(file.getOriginalFilename(), 255));
        photo.setGrade(gradeValue);
        photo.setSubject(subjectValue);
        photo.setBlockCount(ocrResult.getBlocks().size());
        photo.setOcrResult(ocrResult.getRawJson());
        photo.setStatus(WbPhoto.STATUS_SUCCESS);
        photo.setCreateBy(createBy);
        photo.setDeptId(deptId);
        wbPhotoMapper.insertWbPhoto(photo);

        WbSplitResult result = new WbSplitResult();
        result.setPhoto(photo);
        result.setBlocks(ocrResult.getBlocks());
        return result;
    }

    @Override
    public String deHandwriting(MultipartFile file, String imagePath)
    {
        byte[] imageBytes;
        if (file != null && !file.isEmpty())
        {
            try
            {
                imageBytes = file.getBytes();
            }
            catch (IOException e)
            {
                throw new ServiceException("读取上传图片失败：" + e.getMessage());
            }
        }
        else if (StringUtils.isNotEmpty(imagePath))
        {
            imageBytes = wbFileStorage.read(imagePath);
        }
        else
        {
            throw new ServiceException("请上传图片或传入已上传图片路径imagePath");
        }

        // 校验图片可读，避免把非图片内容送给百度接口
        wbImageUtils.read(imageBytes);
        byte[] cleanBytes = baiduOcrClient.removeHandwriting(imageBytes);
        byte[] png = wbImageUtils.toPng(wbImageUtils.read(cleanBytes));
        return wbFileStorage.save(png, CLEAN_DIR, "clean_" + IdUtils.fastSimpleUUID() + ".png");
    }

    @Override
    public List<WbPhoto> selectWbPhotoList(WbPhoto wbPhoto)
    {
        return wbPhotoMapper.selectWbPhotoList(wbPhoto);
    }

    @Override
    public WbPhoto selectWbPhotoByPhotoId(Long photoId)
    {
        WbPhoto photo = wbPhotoMapper.selectWbPhotoByPhotoId(photoId);
        if (photo == null)
        {
            throw new ServiceException("拍照记录不存在");
        }
        return photo;
    }

    @Override
    public int deleteWbPhotoByPhotoIds(Long[] photoIds)
    {
        return wbPhotoMapper.deleteWbPhotoByPhotoIds(photoIds);
    }

    /**
     * 校验可选的年级/科目
     *
     * @param label 字段名
     * @param value 字段值
     * @param allowed 可选值
     * @return 去空格后的值，空值返回null
     */
    private String normalizeOptional(String label, String value, java.util.Set<String> allowed)
    {
        String trimmed = StringUtils.trim(value);
        if (StringUtils.isEmpty(trimmed))
        {
            return null;
        }
        if (!allowed.contains(trimmed))
        {
            throw new ServiceException(label + "【" + trimmed + "】不在可选范围：" + StringUtils.join(allowed, "、"));
        }
        return trimmed;
    }

    private String truncate(String value, int maxLength)
    {
        if (value == null)
        {
            return "";
        }
        return value.length() > maxLength ? value.substring(0, maxLength) : value;
    }
}
