package com.sciclife.wrongbook.domain;

import java.math.BigDecimal;
import java.util.List;
import jakarta.validation.constraints.Size;
import com.sciclife.common.core.domain.BaseEntity;

/**
 * 试卷表 wb_paper
 *
 * @author ruoyi
 */
public class WbPaper extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 附答案 */
    public static final String INCLUDE_ANSWER_YES = "1";

    /** 不附答案 */
    public static final String INCLUDE_ANSWER_NO = "0";

    /** 试卷ID */
    private Long paperId;

    /** 试卷标题 */
    private String title;

    /** 年级 */
    private String grade;

    /** 科目 */
    private String subject;

    /** 是否附答案（1是 0否） */
    private String includeAnswer;

    /** 每题作答空白高度（毫米） */
    private Integer questionGap;

    /** 因无可用图片而跳过的题目数量，仅生成响应返回 */
    private Integer skippedCount;

    /** 题目数量 */
    private Integer questionCount;

    /** 试卷总分 */
    private BigDecimal totalScore;

    /** PDF访问路径 */
    private String pdfPath;

    /** Word访问路径 */
    private String wordPath;

    /** 所属部门ID */
    private Long deptId;

    /** 试卷题目明细，仅详情接口返回 */
    private List<WbPaperQuestion> questions;

    public Long getPaperId()
    {
        return paperId;
    }

    public void setPaperId(Long paperId)
    {
        this.paperId = paperId;
    }

    @Size(min = 0, max = 128, message = "试卷标题长度不能超过128个字符")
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

    public Integer getSkippedCount()
    {
        return skippedCount;
    }

    public void setSkippedCount(Integer skippedCount)
    {
        this.skippedCount = skippedCount;
    }

    public Integer getQuestionCount()
    {
        return questionCount;
    }

    public void setQuestionCount(Integer questionCount)
    {
        this.questionCount = questionCount;
    }

    public BigDecimal getTotalScore()
    {
        return totalScore;
    }

    public void setTotalScore(BigDecimal totalScore)
    {
        this.totalScore = totalScore;
    }

    public String getPdfPath()
    {
        return pdfPath;
    }

    public void setPdfPath(String pdfPath)
    {
        this.pdfPath = pdfPath;
    }

    public String getWordPath()
    {
        return wordPath;
    }

    public void setWordPath(String wordPath)
    {
        this.wordPath = wordPath;
    }

    public Long getDeptId()
    {
        return deptId;
    }

    public void setDeptId(Long deptId)
    {
        this.deptId = deptId;
    }

    public List<WbPaperQuestion> getQuestions()
    {
        return questions;
    }

    public void setQuestions(List<WbPaperQuestion> questions)
    {
        this.questions = questions;
    }
}
