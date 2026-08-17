package com.example.wechat.utils;

import org.apache.commons.codec.digest.DigestUtils;

public class Md5Utils {

    /**
     * 对字符串进行 MD5 加密（32 位小写）
     * @param input 待加密的字符串
     * @return 加密后的字符串
     */
    public static String encrypt(String input) {
        if (input == null || input.isEmpty()) {
            throw new IllegalArgumentException("输入字符串不能为空");
        }
        // 直接调用工具类方法，返回 32 位小写 MD5
        return DigestUtils.md5Hex(input);
    }

    /**
     * 带盐值的 MD5 加密（增强安全性）
     * @param input 待加密的字符串
     * @param salt 盐值（随机字符串，用于防止彩虹表破解）
     * @return 加密后的字符串
     */
    public static String encryptWithSalt(String input, String salt) {
        // 盐值拼接规则：可自定义（如 input + salt 或 salt + input）
        String saltedInput = input + ":" + salt;
        return DigestUtils.md5Hex(saltedInput);
    }
}



