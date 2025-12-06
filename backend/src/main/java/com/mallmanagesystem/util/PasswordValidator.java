package com.mallmanagesystem.util;

import lombok.extern.slf4j.Slf4j;
import java.util.regex.Pattern;

/**
 * 密码复杂度验证工具类
 *
 * @author system
 * @version 1.0.0
 * @since 2025-11-03
 */
@Slf4j
public class PasswordValidator {

    // 密码复杂度正则表达式
    private static final Pattern PATTERN_LENGTH = Pattern.compile(".{8,32}"); // 8-32位
    private static final Pattern PATTERN_UPPERCASE = Pattern.compile("[A-Z]"); // 至少1个大写字母
    private static final Pattern PATTERN_LOWERCASE = Pattern.compile("[a-z]"); // 至少1个小写字母
    private static final Pattern PATTERN_DIGIT = Pattern.compile("[0-9]"); // 至少1个数字
    private static final Pattern PATTERN_SPECIAL = Pattern.compile("[!@#$%^&*()_+\\-=\\[\\]{};':\"\\|,.<>/?]"); // 至少1个特殊字符

    /**
     * 验证密码复杂度
     *
     * @param password 待验证的密码
     * @return ValidationResult 验证结果
     */
    public static ValidationResult validatePassword(String password) {
        if (password == null) {
            return ValidationResult.error("密码不能为空");
        }

        // 验证长度
        if (!PATTERN_LENGTH.matcher(password).matches()) {
            return ValidationResult.error("密码长度必须在8-32位之间");
        }

        // 验证大写字母
        if (!PATTERN_UPPERCASE.matcher(password).matches()) {
            return ValidationResult.error("密码必须包含至少1个大写字母");
        }

        // 验证小写字母
        if (!PATTERN_LOWERCASE.matcher(password).matches()) {
            return ValidationResult.error("密码必须包含至少1个小写字母");
        }

        // 验证数字
        if (!PATTERN_DIGIT.matcher(password).matches()) {
            return ValidationResult.error("密码必须包含至少1个数字");
        }

        // 验证特殊字符
        if (!PATTERN_SPECIAL.matcher(password).matches()) {
            return ValidationResult.error("密码必须包含至少1个特殊字符(!@#$%^&*()_+-=[]{};':\"|,.<>/? )");
        }

        // 验证常见弱密码
        if (isWeakPassword(password)) {
            return ValidationResult.error("密码过于简单，请使用更复杂的密码");
        }

        return ValidationResult.success();
    }

    /**
     * 快速验证密码是否符合基本要求（不包含特殊字符要求）
     *
     * @param password 待验证的密码
     * @return 验证结果
     */
    public static ValidationResult validateBasicPassword(String password) {
        if (password == null) {
            return ValidationResult.error("密码不能为空");
        }

        // 验证长度
        if (!PATTERN_LENGTH.matcher(password).matches()) {
            return ValidationResult.error("密码长度必须在8-32位之间");
        }

        // 验证包含字母和数字
        boolean hasLetter = PATTERN_UPPERCASE.matcher(password).matches() ||
                          PATTERN_LOWERCASE.matcher(password).matches();
        boolean hasDigit = PATTERN_DIGIT.matcher(password).matches();

        if (!hasLetter || !hasDigit) {
            return ValidationResult.error("密码必须包含字母和数字");
        }

        // 验证常见弱密码
        if (isWeakPassword(password)) {
            return ValidationResult.error("密码过于简单，请使用更复杂的密码");
        }

        return ValidationResult.success();
    }

    /**
     * 检查是否为常见弱密码
     *
     * @param password 密码
     * @return true 如果是弱密码
     */
    private static boolean isWeakPassword(String password) {
        String lowerPassword = password.toLowerCase();

        // 常见弱密码列表
        String[] weakPasswords = {
            "123456", "password", "12345678", "qwerty", "123456789",
            "12345", "1234", "111111", "1234567", "dragon",
            "123123", "baseball", "abc123", "football", "monkey",
            "letmein", "696969", "shadow", "master", "666666",
            "qwertyuiop", "123321", "mustang", "1234567890", "michael",
            "654321", "pussy", "superman", "1qaz2wsx", "7777777",
            "fuckyou", "121212", "000000", "qazwsx", "123qwe",
            "admin", "root", "user", "test", "guest"
        };

        for (String weak : weakPasswords) {
            if (lowerPassword.equals(weak) || lowerPassword.contains(weak)) {
                return true;
            }
        }

        // 检查键盘顺序
        if (isKeyboardSequence(lowerPassword)) {
            return true;
        }

        // 检查重复字符
        if (hasTooManyRepeatingChars(password)) {
            return true;
        }

        return false;
    }

