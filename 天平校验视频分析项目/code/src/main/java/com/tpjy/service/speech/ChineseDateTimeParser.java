package com.tpjy.service.speech;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Calendar;
import java.util.Date;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 解析本地语音模型返回的普通话日期/时间文本。
 *
 * <p>模型可能返回阿拉伯数字，也可能返回带空格的汉字，如
 * “二 零 二 六年 十一月 二十四日”。这里不依赖语音服务厂商格式。
 */
public final class ChineseDateTimeParser {

    private static final Pattern YEAR_MONTH_DAY = Pattern.compile(
            "(\\d{4})\\s*年\\s*(\\d{1,2})\\s*月\\s*(\\d{1,2})\\s*[日号]?");
    private static final Pattern YEAR_MONTH_DAY_SEP = Pattern.compile(
            "(\\d{4})[./-](\\d{1,2})[./-](\\d{1,2})");
    private static final Pattern MONTH_DAY = Pattern.compile(
            "(\\d{1,2})\\s*月\\s*(\\d{1,2})\\s*[日号]?");
    private static final Pattern TIME = Pattern.compile(
            "(?:上午|下午|晚上|凌晨|早上)?\\s*(\\d{1,2})\\s*[点时:：]\\s*(\\d{1,2})?\\s*分?");
    private static final Pattern FILENAME_TIME = Pattern.compile(
            "(?:VID[_-]?)?(\\d{8})[_-](\\d{6})", Pattern.CASE_INSENSITIVE);

    private ChineseDateTimeParser() {
    }

    /** 解析语音文本中的年月日；缺年时使用 fallback 的年份。 */
    public static LocalDate parseDate(String text, LocalDate fallback) {
        if (text == null || text.trim().isEmpty()) {
            return null;
        }
        String normalized = normalizeNumerals(text);
        Matcher full = YEAR_MONTH_DAY.matcher(normalized);
        if (full.find()) {
            return safeDate(full.group(1), full.group(2), full.group(3));
        }
        Matcher sep = YEAR_MONTH_DAY_SEP.matcher(normalized);
        if (sep.find()) {
            return safeDate(sep.group(1), sep.group(2), sep.group(3));
        }
        Matcher monthDay = MONTH_DAY.matcher(normalized);
        if (monthDay.find()) {
            int year = fallback == null ? Calendar.getInstance().get(Calendar.YEAR) : fallback.getYear();
            return safeDate(String.valueOf(year), monthDay.group(1), monthDay.group(2));
        }
        return null;
    }

    /** 解析语音文本中的时分；上午/下午会转换成 24 小时制。 */
    public static LocalTime parseTime(String text) {
        if (text == null || text.trim().isEmpty()) {
            return null;
        }
        String normalized = normalizeNumerals(text);
        Matcher matcher = TIME.matcher(normalized);
        if (!matcher.find()) {
            return null;
        }
        int hour = integer(matcher.group(1));
        int minute = matcher.group(2) == null ? 0 : integer(matcher.group(2));
        String prefix = normalized.substring(Math.max(0, matcher.start()), matcher.start(1));
        if ((prefix.contains("下午") || prefix.contains("晚上")) && hour < 12) {
            hour += 12;
        } else if ("12".equals(matcher.group(1)) && (prefix.contains("上午") || prefix.contains("凌晨"))) {
            hour = 0;
        }
        if (hour >= 0 && hour < 24 && minute >= 0 && minute < 60) {
            return LocalTime.of(hour, minute);
        }
        return null;
    }

    /** 从常见视频文件名中解析录制时间。 */
    public static LocalDateTime parseFilename(String filename) {
        if (filename == null) {
            return null;
        }
        Matcher matcher = FILENAME_TIME.matcher(filename);
        if (!matcher.find()) {
            return null;
        }
        try {
            LocalDate date = LocalDate.of(
                    Integer.parseInt(matcher.group(1).substring(0, 4)),
                    Integer.parseInt(matcher.group(1).substring(4, 6)),
                    Integer.parseInt(matcher.group(1).substring(6, 8)));
            String time = matcher.group(2);
            return LocalDateTime.of(date,
                    LocalTime.of(Integer.parseInt(time.substring(0, 2)),
                            Integer.parseInt(time.substring(2, 4)),
                            Integer.parseInt(time.substring(4, 6))));
        } catch (RuntimeException e) {
            return null;
        }
    }

    public static Date toDate(LocalDateTime value) {
        if (value == null) {
            return null;
        }
        return Date.from(value.atZone(java.time.ZoneId.systemDefault()).toInstant());
    }

    private static LocalDate safeDate(String year, String month, String day) {
        try {
            LocalDate date = LocalDate.of(integer(year), integer(month), integer(day));
            return date.getYear() >= 2000 && date.getYear() <= 2100 ? date : null;
        } catch (RuntimeException e) {
            return null;
        }
    }

    private static int integer(String text) {
        if (text == null || text.trim().isEmpty()) {
            return -1;
        }
        String normalized = normalizeNumerals(text).replaceAll("[^0-9]", "");
        return normalized.isEmpty() ? -1 : Integer.parseInt(normalized);
    }

    /** 将连续汉字数字转为阿拉伯数字，保留原有分隔符和文字。 */
    public static String normalizeNumerals(String text) {
        if (text == null) {
            return null;
        }
        String source = text.replace("〇", "零").replace("○", "零");
        StringBuilder out = new StringBuilder();
        int i = 0;
        while (i < source.length()) {
            char c = source.charAt(i);
            if (!isNumeral(c)) {
                out.append(c);
                i++;
                continue;
            }
            int start = i;
            while (i < source.length() && (isNumeral(source.charAt(i))
                    || source.charAt(i) == ' ' || source.charAt(i) == '\t')) {
                i++;
            }
            String token = source.substring(start, i).replaceAll("\\s+", "");
            out.append(chineseNumberToArabic(token));
        }
        return out.toString();
    }

    private static boolean isNumeral(char c) {
        return "零一二三四五六七八九十百廿".indexOf(c) >= 0;
    }

    private static String chineseNumberToArabic(String token) {
        if (token == null || token.isEmpty()) {
            return token;
        }
        if (token.matches("[零一二三四五六七八九]{4}")) {
            StringBuilder digits = new StringBuilder();
            for (char c : token.toCharArray()) {
                digits.append(digit(c));
            }
            return digits.toString();
        }
        if (!token.matches("[零一二三四五六七八九十百廿]+")) {
            return token;
        }
        int value = 0;
        int current = 0;
        for (char c : token.toCharArray()) {
            if (c == '廿') {
                current = 20;
            } else if (c == '十') {
                value += (current == 0 ? 1 : current) * 10;
                current = 0;
            } else if (c == '百') {
                value += (current == 0 ? 1 : current) * 100;
                current = 0;
            } else {
                current = digit(c);
            }
        }
        return String.valueOf(value + current);
    }

    private static int digit(char c) {
        int index = "零一二三四五六七八九".indexOf(c);
        return index < 0 ? 0 : index;
    }
}
