package com.sciclife.fixmanage.service;

import java.util.List;
import com.sciclife.fixmanage.domain.AssetInfo;

/**
 * 固定资产信息 服务层
 * 
 * @author ruoyi
 */
public interface IAssetInfoService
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
     * 校验资产编号是否唯一
     * 
     * @param assetInfo 固定资产信息
     * @return 结果
     */
    public boolean checkAssetCodeUnique(AssetInfo assetInfo);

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
     * 批量删除固定资产信息
     * 
     * @param assetIds 需要删除的资产ID
     * @return 结果
     */
    public int deleteAssetInfoByAssetIds(Long[] assetIds);

    /**
     * 导入固定资产数据
     * 
     * @param assetList 固定资产数据列表
     * @param operName 操作用户
     * @return 导入结果
     */
    public String importAsset(List<AssetInfo> assetList, String operName);
}
