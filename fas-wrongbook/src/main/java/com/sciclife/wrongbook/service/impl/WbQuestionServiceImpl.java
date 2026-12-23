package com.sciclife.wrongbook.service.impl;

import java.util.List;
import java.util.Set;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.sciclife.common.exception.ServiceException;
import com.sciclife.common.utils.StringUtils;
import com.sciclife.wrongbook.constant.WbConstants;
import com.sciclife.wrongbook.domain.WbQuestion;
import com.sciclife.wrongbook.mapper.WbPaperQuestionMapper;
import com.sciclife.wrongbook.mapper.WbQuestionMapper;
import com.sciclife.wrongbook.service.IWbQuestionService;

/**
 * 错题 服务层处理
 *
 * @author ruoyi
 */
@Service
public class WbQuestionServiceImpl implements IWbQuestionService
{
    /** 默认状态：未掌握 */
    private static final String DEFAULT_STATUS = "0";

    @Autowired
    private WbQuestionMapper wbQuestionMapper;

    @Autowired
    private WbPaperQuestionMapper wbPaperQuestionMapper;

    @Override
    public List<WbQuestion> selectWbQuestionList(WbQuestion wbQuestion)
    {
        return wbQuestionMapper.selectWbQuestionList(wbQuestion);
    }

    @Override
    public WbQuestion selectWbQuestionByQuestionId(Long questionId)
    {
        WbQuestion question = wbQuestionMapper.selectWbQuestionByQuestionId(questionId);
        if (question == null)
        {
            throw new ServiceException("错题不存在或已删除");
        }
        return question;
    }

    @Override
    public int insertWbQuestion(WbQuestion wbQuestion)
    {
        validate(wbQuestion, true);
        if (StringUtils.isEmpty(wbQuestion.getStatus()))
        {
            wbQuestion.setStatus(DEFAULT_STATUS);
        }
        return wbQuestionMapper.insertWbQuestion(wbQuestion);
    }

    @Override
    public int updateWbQuestion(WbQuestion wbQuestion)
    {
        if (wbQuestion.getQuestionId() == null)
        {
            throw new ServiceException("错题ID不能为空");
        }
        selectWbQuestionByQuestionId(wbQuestion.getQuestionId());
        validate(wbQuestion, false);
        return wbQuestionMapper.updateWbQuestion(wbQuestion);
    }

    @Override
    public int deleteWbQuestionByQuestionIds(Long[] questionIds)
    {
        if (questionIds == null || questionIds.length == 0)
        {
            throw new ServiceException("请选择要删除的错题");
        }
        if (wbPaperQuestionMapper.countWbPaperQuestionByQuestionIds(questionIds) > 0)
        {
            throw new ServiceException("所选错题已被试卷引用，无法删除，请先删除相关试卷");
        }
        return wbQuestionMapper.deleteWbQuestionByQuestionIds(questionIds);
    }

    /**
     * 校验错题字段
     *
     * @param question 错题
     * @param insert 是否新增
     */
    private void validate(WbQuestion question, boolean insert)
    {
        question.setGrade(StringUtils.trim(question.getGrade()));
        question.setSubject(StringUtils.trim(question.getSubject()));
        question.setQuestionType(StringUtils.trimToNull(question.getQuestionType()));
        question.setDifficulty(StringUtils.trimToNull(question.getDifficulty()));
        question.setStatus(StringUtils.trimToNull(question.getStatus()));
        if (insert)
        {
            question.setContent(StringUtils.trimToEmpty(question.getContent()));
        }
        else if (question.getContent() != null)
        {
            question.setContent(StringUtils.trimToEmpty(question.getContent()));
        }

        assertInRange("年级", question.getGrade(), WbConstants.GRADES);
        Set<String> allowedSubjects = WbConstants.getSubjectsByGrade(question.getGrade());
        if (allowedSubjects == null || StringUtils.isEmpty(question.getSubject())
                || !allowedSubjects.contains(question.getSubject()))
        {
            throw new ServiceException(WbConstants.getStageName(question.getGrade()) + "阶段科目只支持"
                    + StringUtils.join(allowedSubjects, "、")
                    + (StringUtils.isEmpty(question.getSubject()) ? "" : "，当前为" + question.getSubject()));
        }
        if (question.getQuestionType() != null)
        {
            assertInRange("题型", question.getQuestionType(), WbConstants.QUESTION_TYPES);
        }
        if (question.getDifficulty() != null)
        {
            assertInRange("难度", question.getDifficulty(), WbConstants.DIFFICULTIES);
        }
        if (StringUtils.isEmpty(question.getStatus()))
        {
            question.setStatus(null);
        }
        else
        {
            assertInRange("状态", question.getStatus(), WbConstants.QUESTION_STATUSES);
        }
    }

    private void assertInRange(String label, String value, Set<String> allowed)
    {
        if (StringUtils.isEmpty(value) || !allowed.contains(value))
        {
            throw new ServiceException(label + "【" + StringUtils.defaultString(value) + "】不在可选范围："
                    + StringUtils.join(allowed, "、"));
        }
    }
}
