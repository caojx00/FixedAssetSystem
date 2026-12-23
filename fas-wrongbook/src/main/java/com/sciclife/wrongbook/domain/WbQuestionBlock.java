package com.sciclife.wrongbook.domain;

import java.io.Serializable;

/**
 * 切题结果：单道题的图块与文本
 *
 * @author ruoyi
 */
public class WbQuestionBlock implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 题目序号（从1开始） */
    private Integer index;

    /** 识别文本 */
    private String text;

    /** 切图访问路径（/profile/...） */
    private String imagePath;

    /** 在原图中的横向偏移 */
    private Integer left;

    /** 在原图中的纵向偏移 */
    private Integer top;

    /** 切图宽度 */
    private Integer width;

    /** 切图高度 */
    private Integer height;

    public Integer getIndex()
    {
        return index;
    }

    public void setIndex(Integer index)
    {
        this.index = index;
    }

    public String getText()
    {
        return text;
    }

    public void setText(String text)
    {
        this.text = text;
    }

    public String getImagePath()
    {
        return imagePath;
    }

    public void setImagePath(String imagePath)
    {
        this.imagePath = imagePath;
    }

    public Integer getLeft()
    {
        return left;
    }

    public void setLeft(Integer left)
    {
        this.left = left;
    }

    public Integer getTop()
    {
        return top;
    }

    public void setTop(Integer top)
    {
        this.top = top;
    }

    public Integer getWidth()
    {
        return width;
    }

    public void setWidth(Integer width)
    {
        this.width = width;
    }

    public Integer getHeight()
    {
        return height;
    }

    public void setHeight(Integer height)
    {
        this.height = height;
    }
}
