package com.nuaa.secondhand.service;

import com.nuaa.secondhand.dto.Result;

public interface DemoService {

    /** 并发抢购演示：模拟 count 个虚拟用户同时抢购某商品，返回统计结果 */
    Result concurrent(Long goodsId, int count);

    /** 恢复商品库存（admin 演示后一键恢复） */
    Result restoreStock(Long goodsId, int stock);

    /** 查询演示记录（持久化，手动删除才消失） */
    Result listRecords();

    /** 删除单条演示记录 */
    Result deleteRecord(Long id);

    /** 查询某商品实际落库的订单明细（数据库证据） */
    Result listOrders(Long goodsId);
}
