package com.sciclife.wrongbook.domain;

import java.util.List;

/**
 * 百度OCR识别结果
 *
 * @author ruoyi
 */
public class WbOcrResult
{
    /** 切题图块与文本 */
    private List<WbQuestionBlock> blocks;

    /** 百度接口原始JSON */
    private String rawJson;

    public List<WbQuestionBlock> getBlocks()
    {
        return blocks;
    }

    public void setBlocks(List<WbQuestionBlock> blocks)
    {
        this.blocks = blocks;
    }

    public String getRawJson()
    {
        return rawJson;
    }

    public void setRawJson(String rawJson)
    {
        this.rawJson = rawJson;
    }
}
