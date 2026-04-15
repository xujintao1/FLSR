package com.hr.util;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;

/**
 * 身份证工具类
 */
public class IdCardUtils {

    /**
     * 从身份证号解析信息
     */
    public static Map<String, Object> parseIdCard(String idCard) {
        Map<String, Object> result = new HashMap<>();
        if (idCard == null || idCard.length() != 18) {
            return result;
        }
        
        // 解析出生日期
        String birthStr = idCard.substring(6, 14);
        try {
            LocalDate birthday = LocalDate.parse(birthStr, DateTimeFormatter.ofPattern("yyyyMMdd"));
            result.put("birthday", birthday);
            result.put("age", LocalDate.now().getYear() - birthday.getYear());
        } catch (Exception e) {
            // ignore
        }
        
        // 解析性别（第17位，奇数为男，偶数为女）
        int genderCode = Integer.parseInt(idCard.substring(16, 17));
        result.put("gender", genderCode % 2 == 1 ? "M" : "F");
        
        return result;
    }
    
    /**
     * 验证身份证号是否有效
     */
    public static boolean isValid(String idCard) {
        if (idCard == null || idCard.length() != 18) {
            return false;
        }
        
        // 加权因子
        int[] weights = {7, 9, 10, 5, 8, 4, 2, 1, 6, 3, 7, 9, 10, 5, 8, 4, 2};
        // 校验码
        char[] checkCodes = {'1', '0', 'X', '9', '8', '7', '6', '5', '4', '3', '2'};
        
        int sum = 0;
        for (int i = 0; i < 17; i++) {
            char c = idCard.charAt(i);
            if (!Character.isDigit(c)) return false;
            sum += (c - '0') * weights[i];
        }
        
        char checkCode = checkCodes[sum % 11];
        char lastChar = Character.toUpperCase(idCard.charAt(17));
        
        return checkCode == lastChar;
    }
}
