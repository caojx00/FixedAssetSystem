package com.sciclife.wrongbook.domain;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 组卷时的单题参数
 *
 * @author ruoyi
 */
public class WbPaperItem implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 错题ID */
    private Long questionId;

    /** 题目顺序（不传按数组顺序） */
    private Integer sortNo;

    /** 题目分值（不传默认5分） */
    private BigDecimal score;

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
}
