package com.itheima.reggie.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.itheima.reggie.common.R;
import com.itheima.reggie.entity.Dish;
import com.itheima.reggie.entity.Setmeal;
import com.itheima.reggie.entity.ShoppingCart;
import com.itheima.reggie.service.DishService;
import com.itheima.reggie.service.SetmealService;
import com.itheima.reggie.service.ShoppingCartService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpSession;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 购物车管理
 */
@RestController
@RequestMapping("/shoppingCart")
@Slf4j
public class ShoppingCartController {

    @Autowired
    private ShoppingCartService shoppingCartService;

    @Autowired
    private DishService dishService;

    @Autowired
    private SetmealService setmealService;

    /**
     * 添加购物车（也可用于增加数量）
     */
    @PostMapping("/add")
    public R<ShoppingCart> add(@RequestBody ShoppingCart shoppingCart, HttpSession session) {
        Long userId = (Long) session.getAttribute("user");
        if (userId == null) {
            return R.error("NOTLOGIN");
        }
        shoppingCart.setUserId(userId);

        Long dishId = shoppingCart.getDishId();
        if (dishId != null) {
            // 保存菜品名称、图片、单价，方便购物车与下单时展示结算
            Dish dish = dishService.getById(dishId);
            if (dish == null) {
                return R.error("菜品不存在");
            }
            shoppingCart.setName(dish.getName());
            shoppingCart.setImage(dish.getImage());
            if (shoppingCart.getAmount() == null) {
                shoppingCart.setAmount(dish.getPrice().divide(new BigDecimal(100)));
            }
        } else {
            Setmeal setmeal = setmealService.getById(shoppingCart.getSetmealId());
            if (setmeal == null) {
                return R.error("套餐不存在");
            }
            shoppingCart.setName(setmeal.getName());
            shoppingCart.setImage(setmeal.getImage());
            if (shoppingCart.getAmount() == null) {
                shoppingCart.setAmount(setmeal.getPrice().divide(new BigDecimal(100)));
            }
        }

        LambdaQueryWrapper<ShoppingCart> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(ShoppingCart::getUserId, userId);

        if (dishId != null) {
            // 菜品：还要区分口味
            queryWrapper.eq(ShoppingCart::getDishId, dishId);
            if (StringUtils.hasText(shoppingCart.getDishFlavor())) {
                queryWrapper.eq(ShoppingCart::getDishFlavor, shoppingCart.getDishFlavor());
            }
        } else {
            queryWrapper.eq(ShoppingCart::getSetmealId, shoppingCart.getSetmealId());
        }

        ShoppingCart cart = shoppingCartService.getOne(queryWrapper);
        if (cart != null) {
            // 已存在则数量加 1
            cart.setNumber(cart.getNumber() + 1);
            shoppingCartService.updateById(cart);
        } else {
            shoppingCart.setNumber(1);
            shoppingCart.setCreateTime(LocalDateTime.now());
            shoppingCartService.save(shoppingCart);
            cart = shoppingCart;
        }
        return R.success(cart);
    }

    /**
     * 查询购物车
     */
    @GetMapping("/list")
    public R<List<ShoppingCart>> list(HttpSession session) {
        Long userId = (Long) session.getAttribute("user");
        if (userId == null) {
            return R.error("NOTLOGIN");
        }

        LambdaQueryWrapper<ShoppingCart> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(ShoppingCart::getUserId, userId);
        queryWrapper.orderByDesc(ShoppingCart::getCreateTime);
        return R.success(shoppingCartService.list(queryWrapper));
    }

    /**
     * 减少购物车中商品数量
     */
    @PostMapping("/sub")
    public R<ShoppingCart> sub(@RequestBody ShoppingCart shoppingCart, HttpSession session) {
        Long userId = (Long) session.getAttribute("user");
        if (userId == null) {
            return R.error("NOTLOGIN");
        }

        // 官方前端只传 dishId / setmealId，这里按商品定位购物车记录
        LambdaQueryWrapper<ShoppingCart> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(ShoppingCart::getUserId, userId);
        if (shoppingCart.getDishId() != null) {
            queryWrapper.eq(ShoppingCart::getDishId, shoppingCart.getDishId());
        } else if (shoppingCart.getSetmealId() != null) {
            queryWrapper.eq(ShoppingCart::getSetmealId, shoppingCart.getSetmealId());
        } else {
            queryWrapper.eq(ShoppingCart::getId, shoppingCart.getId());
        }
        queryWrapper.orderByDesc(ShoppingCart::getCreateTime);
        queryWrapper.last("limit 1");

        ShoppingCart cart = shoppingCartService.getOne(queryWrapper);
        if (cart == null) {
            return R.error("购物车中没有该商品");
        }

        if (cart.getNumber() > 1) {
            cart.setNumber(cart.getNumber() - 1);
            shoppingCartService.updateById(cart);
        } else {
            // 数量减为 0 则删除该商品
            shoppingCartService.removeById(cart.getId());
            cart.setNumber(0);
        }
        return R.success(cart);
    }

    /**
     * 清空购物车
     */
    @DeleteMapping("/clean")
    public R<String> clean(HttpSession session) {
        Long userId = (Long) session.getAttribute("user");
        if (userId == null) {
            return R.error("NOTLOGIN");
        }

        LambdaQueryWrapper<ShoppingCart> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(ShoppingCart::getUserId, userId);
        shoppingCartService.remove(queryWrapper);
        return R.success("清空购物车成功");
    }
}