package com.itheima.reggie.common;

import java.util.Random;

/**
 * 随机验证码工具类
 */
public class ValidateCodeUtils {

    /**
     * 随机生成指定长度的数字验证码
     */
    public static String generateCode(int length) {
        Random random = new Random();
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < length; i++) {
            sb.append(random.nextInt(10));
        }
        return sb.toString();
    }

    /**
     * 随机生成 4 位验证码
     */
    public static String generateValidateCode() {
        return generateCode(4);
    }
}