package com.sciclife.wrongbook.mapper;

import java.util.List;
import com.sciclife.wrongbook.domain.WbPaper;

/**
 * 试卷 数据层
 *
 * @author ruoyi
 */
public interface WbPaperMapper
{
    /**
     * 查询试卷集合
     *
     * @param wbPaper 查询条件
     * @return 试卷集合
     */
    public List<WbPaper> selectWbPaperList(WbPaper wbPaper);

    /**
     * 通过试卷ID查询
     *
     * @param paperId 试卷ID
     * @return 试卷
     */
    public WbPaper selectWbPaperByPaperId(Long paperId);

    /**
     * 新增试卷
     *
     * @param wbPaper 试卷
     * @return 结果
     */
    public int insertWbPaper(WbPaper wbPaper);

    /**
     * 修改试卷
     *
     * @param wbPaper 试卷
     * @return 结果
     */
    public int updateWbPaper(WbPaper wbPaper);

    /**
     * 批量删除试卷
     *
     * @param paperIds 试卷ID数组
     * @return 结果
     */
    public int deleteWbPaperByPaperIds(Long[] paperIds);
}
