package com.nuaa.secondhand.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/** 登录表单 */
@Data
public class LoginFormDTO {

    /** 学号 */
    @NotBlank(message = "学号不能为空")
    private String studentNo;

    /** 验证码 */
    @NotBlank(message = "验证码不能为空")
    private String code;
}
