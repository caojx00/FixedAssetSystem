package com.sciclife.fixmanage.service.impl;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.sciclife.fixmanage.domain.AssetStat;
import com.sciclife.fixmanage.mapper.AssetStatMapper;
import com.sciclife.fixmanage.service.IAssetStatService;

/**
 * 固定资产统计报表 服务层处理
 * 
 * @author ruoyi
 */
@Service
public class AssetStatServiceImpl implements IAssetStatService
{
    @Autowired
    private AssetStatMapper assetStatMapper;

    @Override
    public List<AssetStat> selectAssetStatList(AssetStat assetStat)
    {
        return assetStatMapper.selectAssetStatList(assetStat);
    }
}
