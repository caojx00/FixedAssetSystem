package com.sciclife.wrongbook.domain;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import com.sciclife.common.core.domain.BaseEntity;

/**
 * 错题表 wb_question
 *
 * @author ruoyi
 */
public class WbQuestion extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 错题ID */
    private Long questionId;

    /** 来源拍照记录ID */
    private Long photoId;

    /** 年级（小学一年级~高中三年级） */
    private String grade;

    /** 科目（语文、数学、英语、物理、化学、生物、历史、政治、地理） */
    private String subject;

    /** 题型 */
    private String questionType;

    /** 难度 */
    private String difficulty;

    /** 题干文本 */
    private String content;

    /** 答案 */
    private String answer;

    /** 解析 */
    private String analysis;

    /** 带笔迹原图路径 */
    private String originalImage;

    /** 去手写图路径 */
    private String cleanImage;

    /** 状态（0未掌握 1复习中 2已掌握） */
    private String status;

    /** 所属部门ID */
    private Long deptId;

    /** 关键字（题干、答案、解析模糊匹配，仅查询用） */
    private String keyword;

    public Long getQuestionId()
    {
        return questionId;
    }

    public void setQuestionId(Long questionId)
    {
        this.questionId = questionId;
    }

    public Long getPhotoId()
    {
        return photoId;
    }

    public void setPhotoId(Long photoId)
    {
        this.photoId = photoId;
    }

    @NotBlank(message = "年级不能为空")
    @Size(min = 0, max = 32, message = "年级长度不能超过32个字符")
    public String getGrade()
    {
        return grade;
    }

    public void setGrade(String grade)
    {
        this.grade = grade;
    }

    @NotBlank(message = "科目不能为空")
    @Size(min = 0, max = 32, message = "科目长度不能超过32个字符")
    public String getSubject()
    {
        return subject;
    }

    public void setSubject(String subject)
    {
        this.subject = subject;
    }

    @Size(min = 0, max = 32, message = "题型长度不能超过32个字符")
    public String getQuestionType()
    {
        return questionType;
    }

    public void setQuestionType(String questionType)
    {
        this.questionType = questionType;
    }

    @Size(min = 0, max = 32, message = "难度长度不能超过32个字符")
    public String getDifficulty()
    {
        return difficulty;
    }

    public void setDifficulty(String difficulty)
    {
        this.difficulty = difficulty;
    }

    @NotBlank(message = "题干不能为空")
    public String getContent()
    {
        return content;
    }

    public void setContent(String content)
    {
        this.content = content;
    }

    public String getAnswer()
    {
        return answer;
    }

    public void setAnswer(String answer)
    {
        this.answer = answer;
    }

    public String getAnalysis()
    {
        return analysis;
    }

    public void setAnalysis(String analysis)
    {
        this.analysis = analysis;
    }

    @Size(min = 0, max = 255, message = "带笔迹原图路径长度不能超过255个字符")
    public String getOriginalImage()
    {
        return originalImage;
    }

    public void setOriginalImage(String originalImage)
    {
        this.originalImage = originalImage;
    }

    @Size(min = 0, max = 255, message = "去手写图路径长度不能超过255个字符")
    public String getCleanImage()
    {
        return cleanImage;
    }

    public void setCleanImage(String cleanImage)
    {
        this.cleanImage = cleanImage;
    }

    @Size(min = 0, max = 1, message = "状态长度不能超过1个字符")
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

    public String getKeyword()
    {
        return keyword;
    }

    public void setKeyword(String keyword)
    {
        this.keyword = keyword;
    }
}
