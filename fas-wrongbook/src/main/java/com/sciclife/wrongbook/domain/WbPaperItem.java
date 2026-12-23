package com.sciclife.wrongbook.domain;

import java.io.Serializable;
import java.math.BigDecimal;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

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

    /** 本题作答空白高度（毫米），不传沿用全局questionGap */
    @Min(value = 0, message = "单题间隔不能小于0毫米")
    @Max(value = 100, message = "单题间隔不能大于100毫米")
    private Integer gap;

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
}
