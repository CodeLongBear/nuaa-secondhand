package com.nuaa.secondhand.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** 签到记录 */
@Data
@TableName("tb_sign")
public class Sign {

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 签到用户 */
    private Long userId;

    /** 签到日期 */
    private LocalDate signDate;

    private LocalDateTime createTime;
}
