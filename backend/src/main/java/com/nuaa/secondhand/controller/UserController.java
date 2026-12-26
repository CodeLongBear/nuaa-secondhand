package com.nuaa.secondhand.controller;

import com.nuaa.secondhand.annotation.RateLimit;
import com.nuaa.secondhand.dto.LoginFormDTO;
import com.nuaa.secondhand.dto.Result;
import com.nuaa.secondhand.service.UserService;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/user")
@Validated
public class UserController {

    @Resource
    private UserService userService;

    /** 发送验证码 */
    @RateLimit(limit = 5, seconds = 60, message = "验证码发送过于频繁，请稍后再试")
    @PostMapping("/code")
    public Result sendCode(@RequestParam @NotBlank(message = "学号不能为空") String studentNo) {
        return userService.sendCode(studentNo);
    }

    /** 登录 */
    @PostMapping("/login")
    public Result login(@Valid @RequestBody LoginFormDTO loginForm) {
        return userService.login(loginForm);
    }

    /** 当前登录用户 */
    @GetMapping("/me")
    public Result me() {
        return userService.me();
    }

    /** 退出登录：删除服务端会话 token */
    @PostMapping("/logout")
    public Result logout(HttpServletRequest request) {
        return userService.logout(request.getHeader("authorization"));
    }

    /** 用户列表 */
    @GetMapping("/list")
    public Result list(@RequestParam(defaultValue = "1") int page,
                       @RequestParam(defaultValue = "20") int size) {
        return userService.listUsers(page, size);
    }

    /** 用户详情 */
    @GetMapping("/detail/{id}")
    public Result detail(@PathVariable Long id) {
        return userService.userDetail(id);
    }

    /** 用户发布的在售商品 */
    @GetMapping("/goods/{id}")
    public Result goods(@PathVariable Long id,
                        @RequestParam(defaultValue = "1") int page,
                        @RequestParam(defaultValue = "20") int size) {
        return userService.userGoods(id, page, size);
    }
}
