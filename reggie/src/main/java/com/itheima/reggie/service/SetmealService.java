package com.itheima.reggie.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.itheima.reggie.dto.SetmealDto;
import com.itheima.reggie.entity.Setmeal;

import java.util.List;

/**
 * 套餐业务接口
 */
public interface SetmealService extends IService<Setmeal> {

    /** 新增套餐，同时保存套餐与菜品的关联关系 */
    void saveWithDish(SetmealDto setmealDto);

    /** 根据 id 查询套餐及关联菜品 */
    SetmealDto getByIdWithDish(Long id);

    /** 修改套餐，同时更新套餐与菜品的关联关系 */
    void updateWithDish(SetmealDto setmealDto);

    /** 批量删除套餐，同时删除套餐与菜品的关联关系 */
    void deleteWithDish(List<Long> ids);
}