package com.sciclife.wrongbook.mapper;

import java.util.List;
import com.sciclife.wrongbook.domain.WbPaperQuestion;

/**
 * 试卷与错题关联 数据层
 *
 * @author ruoyi
 */
public interface WbPaperQuestionMapper
{
    /**
     * 批量新增试卷题目关联
     *
     * @param list 关联集合
     * @return 结果
     */
    public int batchInsertWbPaperQuestion(List<WbPaperQuestion> list);

    /**
     * 查询试卷题目明细（含错题内容）
     *
     * @param paperId 试卷ID
     * @return 关联集合
     */
    public List<WbPaperQuestion> selectWbPaperQuestionByPaperId(Long paperId);

    /**
     * 统计指定错题被试卷引用的数量
     *
     * @param questionIds 错题ID数组
     * @return 数量
     */
    public int countWbPaperQuestionByQuestionIds(Long[] questionIds);

    /**
     * 按试卷ID批量删除关联
     *
     * @param paperIds 试卷ID数组
     * @return 结果
     */
    public int deleteWbPaperQuestionByPaperIds(Long[] paperIds);
}
