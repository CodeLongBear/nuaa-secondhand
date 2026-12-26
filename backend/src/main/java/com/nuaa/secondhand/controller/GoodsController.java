package com.nuaa.secondhand.controller;

import com.nuaa.secondhand.dto.GoodsPublishDTO;
import com.nuaa.secondhand.dto.GoodsUpdateDTO;
import com.nuaa.secondhand.dto.Result;
import com.nuaa.secondhand.service.GoodsService;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;

import java.math.BigDecimal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/goods")
public class GoodsController {

    @Resource
    private GoodsService goodsService;

    /** 商品详情 */
    @GetMapping("/detail/{id}")
    public Result detail(@PathVariable Long id) {
        return goodsService.detail(id);
    }

    /** 商品列表 / 搜索 */
    @GetMapping("/list")
    public Result list(@RequestParam(defaultValue = "1") int page,
                       @RequestParam(defaultValue = "10") int size,
                       @RequestParam(required = false) String category,
                       @RequestParam(required = false) String keyword,
                       @RequestParam(required = false) String sort,
                       @RequestParam(required = false) BigDecimal priceMin,
                       @RequestParam(required = false) BigDecimal priceMax,
                       @RequestParam(required = false) String condition) {
        return goodsService.pageList(page, size, category, keyword, sort, priceMin, priceMax, condition);
    }

    /** 发布商品 */
    @PostMapping("/publish")
    public Result publish(@Valid @RequestBody GoodsPublishDTO dto) {
        return goodsService.publish(dto);
    }

    /** 更新商品 */
    @PutMapping
    public Result update(@Valid @RequestBody GoodsUpdateDTO dto) {
        return goodsService.updateGoods(dto);
    }

    /** 下架/删除 */
    @DeleteMapping("/{id}")
    public Result delete(@PathVariable Long id) {
        return goodsService.deleteGoods(id);
    }

    /** 取消发布（下架，保留商品信息） */
    @PutMapping("/offline/{id}")
    public Result offline(@PathVariable Long id) {
        return goodsService.offlineGoods(id);
    }

    /** 我的商品（当前用户发布的所有商品） */
    @GetMapping("/my")
    public Result my() {
        return goodsService.myGoods();
    }

    /** 热门抢购 */
    @GetMapping("/hot")
    public Result hot() {
        return goodsService.hotList();
    }

    /** 附近的商品（GeoHash） */
    @GetMapping("/nearby")
    public Result nearby(@RequestParam Double longitude,
                         @RequestParam Double latitude,
                         @RequestParam(defaultValue = "5") Double radius,
                         @RequestParam(defaultValue = "1") int page,
                         @RequestParam(defaultValue = "20") int size) {
        return goodsService.nearby(longitude, latitude, radius, page, size);
    }

    /** 对账：重建附近商品 GEO 索引（幂等） */
    @PostMapping("/reconcile")
    public Result reconcile() {
        return goodsService.reconcileGeo();
    }

    /** 商品 UV 浏览量 */
    @GetMapping("/uv/{id}")
    public Result uv(@PathVariable Long id) {
        return goodsService.uvCount(id);
    }

    /** 我的搜索历史 */
    @GetMapping("/search/history")
    public Result searchHistory() {
        return goodsService.searchHistory();
    }

    /** 热门搜索词 */
    @GetMapping("/search/hot")
    public Result searchHot() {
        return goodsService.searchHot();
    }
}
