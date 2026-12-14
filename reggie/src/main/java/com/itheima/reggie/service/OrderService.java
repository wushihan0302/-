package com.itheima.reggie.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.itheima.reggie.entity.Orders;

/**
 * 订单业务接口
 */
public interface OrderService extends IService<Orders> {

    /** 用户下单 */
    void submit(Orders orders);
}