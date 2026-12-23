package com.sciclife.wrongbook.domain;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 试卷与错题关联表 wb_paper_question
 *
 * @author ruoyi
 */
public class WbPaperQuestion implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 关联ID */
    private Long id;

    /** 试卷ID */
    private Long paperId;

    /** 错题ID */
    private Long questionId;

    /** 题目顺序（从1开始） */
    private Integer sortNo;

    /** 题目分值 */
    private BigDecimal score;

    /** 本题作答空白高度（毫米），null表示沿用试卷全局值 */
    private Integer gap;

    /** 错题明细，查询试卷详情时返回 */
    private WbQuestion question;

    public Long getId()
    {
        return id;
    }

    public void setId(Long id)
    {
        this.id = id;
    }

    public Long getPaperId()
    {
        return paperId;
    }

    public void setPaperId(Long paperId)
    {
        this.paperId = paperId;
    }

    public Long getQuestionId()
    {
        return questionId;
    }

    public void setQuestionId(Long questionId)
    {
        this.questionId = questionId;
    }

    public Integer getSortNo()
    {
        return sortNo;
    }

    public void setSortNo(Integer sortNo)
    {
        this.sortNo = sortNo;
    }

    public BigDecimal getScore()
    {
        return score;
    }

    public void setScore(BigDecimal score)
    {
        this.score = score;
    }

    public Integer getGap()
    {
        return gap;
    }

    public void setGap(Integer gap)
    {
        this.gap = gap;
    }

    public WbQuestion getQuestion()
    {
        return question;
    }

    public void setQuestion(WbQuestion question)
    {
        this.question = question;
    }
}
