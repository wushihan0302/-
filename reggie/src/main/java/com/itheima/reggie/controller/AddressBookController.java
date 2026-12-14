package com.itheima.reggie.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.itheima.reggie.common.R;
import com.itheima.reggie.entity.AddressBook;
import com.itheima.reggie.service.AddressBookService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpSession;
import java.util.List;

/**
 * 地址簿管理
 */
@RestController
@RequestMapping("/addressBook")
@Slf4j
public class AddressBookController {

    @Autowired
    private AddressBookService addressBookService;

    /**
     * 查询当前用户的全部地址
     */
    @GetMapping("/list")
    public R<List<AddressBook>> list(HttpSession session) {
        Long userId = (Long) session.getAttribute("user");
        if (userId == null) {
            return R.error("NOTLOGIN");
        }

        LambdaQueryWrapper<AddressBook> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(AddressBook::getUserId, userId);
        queryWrapper.orderByDesc(AddressBook::getUpdateTime);
        return R.success(addressBookService.list(queryWrapper));
    }

    /**
     * 新增地址（官方前端使用 POST）
     */
    @PostMapping
    public R<AddressBook> add(@RequestBody AddressBook addressBook, HttpSession session) {
        return saveAddress(addressBook, session, true);
    }

    /**
     * 更新最新地址（用户端下单页展示）
     */
    @GetMapping("/lastUpdate")
    public R<AddressBook> lastUpdate(HttpSession session) {
        Long userId = (Long) session.getAttribute("user");
        if (userId == null) {
            return R.error("NOTLOGIN");
        }
        LambdaQueryWrapper<AddressBook> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(AddressBook::getUserId, userId);
        queryWrapper.orderByDesc(AddressBook::getUpdateTime);
        queryWrapper.last("limit 1");
        AddressBook addressBook = addressBookService.getOne(queryWrapper);
        return R.success(addressBook);
    }

    /**
     * 新增或修改地址
     */
    @PutMapping
    public R<AddressBook> save(@RequestBody AddressBook addressBook, HttpSession session) {
        return saveAddress(addressBook, session, false);
    }

    private R<AddressBook> saveAddress(AddressBook addressBook, HttpSession session, boolean forceInsert) {
        Long userId = (Long) session.getAttribute("user");
        if (userId == null) {
            return R.error("NOTLOGIN");
        }
        addressBook.setUserId(userId);

        // 有 id 说明是修改
        if (!forceInsert && addressBook.getId() != null) {
            addressBookService.updateById(addressBook);
            return R.success(addressBook);
        }

        // 新增地址：第一个地址默认设为默认地址
        addressBook.setId(null);
        addressBook.setIsDefault(0);
        LambdaQueryWrapper<AddressBook> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(AddressBook::getUserId, userId);
        long count = addressBookService.count(queryWrapper);
        if (count == 0) {
            addressBook.setIsDefault(1);
        }
        addressBookService.save(addressBook);
        return R.success(addressBook);
    }

    /**
     * 根据 id 查询地址
     */
    @GetMapping("/{id}")
    public R<AddressBook> get(@PathVariable Long id) {
        AddressBook addressBook = addressBookService.getById(id);
        if (addressBook == null) {
            return R.error("没有查询到该地址信息");
        }
        return R.success(addressBook);
    }

    /**
     * 设置默认地址
     */
    @PutMapping("/default")
    public R<AddressBook> setDefault(@RequestBody AddressBook addressBook, HttpSession session) {
        Long userId = (Long) session.getAttribute("user");
        if (userId == null) {
            return R.error("NOTLOGIN");
        }

        AddressBook address = addressBookService.getById(addressBook.getId());
        if (address == null) {
            return R.error("该地址不存在");
        }

        // 先将该用户所有地址的 is_default 置为 0
        LambdaUpdateWrapper<AddressBook> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.eq(AddressBook::getUserId, userId);
        updateWrapper.set(AddressBook::getIsDefault, 0);
        addressBookService.update(updateWrapper);

        // 再将选中的地址设为默认
        address.setIsDefault(1);
        addressBookService.updateById(address);

        return R.success(address);
    }

    /**
     * 查询默认地址
     */
    @GetMapping("/default")
    public R<AddressBook> getDefault(HttpSession session) {
        Long userId = (Long) session.getAttribute("user");
        if (userId == null) {
            return R.error("NOTLOGIN");
        }

        LambdaQueryWrapper<AddressBook> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(AddressBook::getUserId, userId);
        queryWrapper.eq(AddressBook::getIsDefault, 1);
        queryWrapper.last("limit 1");
        AddressBook addressBook = addressBookService.getOne(queryWrapper);

        if (addressBook == null) {
            return R.error("没有查询到默认地址");
        }
        return R.success(addressBook);
    }

    /**
     * 删除地址
     */
    @DeleteMapping
    public R<String> delete(Long id) {
        addressBookService.removeById(id);
        return R.success("地址删除成功");
    }
}