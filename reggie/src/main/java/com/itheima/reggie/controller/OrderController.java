package com.itheima.reggie.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.itheima.reggie.common.R;
import com.itheima.reggie.dto.OrdersDto;
import com.itheima.reggie.entity.OrderDetail;
import com.itheima.reggie.entity.Orders;
import com.itheima.reggie.entity.ShoppingCart;
import com.itheima.reggie.service.OrderDetailService;
import com.itheima.reggie.service.OrderService;
import com.itheima.reggie.service.ShoppingCartService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpSession;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * 订单管理
 */
@RestController
@RequestMapping("/order")
@Slf4j
public class OrderController {

    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @Autowired
    private OrderService orderService;

    @Autowired
    private OrderDetailService orderDetailService;

    @Autowired
    private ShoppingCartService shoppingCartService;

    /**
     * 管理端订单分页查询（含订单明细）
     */
    @GetMapping("/page")
    public R<Page<OrdersDto>> page(int page, int pageSize, String number, String beginTime, String endTime) {
        Page<Orders> pageInfo = new Page<>(page, pageSize);

        LambdaQueryWrapper<Orders> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.like(StringUtils.hasText(number), Orders::getNumber, number);
        if (StringUtils.hasText(beginTime)) {
            queryWrapper.ge(Orders::getOrderTime, parseTime(beginTime));
        }
        if (StringUtils.hasText(endTime)) {
            queryWrapper.le(Orders::getOrderTime, parseEndTime(endTime));
        }
        queryWrapper.orderByDesc(Orders::getOrderTime);
        orderService.page(pageInfo, queryWrapper);

        List<OrdersDto> records = new ArrayList<>();
        for (Orders orders : pageInfo.getRecords()) {
            OrdersDto ordersDto = new OrdersDto();
            BeanUtils.copyProperties(orders, ordersDto);

            LambdaQueryWrapper<OrderDetail> detailWrapper = new LambdaQueryWrapper<>();
            detailWrapper.eq(OrderDetail::getOrderId, orders.getId());
            ordersDto.setOrderDetails(orderDetailService.list(detailWrapper));

            records.add(ordersDto);
        }

        Page<OrdersDto> dtoPage = new Page<>(pageInfo.getCurrent(), pageInfo.getSize(), pageInfo.getTotal());
        dtoPage.setRecords(records);
        return R.success(dtoPage);
    }

    /**
     * 修改订单状态（派送、完成）
     */
    @PutMapping
    public R<String> update(@RequestBody Orders orders) {
        orderService.updateById(orders);
        return R.success("订单状态修改成功");
    }

    /**
     * 用户下单
     */
    @PostMapping("/submit")
    public R<String> submit(@RequestBody Orders orders, HttpSession session) {
        Long userId = (Long) session.getAttribute("user");
        if (userId == null) {
            return R.error("NOTLOGIN");
        }
        orders.setUserId(userId);
        orderService.submit(orders);
        return R.success("下单成功");
    }

    /**
     * 用户端查询全部订单（个人中心最新订单）
     */
    @GetMapping("/list")
    public R<List<OrdersDto>> list(HttpSession session) {
        Long userId = (Long) session.getAttribute("user");
        if (userId == null) {
            return R.error("NOTLOGIN");
        }
        LambdaQueryWrapper<Orders> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(Orders::getUserId, userId);
        queryWrapper.orderByDesc(Orders::getOrderTime);
        List<Orders> ordersList = orderService.list(queryWrapper);
        return R.success(buildDtoList(ordersList));
    }

    /**
     * 再来一单：把原订单的菜品重新加入购物车
     */
    @PostMapping("/again")
    public R<String> again(@RequestBody Orders orders, HttpSession session) {
        Long userId = (Long) session.getAttribute("user");
        if (userId == null) {
            return R.error("NOTLOGIN");
        }

        Long orderId = orders.getId();
        LambdaQueryWrapper<OrderDetail> detailWrapper = new LambdaQueryWrapper<>();
        detailWrapper.eq(OrderDetail::getOrderId, orderId);
        List<OrderDetail> details = orderDetailService.list(detailWrapper);

        LambdaQueryWrapper<ShoppingCart> cartWrapper = new LambdaQueryWrapper<>();
        cartWrapper.eq(ShoppingCart::getUserId, userId);
        shoppingCartService.remove(cartWrapper);

        for (OrderDetail detail : details) {
            ShoppingCart cart = new ShoppingCart();
            cart.setUserId(userId);
            cart.setName(detail.getName());
            cart.setImage(detail.getImage());
            cart.setDishId(detail.getDishId());
            cart.setSetmealId(detail.getSetmealId());
            cart.setDishFlavor(detail.getDishFlavor());
            cart.setNumber(detail.getNumber());
            cart.setAmount(detail.getAmount());
            cart.setCreateTime(LocalDateTime.now());
            shoppingCartService.save(cart);
        }
        return R.success("已加入购物车");
    }

    private List<OrdersDto> buildDtoList(List<Orders> ordersList) {
        List<OrdersDto> records = new ArrayList<>();
        for (Orders orders : ordersList) {
            OrdersDto ordersDto = new OrdersDto();
            BeanUtils.copyProperties(orders, ordersDto);

            LambdaQueryWrapper<OrderDetail> detailWrapper = new LambdaQueryWrapper<>();
            detailWrapper.eq(OrderDetail::getOrderId, orders.getId());
            ordersDto.setOrderDetails(orderDetailService.list(detailWrapper));

            records.add(ordersDto);
        }
        return records;
    }

    /**
     * 用户端订单分页查询（含订单明细）
     */
    @GetMapping("/userPage")
    public R<Page<OrdersDto>> userPage(int page, int pageSize, HttpSession session) {
        Long userId = (Long) session.getAttribute("user");
        if (userId == null) {
            return R.error("NOTLOGIN");
        }

        Page<Orders> pageInfo = new Page<>(page, pageSize);
        LambdaQueryWrapper<Orders> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(Orders::getUserId, userId);
        queryWrapper.orderByDesc(Orders::getOrderTime);
        orderService.page(pageInfo, queryWrapper);

        List<OrdersDto> records = new ArrayList<>();
        for (Orders orders : pageInfo.getRecords()) {
            OrdersDto ordersDto = new OrdersDto();
            BeanUtils.copyProperties(orders, ordersDto);

            LambdaQueryWrapper<OrderDetail> detailWrapper = new LambdaQueryWrapper<>();
            detailWrapper.eq(OrderDetail::getOrderId, orders.getId());
            ordersDto.setOrderDetails(orderDetailService.list(detailWrapper));

            records.add(ordersDto);
        }

        Page<OrdersDto> dtoPage = new Page<>(pageInfo.getCurrent(), pageInfo.getSize(), pageInfo.getTotal());
        dtoPage.setRecords(records);
        return R.success(dtoPage);
    }

    /**
     * 兼容 yyyy-MM-dd 和 yyyy-MM-dd HH:mm:ss 两种时间格式
     */
    private LocalDateTime parseTime(String time) {
        if (time.length() <= 10) {
            return LocalDateTime.parse(time + " 00:00:00", DATE_TIME);
        }
        if (time.length() == 16) {
            return LocalDateTime.parse(time + ":00", DATE_TIME);
        }
        return LocalDateTime.parse(time, DATE_TIME);
    }

    /**
     * 结束时间只传日期时，按当天 23:59:59 处理
     */
    private LocalDateTime parseEndTime(String time) {
        if (time.length() <= 10) {
            return LocalDateTime.parse(time + " 23:59:59", DATE_TIME);
        }
        return parseTime(time);
    }
}