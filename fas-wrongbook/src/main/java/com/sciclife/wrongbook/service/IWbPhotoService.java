package com.sciclife.wrongbook.service;

import java.util.List;
import org.springframework.web.multipart.MultipartFile;
import com.sciclife.wrongbook.domain.WbPhoto;
import com.sciclife.wrongbook.domain.WbSplitResult;

/**
 * 拍照与切题 服务层
 *
 * @author ruoyi
 */
public interface IWbPhotoService
{
    /**
     * 上传试卷图片并调用百度OCR切题
     *
     * @param file 试卷图片
     * @param grade 年级（可选）
     * @param subject 科目（可选）
     * @param createBy 创建人
     * @param deptId 部门ID
     * @return 拍照记录与切题结果
     */
    public WbSplitResult split(MultipartFile file, String grade, String subject, String createBy, Long deptId);

    /**
     * 试卷去手写
     *
     * @param file 待处理图片（与imagePath二选一）
     * @param imagePath 已上传图片的/profile路径
     * @return 去手写后的图片访问路径
     */
    public String deHandwriting(MultipartFile file, String imagePath);

    /**
     * 查询拍照记录集合
     *
     * @param wbPhoto 查询条件
     * @return 拍照记录集合
     */
    public List<WbPhoto> selectWbPhotoList(WbPhoto wbPhoto);

    /**
     * 查询拍照记录详情
     *
     * @param photoId 拍照记录ID
     * @return 拍照记录
     */
    public WbPhoto selectWbPhotoByPhotoId(Long photoId);

    /**
     * 批量删除拍照记录
     *
     * @param photoIds 拍照记录ID数组
     * @return 结果
     */
    public int deleteWbPhotoByPhotoIds(Long[] photoIds);
}
