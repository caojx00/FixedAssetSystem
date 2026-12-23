package com.sciclife.wrongbook.controller;

import java.io.File;
import java.util.List;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.sciclife.common.annotation.Log;
import com.sciclife.common.core.controller.BaseController;
import com.sciclife.common.core.domain.AjaxResult;
import com.sciclife.common.core.page.TableDataInfo;
import com.sciclife.common.enums.BusinessType;
import com.sciclife.common.utils.file.FileUtils;
import com.sciclife.wrongbook.domain.WbPaper;
import com.sciclife.wrongbook.domain.WbPaperGenerateRequest;
import com.sciclife.wrongbook.service.IWbPaperService;

/**
 * 错题组卷与试卷管理
 *
 * @author ruoyi
 */
@RestController
@RequestMapping("/wrongbook/paper")
public class WbPaperController extends BaseController
{
    @Autowired
    private IWbPaperService wbPaperService;

    /**
     * 组卷：选择错题、排序、设置分值，生成PDF与Word
     */
    @PreAuthorize("@ss.hasPermi('wb:paper:add')")
    @Log(title = "错题组卷", businessType = BusinessType.INSERT)
    @PostMapping("/generate")
    public AjaxResult generate(@Validated @RequestBody WbPaperGenerateRequest request)
    {
        WbPaper paper = wbPaperService.generate(request, getUsername(), getDeptId());
        return success(paper);
    }

    /**
     * 分页查询试卷
     */
    @PreAuthorize("@ss.hasPermi('wb:paper:list')")
    @GetMapping("/list")
    public TableDataInfo list(WbPaper wbPaper)
    {
        startPage();
        List<WbPaper> list = wbPaperService.selectWbPaperList(wbPaper);
        return getDataTable(list);
    }

    /**
     * 查询试卷详情（含题目、顺序、分值）
     */
    @PreAuthorize("@ss.hasPermi('wb:paper:query')")
    @GetMapping("/{paperId}")
    public AjaxResult getInfo(@PathVariable Long paperId)
    {
        return success(wbPaperService.selectWbPaperDetail(paperId));
    }

    /**
     * 下载试卷文件
     *
     * @param paperId 试卷ID
     * @param format 文件格式：pdf、word
     */
    @PreAuthorize("@ss.hasPermi('wb:paper:download')")
    @Log(title = "错题试卷下载", businessType = BusinessType.EXPORT)
    @GetMapping("/download/{paperId}")
    public void download(@PathVariable Long paperId, @RequestParam(defaultValue = "pdf") String format,
            HttpServletResponse response) throws Exception
    {
        File file = wbPaperService.getPaperFile(paperId, format);
        boolean isPdf = file.getName().toLowerCase().endsWith(".pdf");
        String downloadName = "试卷_" + paperId + (isPdf ? ".pdf" : ".docx");
        response.setContentType(isPdf ? "application/pdf"
                : "application/vnd.openxmlformats-officedocument.wordprocessingml.document");
        FileUtils.setAttachmentResponseHeader(response, downloadName);
        try
        {
            FileUtils.writeBytes(file.getAbsolutePath(), response.getOutputStream());
        }
        catch (Exception e)
        {
            throw new RuntimeException("下载试卷文件失败：" + e.getMessage(), e);
        }
    }

    /**
     * 删除试卷（同时删除已生成的PDF/Word文件）
     */
    @PreAuthorize("@ss.hasPermi('wb:paper:remove')")
    @Log(title = "错题试卷管理", businessType = BusinessType.DELETE)
    @DeleteMapping("/{paperIds}")
    public AjaxResult remove(@PathVariable Long[] paperIds)
    {
        return toAjax(wbPaperService.deleteWbPaperByPaperIds(paperIds));
    }
}
