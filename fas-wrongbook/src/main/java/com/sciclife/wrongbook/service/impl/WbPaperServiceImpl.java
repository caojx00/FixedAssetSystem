package com.sciclife.wrongbook.service.impl;

import java.io.File;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.sciclife.common.exception.ServiceException;
import com.sciclife.common.utils.StringUtils;
import com.sciclife.wrongbook.constant.WbConstants;
import com.sciclife.wrongbook.domain.WbPaper;
import com.sciclife.wrongbook.domain.WbPaperGenerateRequest;
import com.sciclife.wrongbook.domain.WbPaperItem;
import com.sciclife.wrongbook.domain.WbPaperQuestion;
import com.sciclife.wrongbook.domain.WbQuestion;
import com.sciclife.wrongbook.export.WbPaperDocumentExporter;
import com.sciclife.wrongbook.mapper.WbPaperMapper;
import com.sciclife.wrongbook.mapper.WbPaperQuestionMapper;
import com.sciclife.wrongbook.mapper.WbQuestionMapper;
import com.sciclife.wrongbook.service.IWbPaperService;
import com.sciclife.wrongbook.util.WbFileStorage;

/**
 * 试卷 服务层处理
 *
 * @author ruoyi
 */
@Service
public class WbPaperServiceImpl implements IWbPaperService
{
    /** 试卷导出目录 */
    private static final String PAPER_DIR = "wrongbook/paper";

    @Autowired
    private WbPaperMapper wbPaperMapper;

    @Autowired
    private WbPaperQuestionMapper wbPaperQuestionMapper;

    @Autowired
    private WbQuestionMapper wbQuestionMapper;

    @Autowired
    private WbPaperDocumentExporter documentExporter;

    @Autowired
    private WbFileStorage wbFileStorage;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public WbPaper generate(WbPaperGenerateRequest request, String createBy, Long deptId)
    {
        String grade = normalizeRequired("年级", request.getGrade(), WbConstants.GRADES);
        String subject = normalizeSubject(grade, request.getSubject());
        String includeAnswer = normalizeIncludeAnswer(request.getIncludeAnswer());
        Integer questionGap = normalizeQuestionGap(request.getQuestionGap());
        List<WbPaperItem> orderedItems = orderItems(request.getQuestions());

        Set<Long> questionIds = new LinkedHashSet<Long>();
        for (WbPaperItem item : orderedItems)
        {
            if (!questionIds.add(item.getQuestionId()))
            {
                throw new ServiceException("组卷题目重复：错题ID=" + item.getQuestionId());
            }
            if (item.getScore() != null
                    && (item.getScore().compareTo(BigDecimal.ZERO) <= 0
                            || item.getScore().compareTo(WbConstants.MAX_SCORE) > 0))
            {
                throw new ServiceException("题目分值需大于0且不超过" + WbConstants.MAX_SCORE.toPlainString()
                        + "分，错题ID=" + item.getQuestionId());
            }
        }

        List<WbQuestion> questions = wbQuestionMapper.selectWbQuestionByIds(questionIds.toArray(new Long[0]));
        Map<Long, WbQuestion> questionMap = new HashMap<Long, WbQuestion>();
        for (WbQuestion question : questions)
        {
            questionMap.put(question.getQuestionId(), question);
        }
        if (questionMap.size() != questionIds.size())
        {
            List<Long> missing = new ArrayList<Long>();
            for (Long questionId : questionIds)
            {
                if (!questionMap.containsKey(questionId))
                {
                    missing.add(questionId);
                }
            }
            throw new ServiceException("部分错题不存在或已删除，ID：" + StringUtils.join(missing, "、"));
        }

        BigDecimal totalScore = BigDecimal.ZERO;
        List<WbPaperQuestion> relations = new ArrayList<WbPaperQuestion>();
        int skipped = 0;
        for (int i = 0; i < orderedItems.size(); i++)
        {
            WbPaperItem item = orderedItems.get(i);
            WbQuestion question = questionMap.get(item.getQuestionId());
            if (!hasUsableImage(question))
            {
                skipped++;
                continue;
            }
            BigDecimal score = item.getScore() == null ? WbConstants.DEFAULT_SCORE
                    : item.getScore().setScale(2, RoundingMode.HALF_UP);
            WbPaperQuestion relation = new WbPaperQuestion();
            relation.setQuestionId(item.getQuestionId());
            relation.setSortNo(relations.size() + 1);
            relation.setScore(score);
            relation.setGap(normalizeItemGap(item.getGap()));
            relation.setQuestion(question);
            relations.add(relation);
            totalScore = totalScore.add(score);
        }

        WbPaper paper = new WbPaper();
        paper.setTitle(buildTitle(request.getTitle(), grade, subject));
        paper.setGrade(grade);
        paper.setSubject(subject);
        paper.setIncludeAnswer(includeAnswer);
        paper.setQuestionGap(questionGap);
        paper.setSkippedCount(skipped);
        paper.setQuestionCount(relations.size());
        paper.setTotalScore(totalScore.setScale(2, RoundingMode.HALF_UP));
        paper.setCreateBy(createBy);
        paper.setDeptId(deptId);
        paper.setRemark(StringUtils.trimToNull(request.getRemark()));
        wbPaperMapper.insertWbPaper(paper);

        for (WbPaperQuestion relation : relations)
        {
            relation.setPaperId(paper.getPaperId());
        }
        wbPaperQuestionMapper.batchInsertWbPaperQuestion(relations);

        String pdfPath = null;
        String wordPath = null;
        try
        {
            byte[] pdf = documentExporter.buildPdf(paper, relations);
            byte[] word = documentExporter.buildWord(paper, relations);
            String baseName = "paper_" + paper.getPaperId() + "_"
                    + new SimpleDateFormat("yyyyMMddHHmmssSSS").format(new Date());
            pdfPath = wbFileStorage.save(pdf, PAPER_DIR, baseName + ".pdf");
            wordPath = wbFileStorage.save(word, PAPER_DIR, baseName + ".docx");
        }
        catch (RuntimeException e)
        {
            wbFileStorage.deleteQuietly(pdfPath);
            wbFileStorage.deleteQuietly(wordPath);
            throw e;
        }

        paper.setPdfPath(pdfPath);
        paper.setWordPath(wordPath);
        paper.setUpdateBy(createBy);
        wbPaperMapper.updateWbPaper(paper);
        return paper;
    }

