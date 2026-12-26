package com.nuaa.secondhand.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.nuaa.secondhand.dto.ReputationDTO;
import com.nuaa.secondhand.entity.Review;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

public interface ReviewMapper extends BaseMapper<Review> {

    /** 统计某用户的信誉：平均评分 + 评价数 + 好评数（评分 >= 4 记为好评） */
    @Select("SELECT IFNULL(AVG(score), 0) AS avgScore, COUNT(*) AS reviewCount, " +
            "IFNULL(SUM(CASE WHEN score >= 4 THEN 1 ELSE 0 END), 0) AS goodCount " +
            "FROM tb_review WHERE target_user_id = #{userId}")
    ReputationDTO reputation(@Param("userId") Long userId);

    /** 批量统计多个用户的信誉，避免逐条查库 */
    @Select("<script>SELECT target_user_id AS userId, IFNULL(AVG(score), 0) AS avgScore, COUNT(*) AS reviewCount, " +
            "IFNULL(SUM(CASE WHEN score &gt;= 4 THEN 1 ELSE 0 END), 0) AS goodCount " +
            "FROM tb_review WHERE target_user_id IN " +
            "<foreach collection='ids' item='id' open='(' separator=',' close=')'>#{id}</foreach> " +
            "GROUP BY target_user_id</script>")
    List<ReputationDTO> reputationBatch(@Param("ids") List<Long> ids);
}
