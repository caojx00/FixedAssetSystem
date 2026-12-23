package com.sciclife.wrongbook.mapper;

import java.util.List;
import com.sciclife.wrongbook.domain.WbPhoto;

/**
 * 拍照与切题记录 数据层
 *
 * @author ruoyi
 */
public interface WbPhotoMapper
{
    /**
     * 查询拍照记录集合
     *
     * @param wbPhoto 查询条件
     * @return 拍照记录集合
     */
    public List<WbPhoto> selectWbPhotoList(WbPhoto wbPhoto);

    /**
     * 通过拍照记录ID查询
     *
     * @param photoId 拍照记录ID
     * @return 拍照记录
     */
    public WbPhoto selectWbPhotoByPhotoId(Long photoId);

    /**
     * 新增拍照记录
     *
     * @param wbPhoto 拍照记录
     * @return 结果
     */
    public int insertWbPhoto(WbPhoto wbPhoto);

    /**
     * 批量删除拍照记录
     *
     * @param photoIds 拍照记录ID数组
     * @return 结果
     */
    public int deleteWbPhotoByPhotoIds(Long[] photoIds);
}
