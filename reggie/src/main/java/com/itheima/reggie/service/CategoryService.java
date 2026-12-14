package com.itheima.reggie.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.itheima.reggie.entity.Category;

/**
 * 分类业务接口
 */
public interface CategoryService extends IService<Category> {

    /**
     * 根据 id 删除分类，删除前校验分类是否关联了菜品或套餐
     */
    void remove(Long id);
}