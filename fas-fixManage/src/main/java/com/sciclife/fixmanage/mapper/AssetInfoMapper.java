package com.sciclife.fixmanage.mapper;

import java.util.List;
import com.sciclife.fixmanage.domain.AssetInfo;

/**
 * 固定资产信息 数据层
 * 
 * @author ruoyi
 */
public interface AssetInfoMapper
{
    /**
     * 查询固定资产信息集合
     * 
     * @param assetInfo 固定资产信息
     * @return 固定资产信息集合
     */
    public List<AssetInfo> selectAssetInfoList(AssetInfo assetInfo);

    /**
     * 查询统计报表下钻的资产明细集合
     * 
     * @param assetInfo 统计组合条件（资产类别、资产类型、资产状态）及机构、位置筛选条件
     * @return 固定资产信息集合
     */
    public List<AssetInfo> selectAssetDetailList(AssetInfo assetInfo);

    /**
     * 通过资产ID查询固定资产信息
     * 
     * @param assetId 资产ID
     * @return 固定资产信息
     */
    public AssetInfo selectAssetInfoByAssetId(Long assetId);

    /**
     * 按资产ID加行锁查询（select ... for update），用于串行化同一资产的图片取号
     * 
     * @param assetId 资产ID
     * @return 资产ID，资产不存在时返回 null
     */
    public Long lockAssetInfoByAssetId(Long assetId);

    /**
     * 校验资产编号是否唯一
     * 
     * @param assetCode 资产编号
     * @return 固定资产信息
     */
    public AssetInfo checkAssetCodeUnique(String assetCode);

    /**
     * 新增固定资产信息
     * 
     * @param assetInfo 固定资产信息
     * @return 结果
     */
    public int insertAssetInfo(AssetInfo assetInfo);

    /**
     * 修改固定资产信息
     * 
     * @param assetInfo 固定资产信息
     * @return 结果
     */
    public int updateAssetInfo(AssetInfo assetInfo);

    /**
     * 删除固定资产信息
     * 
     * @param assetId 资产ID
     * @return 结果
     */
    public int deleteAssetInfoByAssetId(Long assetId);

    /**
     * 批量删除固定资产信息
     * 
     * @param assetIds 需要删除的资产ID
     * @return 结果
     */
    public int deleteAssetInfoByAssetIds(Long[] assetIds);
}
