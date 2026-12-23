package com.sciclife.wrongbook.controller;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.sciclife.common.annotation.Log;
import com.sciclife.common.core.controller.BaseController;
import com.sciclife.common.core.domain.AjaxResult;
import com.sciclife.common.core.page.TableDataInfo;
import com.sciclife.common.enums.BusinessType;
import com.sciclife.wrongbook.domain.WbQuestion;
import com.sciclife.wrongbook.service.IWbQuestionService;

/**
 * 错题管理
 *
 * @author ruoyi
 */
@RestController
@RequestMapping("/wrongbook/question")
public class WbQuestionController extends BaseController
{
    @Autowired
    private IWbQuestionService wbQuestionService;

    /**
     * 分页查询错题，支持年级、科目、关键字、题型、难度、状态筛选
     */
    @PreAuthorize("@ss.hasPermi('wb:question:list')")
    @GetMapping("/list")
    public TableDataInfo list(WbQuestion wbQuestion)
    {
        startPage();
        List<WbQuestion> list = wbQuestionService.selectWbQuestionList(wbQuestion);
        return getDataTable(list);
    }

    /**
     * 查询错题详情
     */
    @PreAuthorize("@ss.hasPermi('wb:question:query')")
    @GetMapping("/{questionId}")
    public AjaxResult getInfo(@PathVariable Long questionId)
    {
        return success(wbQuestionService.selectWbQuestionByQuestionId(questionId));
    }

    /**
     * 新增错题
     */
    @PreAuthorize("@ss.hasPermi('wb:question:add')")
    @Log(title = "错题管理", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@Validated @RequestBody WbQuestion wbQuestion)
    {
        wbQuestion.setCreateBy(getUsername());
        wbQuestion.setDeptId(getDeptId());
        return toAjax(wbQuestionService.insertWbQuestion(wbQuestion));
    }

    /**
     * 修改错题
     */
    @PreAuthorize("@ss.hasPermi('wb:question:edit')")
    @Log(title = "错题管理", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@Validated @RequestBody WbQuestion wbQuestion)
    {
        wbQuestion.setUpdateBy(getUsername());
        return toAjax(wbQuestionService.updateWbQuestion(wbQuestion));
    }

    /**
     * 删除错题
     */
    @PreAuthorize("@ss.hasPermi('wb:question:remove')")
    @Log(title = "错题管理", businessType = BusinessType.DELETE)
    @DeleteMapping("/{questionIds}")
    public AjaxResult remove(@PathVariable Long[] questionIds)
    {
        return toAjax(wbQuestionService.deleteWbQuestionByQuestionIds(questionIds));
    }
}
