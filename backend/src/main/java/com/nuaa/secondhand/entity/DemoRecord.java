package com.nuaa.secondhand.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/** 并发演示记录（持久化，手动删除才消失） */
@Data
@TableName("tb_demo_record")
public class DemoRecord {

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    private Long goodsId;

    private String goodsTitle;

    /** 抢购人数 */
    private Integer count;

    private Integer success;

    private Integer fail;

    private Integer stockBefore;

    private Integer stockAfter;

    /** 失败原因（JSON 字符串） */
    private String failReasons;

    private LocalDateTime createTime;
}
