package com.sciclife.wrongbook.service;

import java.util.List;
import com.sciclife.wrongbook.domain.WbQuestion;

/**
 * 错题 服务层
 *
 * @author ruoyi
 */
public interface IWbQuestionService
{
    /**
     * 查询错题集合
     *
     * @param wbQuestion 查询条件
     * @return 错题集合
     */
    public List<WbQuestion> selectWbQuestionList(WbQuestion wbQuestion);

    /**
     * 查询错题详情
     *
     * @param questionId 错题ID
     * @return 错题
     */
    public WbQuestion selectWbQuestionByQuestionId(Long questionId);

    /**
     * 新增错题
     *
     * @param wbQuestion 错题
     * @return 结果
     */
    public int insertWbQuestion(WbQuestion wbQuestion);

    /**
     * 修改错题
     *
     * @param wbQuestion 错题
     * @return 结果
     */
    public int updateWbQuestion(WbQuestion wbQuestion);

    /**
     * 批量删除错题
     *
     * @param questionIds 错题ID数组
     * @return 结果
     */
    public int deleteWbQuestionByQuestionIds(Long[] questionIds);
}
