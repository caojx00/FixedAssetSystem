package com.sciclife.wrongbook.domain;

import java.util.ArrayList;
import java.util.List;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

/**
 * 组卷请求
 *
 * @author ruoyi
 */
public class WbPaperGenerateRequest
{
    /** 试卷标题，为空时按年级+科目自动生成 */
    @Size(min = 0, max = 128, message = "试卷标题长度不能超过128个字符")
    private String title;

    /** 年级 */
    @NotBlank(message = "年级不能为空")
    private String grade;

    /** 科目 */
    @NotBlank(message = "科目不能为空")
    private String subject;

    /** 是否附答案（1是 0否） */
    private String includeAnswer;

    /** 每题作答空白高度（毫米），默认10，范围0-100 */
    @Min(value = 0, message = "题目间隔不能小于0毫米")
    @Max(value = 100, message = "题目间隔不能大于100毫米")
    private Integer questionGap;

    /** 备注 */
    @Size(min = 0, max = 500, message = "备注长度不能超过500个字符")
    private String remark;

    /** 错题及分值、顺序 */
    @Valid
    @NotEmpty(message = "组卷题目不能为空")
    private List<WbPaperItem> questions = new ArrayList<WbPaperItem>();

    public String getTitle()
    {
        return title;
    }

    public void setTitle(String title)
    {
        this.title = title;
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

    public String getIncludeAnswer()
    {
        return includeAnswer;
    }

    public void setIncludeAnswer(String includeAnswer)
    {
        this.includeAnswer = includeAnswer;
    }

    public Integer getQuestionGap()
    {
        return questionGap;
    }

    public void setQuestionGap(Integer questionGap)
    {
        this.questionGap = questionGap;
    }

    public String getRemark()
    {
        return remark;
    }

    public void setRemark(String remark)
    {
        this.remark = remark;
    }

    public List<WbPaperItem> getQuestions()
    {
        return questions;
    }

    public void setQuestions(List<WbPaperItem> questions)
    {
        this.questions = questions;
    }
}
