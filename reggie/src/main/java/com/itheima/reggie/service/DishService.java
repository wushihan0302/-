package com.itheima.reggie.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.itheima.reggie.dto.DishDto;
import com.itheima.reggie.entity.Dish;

import java.util.List;

/**
 * 菜品业务接口
 */
public interface DishService extends IService<Dish> {

    /** 新增菜品，同时保存菜品口味 */
    void saveWithFlavor(DishDto dishDto);

    /** 根据 id 查询菜品及口味 */
    DishDto getByIdWithFlavor(Long id);

    /** 修改菜品，同时更新菜品口味 */
    void updateWithFlavor(DishDto dishDto);

    /** 批量删除菜品，同时删除菜品口味 */
    void deleteWithFlavor(List<Long> ids);
}