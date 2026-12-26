package com.nuaa.secondhand.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.nuaa.secondhand.entity.Goods;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

public interface GoodsMapper extends BaseMapper<Goods> {

    @Select("SELECT * FROM tb_goods WHERE id = #{id} AND deleted = 0 FOR UPDATE")
    Goods lockGoods(@Param("id") Long id);

    // 先算状态，再扣库存，避免依赖数据库对赋值表达式的求值顺序。
    @Update("UPDATE tb_goods SET status = CASE WHEN stock = 1 THEN 2 ELSE status END, stock = stock - 1 " +
            "WHERE id = #{id} AND stock > 0 AND status = 1 AND deleted = 0")
    int deductStock(@Param("id") Long id);

    @Update("UPDATE tb_goods SET stock = stock + 1, status = CASE WHEN status = 2 THEN 1 ELSE status END " +
            "WHERE id = #{id} AND deleted = 0")
    int addStock(@Param("id") Long id);

    /** 批量统计多个卖家的在售商品数，避免逐条查库 */
    @Select("<script>SELECT seller_id AS sellerId, COUNT(*) AS cnt FROM tb_goods " +
            "WHERE seller_id IN " +
            "<foreach collection='ids' item='id' open='(' separator=',' close=')'>#{id}</foreach> " +
            "AND status = 1 AND deleted = 0 GROUP BY seller_id</script>")
    List<Map<String, Object>> countGoodsBySellers(@Param("ids") List<Long> ids);
}
