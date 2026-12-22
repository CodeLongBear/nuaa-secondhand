package com.nuaa.secondhand.dto;

import lombok.Data;

/** 用户信誉统计：平均评分 + 评价数 + 好评数（评分>=4 记为好评） */
@Data
public class ReputationDTO {

    /** 平均评分（1-5） */
    private Double avgScore;

    /** 评价总数 */
    private Long reviewCount;

    /** 好评数（评分 >= 4） */
    private Long goodCount;
}
