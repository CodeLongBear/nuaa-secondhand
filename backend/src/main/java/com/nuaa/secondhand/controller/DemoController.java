package com.nuaa.secondhand.controller;

import com.nuaa.secondhand.dto.Result;
import com.nuaa.secondhand.exception.BusinessException;
import com.nuaa.secondhand.service.DemoService;
import com.nuaa.secondhand.utils.UserHolder;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/** 管理员并发演示接口（仅 admin 可调用） */
@RestController
@RequestMapping("/demo")
public class DemoController {

    private static final int MAX_COUNT = 10000;

    @Resource
    private DemoService demoService;

    @PostMapping("/concurrent")
    public Result concurrent(@RequestParam Long goodsId,
                             @RequestParam(defaultValue = "20") int count) {
        checkAdmin();
        if (count < 1 || count > MAX_COUNT) {
            throw BusinessException.conflict("抢购人数需在 1~" + MAX_COUNT + " 之间");
        }
        return demoService.concurrent(goodsId, count);
    }

    /** 恢复商品库存（admin 演示后一键恢复） */
    @PostMapping("/restore")
    public Result restore(@RequestParam Long goodsId, @RequestParam int stock) {
        checkAdmin();
        return demoService.restoreStock(goodsId, stock);
    }

    /** 演示记录列表（持久化，手动删除才消失） */
    @GetMapping("/records")
    public Result records() {
        checkAdmin();
        return demoService.listRecords();
    }

    /** 删除单条演示记录 */
    @DeleteMapping("/record/{id}")
    public Result deleteRecord(@PathVariable Long id) {
        checkAdmin();
        return demoService.deleteRecord(id);
    }

    /** 查看某商品实际落库的订单明细（数据库证据） */
    @GetMapping("/orders/{goodsId}")
    public Result orders(@PathVariable Long goodsId) {
        checkAdmin();
        return demoService.listOrders(goodsId);
    }

    private void checkAdmin() {
        Map<Object, Object> user = UserHolder.getUser();
        if (user == null || !"1".equals(String.valueOf(user.get("role")))) {
            throw BusinessException.forbidden("仅管理员可演示并发");
        }
    }
}
