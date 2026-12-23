package com.sciclife.wrongbook.domain;

import com.sciclife.common.core.domain.BaseEntity;

/**
 * 拍照与切题记录表 wb_photo
 *
 * @author ruoyi
 */
public class WbPhoto extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 切题成功 */
    public static final String STATUS_SUCCESS = "0";

    /** 切题失败 */
    public static final String STATUS_FAIL = "1";

    /** 拍照记录ID */
    private Long photoId;

    /** 原图访问路径（/profile/...） */
    private String imagePath;

    /** 原图文件名 */
    private String imageName;

    /** 年级 */
    private String grade;

    /** 科目 */
    private String subject;

    /** 切题数量 */
    private Integer blockCount;

    /** 百度OCR原始返回，列表查询不返回 */
    private String ocrResult;

    /** 状态（0成功 1失败） */
    private String status;

    /** 所属部门ID */
    private Long deptId;

    public Long getPhotoId()
    {
        return photoId;
    }

    public void setPhotoId(Long photoId)
    {
        this.photoId = photoId;
    }

    public String getImagePath()
    {
        return imagePath;
    }

    public void setImagePath(String imagePath)
    {
        this.imagePath = imagePath;
    }

    public String getImageName()
    {
        return imageName;
    }

    public void setImageName(String imageName)
    {
        this.imageName = imageName;
    }

    public String getGrade()
    {
        return grade;
    }

    public void setGrade(String grade)
    {
        this.grade = grade;
    }

    public String getSubject()
    {
        return subject;
    }

    public void setSubject(String subject)
    {
        this.subject = subject;
    }

    public Integer getBlockCount()
    {
        return blockCount;
    }

    public void setBlockCount(Integer blockCount)
    {
        this.blockCount = blockCount;
    }

    public String getOcrResult()
    {
        return ocrResult;
    }

    public void setOcrResult(String ocrResult)
    {
        this.ocrResult = ocrResult;
    }

    public String getStatus()
    {
        return status;
    }

    public void setStatus(String status)
    {
        this.status = status;
    }

    public Long getDeptId()
    {
        return deptId;
    }

    public void setDeptId(Long deptId)
    {
        this.deptId = deptId;
    }
}
