package com.nuaa.secondhand.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.nuaa.secondhand.dto.GoodsPublishDTO;
import com.nuaa.secondhand.dto.GoodsUpdateDTO;
import com.nuaa.secondhand.dto.Result;
import com.nuaa.secondhand.entity.Goods;

import java.math.BigDecimal;

public interface GoodsService extends IService<Goods> {

    /** 商品详情（带 Redis 缓存） */
    Result detail(Long id);

    /** 分页列表 / 搜索 / 筛选 / 排序 */
    Result pageList(int page, int size, String category, String keyword, String sort,
                    BigDecimal priceMin, BigDecimal priceMax, String condition);

    /** 发布商品 */
    Result publish(GoodsPublishDTO dto);

    /** 更新商品（删缓存） */
    Result updateGoods(GoodsUpdateDTO dto);

    /** 下架/删除（删缓存） */
    Result deleteGoods(Long id);

    /** 下架商品（在售 → 下架，保留商品信息，可重新上架） */
    Result offlineGoods(Long id);

    /** 我的商品（当前登录用户发布的所有商品，含在售/已售/下架） */
    Result myGoods();

    /** 热门抢购商品列表 */
    Result hotList();

    /** 附近的商品（GeoHash），分页 */
    Result nearby(Double longitude, Double latitude, Double radius, int page, int size);

    /** 对账：以 MySQL 为依据重建附近商品 GEO 索引（幂等） */
    Result reconcileGeo();

    /** 商品 UV 浏览量（HyperLogLog） */
    Result uvCount(Long id);

    /** 我的搜索历史 */
    Result searchHistory();

    /** 热门搜索词 */
    Result searchHot();
}