    @Override
    public List<WbPaper> selectWbPaperList(WbPaper wbPaper)
    {
        return wbPaperMapper.selectWbPaperList(wbPaper);
    }

    @Override
    public WbPaper selectWbPaperDetail(Long paperId)
    {
        WbPaper paper = wbPaperMapper.selectWbPaperByPaperId(paperId);
        if (paper == null)
        {
            throw new ServiceException("试卷不存在或已删除");
        }
        paper.setQuestions(wbPaperQuestionMapper.selectWbPaperQuestionByPaperId(paperId));
        Integer globalGap = paper.getQuestionGap() == null ? WbConstants.DEFAULT_QUESTION_GAP
                : paper.getQuestionGap();
        for (WbPaperQuestion question : paper.getQuestions())
        {
            if (question.getGap() == null)
            {
                question.setGap(globalGap);
            }
        }
        return paper;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int deleteWbPaperByPaperIds(Long[] paperIds)
    {
        if (paperIds == null || paperIds.length == 0)
        {
            throw new ServiceException("请选择要删除的试卷");
        }
        List<WbPaper> papers = new ArrayList<WbPaper>();
        for (Long paperId : paperIds)
        {
            WbPaper paper = wbPaperMapper.selectWbPaperByPaperId(paperId);
            if (paper != null)
            {
                papers.add(paper);
            }
        }
        wbPaperQuestionMapper.deleteWbPaperQuestionByPaperIds(paperIds);
        int rows = wbPaperMapper.deleteWbPaperByPaperIds(paperIds);
        for (WbPaper paper : papers)
        {
            wbFileStorage.deleteQuietly(paper.getPdfPath());
            wbFileStorage.deleteQuietly(paper.getWordPath());
        }
        return rows;
    }

    @Override
    public File getPaperFile(Long paperId, String format)
    {
        WbPaper paper = wbPaperMapper.selectWbPaperByPaperId(paperId);
        if (paper == null)
        {
            throw new ServiceException("试卷不存在或已删除");
        }
        String path;
        if ("pdf".equalsIgnoreCase(format))
        {
            path = paper.getPdfPath();
        }
        else if ("word".equalsIgnoreCase(format) || "docx".equalsIgnoreCase(format))
        {
            path = paper.getWordPath();
        }
        else
        {
            throw new ServiceException("不支持的文件格式：" + format + "，可选 pdf、word");
        }
        if (StringUtils.isEmpty(path))
        {
            throw new ServiceException("试卷文件不存在，请重新组卷生成");
        }
        File file = wbFileStorage.resolve(path);
        if (!file.isFile())
        {
            throw new ServiceException("试卷文件已丢失，请重新组卷生成");
        }
        return file;
    }

    /**
     * 排序并校验组卷题目
     *
     * @param items 组卷题目
     * @return 排序后的题目
     */
    private List<WbPaperItem> orderItems(List<WbPaperItem> items)
    {
        if (items == null || items.isEmpty())
        {
            throw new ServiceException("组卷题目不能为空");
        }
        if (items.size() > WbConstants.MAX_PAPER_QUESTIONS)
        {
            throw new ServiceException("单份试卷题目不能超过" + WbConstants.MAX_PAPER_QUESTIONS + "题");
        }
        List<WbPaperItem> ordered = new ArrayList<WbPaperItem>(items);
        boolean allHasSortNo = true;
        for (WbPaperItem item : ordered)
        {
            if (item == null || item.getQuestionId() == null)
            {
                throw new ServiceException("组卷题目中的错题ID不能为空");
            }
            if (item.getSortNo() == null)
            {
                allHasSortNo = false;
            }
        }
        if (allHasSortNo)
        {
            ordered.sort(Comparator.comparing(WbPaperItem::getSortNo));
        }
        return ordered;
    }

    /**
     * 未传标题时按年级+科目生成默认标题
     *
     * @param title 标题
     * @param grade 年级
     * @param subject 科目
     * @return 标题
     */
    private String buildTitle(String title, String grade, String subject)
    {
        String trimmed = StringUtils.trim(title);
        if (StringUtils.isEmpty(trimmed))
        {
            return grade + subject + "错题试卷";
        }
        if (trimmed.length() > 128)
        {
            throw new ServiceException("试卷标题长度不能超过128个字符");
        }
        return trimmed;
    }

    private String normalizeIncludeAnswer(String includeAnswer)
    {
        String trimmed = StringUtils.trim(includeAnswer);
        if (StringUtils.isEmpty(trimmed))
        {
            return WbPaper.INCLUDE_ANSWER_NO;
        }
        if (!WbPaper.INCLUDE_ANSWER_NO.equals(trimmed) && !WbPaper.INCLUDE_ANSWER_YES.equals(trimmed))
        {
            throw new ServiceException("是否附答案只能传 0 或 1");
        }
        return trimmed;
    }

    private Integer normalizeQuestionGap(Integer questionGap)
    {
        if (questionGap == null)
        {
            return WbConstants.DEFAULT_QUESTION_GAP;
        }
        if (questionGap < 0 || questionGap > WbConstants.MAX_QUESTION_GAP)
        {
            throw new ServiceException("题目间隔需在0-" + WbConstants.MAX_QUESTION_GAP + "毫米之间");
        }
        return questionGap;
    }

    private Integer normalizeItemGap(Integer gap)
    {
        if (gap != null && (gap < 0 || gap > WbConstants.MAX_QUESTION_GAP))
        {
            throw new ServiceException("单题间隔需在0-" + WbConstants.MAX_QUESTION_GAP + "毫米之间");
        }
        return gap;
    }

    private boolean hasUsableImage(WbQuestion question)
    {
        return question != null && (isReadable(question.getCleanImage()) || isReadable(question.getOriginalImage()));
    }

    private boolean isReadable(String path)
    {
        if (StringUtils.isEmpty(path))
        {
            return false;
        }
        try
        {
            return wbFileStorage.resolve(path).isFile();
        }
        catch (RuntimeException e)
        {
            return false;
        }
    }

    private String normalizeSubject(String grade, String value)
    {
        String trimmed = StringUtils.trim(value);
        Set<String> allowed = WbConstants.getSubjectsByGrade(grade);
        if (allowed == null || StringUtils.isEmpty(trimmed) || !allowed.contains(trimmed))
        {
            throw new ServiceException(WbConstants.getStageName(grade) + "阶段科目只支持"
                    + StringUtils.join(allowed, "、")
                    + (StringUtils.isEmpty(trimmed) ? "" : "，当前为" + trimmed));
        }
        return trimmed;
    }

    private String normalizeRequired(String label, String value, Set<String> allowed)
    {
        String trimmed = StringUtils.trim(value);
        if (StringUtils.isEmpty(trimmed) || !allowed.contains(trimmed))
        {
            throw new ServiceException(label + "【" + StringUtils.defaultString(trimmed) + "】不在可选范围："
                    + StringUtils.join(allowed, "、"));
        }
        return trimmed;
    }
}