    /**
     * 检查是否为键盘顺序密码
     */
    private static boolean isKeyboardSequence(String password) {
        // 键盘行序列
        String[] sequences = {
            "qwertyuiop", "asdfghjkl", "zxcvbnm",
            "1234567890", "qazwsxedcrfvtgbyhnujmikolp"
        };

        for (String seq : sequences) {
            if (seq.contains(password) || new StringBuilder(seq).reverse().toString().contains(password)) {
                return true;
            }
        }

        return false;
    }

    /**
     * 检查重复字符是否过多
     */
    private static boolean hasTooManyRepeatingChars(String password) {
        if (password.length() < 3) {
            return false;
        }

        int maxRepeats = 0;
        int currentRepeats = 1;

        for (int i = 1; i < password.length(); i++) {
            if (password.charAt(i) == password.charAt(i - 1)) {
                currentRepeats++;
            } else {
                maxRepeats = Math.max(maxRepeats, currentRepeats);
                currentRepeats = 1;
            }
        }

        maxRepeats = Math.max(maxRepeats, currentRepeats);

        return maxRepeats > 3; // 超过3个连续相同字符视为弱密码
    }

    /**
     * 获取密码强度评分
     *
     * @param password 密码
     * @return 强度评分 (0-100)
     */
    public static int getPasswordStrength(String password) {
        if (password == null) {
            return 0;
        }

        int score = 0;

        // 长度评分
        if (password.length() >= 8) score += 20;
        if (password.length() >= 12) score += 10;
        if (password.length() >= 16) score += 10;

        // 字符类型评分
        if (PATTERN_LOWERCASE.matcher(password).matches()) score += 10;
        if (PATTERN_UPPERCASE.matcher(password).matches()) score += 10;
        if (PATTERN_DIGIT.matcher(password).matches()) score += 10;
        if (PATTERN_SPECIAL.matcher(password).matches()) score += 20;

        // 复杂度评分
        if (getCharacterVariety(password) >= 3) score += 10;
        if (getCharacterVariety(password) >= 4) score += 10;

        // 扣分项
        if (isWeakPassword(password)) score -= 30;
        if (hasTooManyRepeatingChars(password)) score -= 20;

        return Math.max(0, Math.min(100, score));
    }

    /**
     * 获取字符种类数量
     */
    private static int getCharacterVariety(String password) {
        int variety = 0;
        if (PATTERN_LOWERCASE.matcher(password).matches()) variety++;
        if (PATTERN_UPPERCASE.matcher(password).matches()) variety++;
        if (PATTERN_DIGIT.matcher(password).matches()) variety++;
        if (PATTERN_SPECIAL.matcher(password).matches()) variety++;
        return variety;
    }

    /**
     * 获取密码强度等级描述
     *
     * @param password 密码
     * @return 强度等级
     */
    public static String getPasswordStrengthLevel(String password) {
        int strength = getPasswordStrength(password);

        if (strength >= 80) return "强";
        if (strength >= 60) return "中";
        if (strength >= 40) return "弱";
        return "很弱";
    }

    /**
     * 验证结果类
     */
    public static class ValidationResult {
        private boolean success;
        private String message;

        private ValidationResult(boolean success, String message) {
            this.success = success;
            this.message = message;
        }

        public static ValidationResult success() {
            return new ValidationResult(true, "密码验证通过");
        }

        public static ValidationResult success(String message) {
            return new ValidationResult(true, message);
        }

        public static ValidationResult error(String message) {
            return new ValidationResult(false, message);
        }

        public boolean isSuccess() {
            return success;
        }

        public String getMessage() {
            return message;
        }
    }
}