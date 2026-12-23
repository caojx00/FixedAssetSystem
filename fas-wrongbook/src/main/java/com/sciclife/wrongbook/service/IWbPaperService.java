package com.sciclife.wrongbook.service;

import java.io.File;
import java.util.List;
import com.sciclife.wrongbook.domain.WbPaper;
import com.sciclife.wrongbook.domain.WbPaperGenerateRequest;

/**
 * 试卷 服务层
 *
 * @author ruoyi
 */
public interface IWbPaperService
{
    /**
     * 组卷并生成PDF、Word试卷
     *
     * @param request 组卷请求
     * @param createBy 创建人
     * @param deptId 部门ID
     * @return 试卷信息（含文件路径）
     */
    public WbPaper generate(WbPaperGenerateRequest request, String createBy, Long deptId);

    /**
     * 查询试卷集合
     *
     * @param wbPaper 查询条件
     * @return 试卷集合
     */
    public List<WbPaper> selectWbPaperList(WbPaper wbPaper);

    /**
     * 查询试卷详情（含题目明细）
     *
     * @param paperId 试卷ID
     * @return 试卷
     */
    public WbPaper selectWbPaperDetail(Long paperId);

    /**
     * 批量删除试卷
     *
     * @param paperIds 试卷ID数组
     * @return 结果
     */
    public int deleteWbPaperByPaperIds(Long[] paperIds);

    /**
     * 获取试卷导出文件
     *
     * @param paperId 试卷ID
     * @param format 文件格式：pdf/word/docx
     * @return 本地文件
     */
    public File getPaperFile(Long paperId, String format);
}
