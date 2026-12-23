package com.sciclife.wrongbook.domain;

import java.util.ArrayList;
import java.util.List;

/**
 * 试卷切题结果
 *
 * @author ruoyi
 */
public class WbSplitResult
{
    /** 拍照记录 */
    private WbPhoto photo;

    /** 切题图块与文本 */
    private List<WbQuestionBlock> blocks = new ArrayList<WbQuestionBlock>();

    public WbPhoto getPhoto()
    {
        return photo;
    }

    public void setPhoto(WbPhoto photo)
    {
        this.photo = photo;
    }

    public List<WbQuestionBlock> getBlocks()
    {
        return blocks;
    }

    public void setBlocks(List<WbQuestionBlock> blocks)
    {
        this.blocks = blocks;
    }
}
