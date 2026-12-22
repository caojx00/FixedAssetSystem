package com.sciclife.fixmanage.service;

import java.util.List;
import com.sciclife.fixmanage.domain.AssetStat;

/**
 * 固定资产统计报表 服务层
 * 
 * @author ruoyi
 */
public interface IAssetStatService
{
    /**
     * 按资产类别、资产类型、资产状态的组合统计采购价格与资产原值
     * 
     * @param assetStat 统计查询条件
     * @return 统计报表数据集合
     */
    public List<AssetStat> selectAssetStatList(AssetStat assetStat);
}
