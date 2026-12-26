package com.nuaa.secondhand.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;

/** 商品发布入参：卖家身份由登录态提供，不接受 sellerId/status/viewCount 等服务端字段 */
@Data
public class GoodsPublishDTO {

    @NotBlank(message = "标题不能为空")
    @Size(max = 100, message = "标题不能超过 100 字")
    private String title;

    @Size(max = 1000, message = "描述不能超过 1000 字")
    private String description;

    @Size(max = 50, message = "分类名过长")
    private String category;

    @NotNull(message = "价格不能为空")
    @DecimalMin(value = "0.01", message = "价格必须大于 0")
    @DecimalMax(value = "999999.99", message = "价格超出范围")
    private BigDecimal price;

    @Size(max = 1000, message = "图片地址过长")
    private String images;

    @Size(max = 100, message = "位置描述过长")
    private String location;

    @DecimalMin(value = "-180", message = "经度不合法")
    @DecimalMax(value = "180", message = "经度不合法")
    private Double longitude;

    @DecimalMin(value = "-90", message = "纬度不合法")
    @DecimalMax(value = "90", message = "纬度不合法")
    private Double latitude;

    @Size(max = 200, message = "成色描述过长")
    private String conditionDesc;

    @Min(value = 1, message = "库存至少为 1")
    @Max(value = 9999, message = "库存超出范围")
    private Integer stock;

    @Min(value = 0, message = "热门标记不合法")
    @Max(value = 1, message = "热门标记不合法")
    private Integer isHot;
}
