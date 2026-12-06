package com.tpjy.config;

import com.tpjy.common.Constants;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.tpjy.entity.Balance;
import com.tpjy.entity.RecordTemplate;
import com.tpjy.entity.ScreenProfile;
import com.tpjy.entity.SysUser;
import com.tpjy.entity.WeightBox;
import com.tpjy.mapper.BalanceMapper;
import com.tpjy.mapper.RecordTemplateMapper;
import com.tpjy.mapper.ScreenProfileMapper;
import com.tpjy.mapper.SysUserMapper;
import com.tpjy.mapper.WeightBoxMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 演示数据初始化（幂等：仅当表为空时插入）。
 * 用户密码由 Java 用 BCrypt 现算，避免在 SQL 里写死哈希。
 */
@Slf4j
@Component
public class DataInitializer implements CommandLineRunner {

    @Resource
    private SysUserMapper userMapper;
    @Resource
    private WeightBoxMapper weightBoxMapper;
    @Resource
    private BalanceMapper balanceMapper;
    @Resource
    private RecordTemplateMapper templateMapper;
    @Resource
    private ScreenProfileMapper screenProfileMapper;
    @Resource
    private PasswordEncoder passwordEncoder;
    @Resource
    private JdbcTemplate jdbcTemplate;

    @Override
    public void run(String... args) {
        ensureUserCardCodeColumn();
        ensureWeightBoxWeightColumns();
        ensureBalanceScreenProfileColumn();
        ensureCalibrationRecordColumns();
        backfillUserCardCodes();
        seedUsers();
        seedMasterData();
        backfillWeightBoxWeights();
        seedRecordTemplates();
        seedScreenProfiles();
    }

    /** 兼容已存在的旧库：CREATE TABLE IF NOT EXISTS 不会补充新列。 */
    private void ensureUserCardCodeColumn() {
        try {
            jdbcTemplate.execute("SELECT card_code FROM sys_user WHERE 1 = 0");
        } catch (DataAccessException e) {
            jdbcTemplate.execute("ALTER TABLE sys_user ADD COLUMN card_code VARCHAR(20) NULL");
            log.info("已为 sys_user 增加 card_code 列");
        }
    }

    private void ensureWeightBoxWeightColumns() {
        ensureDecimalColumn("weight_box", "weight_l1");
        ensureDecimalColumn("weight_box", "weight_l2");
        ensureDecimalColumn("weight_box", "weight_l3");
    }

    private void ensureBalanceScreenProfileColumn() {
        ensureBigintColumn("balance", "screen_profile_id");
    }

    private void ensureCalibrationRecordColumns() {
        ensureBigintColumn("calibration_record", "screen_profile_id");
        ensureVarcharColumn("calibration_record", "screen_profile_key", 50);
        ensureVarcharColumn("calibration_record", "screen_profile_name", 100);
        ensureIntColumn("calibration_record", "screen_profile_version");
        ensureIntColumn("calibration_record", "screen_profile_fallback");
        ensureDateTimeColumn("calibration_record", "recording_time");
        ensureVarcharColumn("calibration_record", "recording_time_source", 50);
        ensureVarcharColumn("calibration_record", "recording_time_raw_text", 1000);
        ensureDateTimeColumn("calibration_record", "recording_time_original");
    }

    private void ensureBigintColumn(String table, String column) {
        try {
            jdbcTemplate.execute("SELECT " + column + " FROM " + table + " WHERE 1 = 0");
        } catch (DataAccessException e) {
            jdbcTemplate.execute("ALTER TABLE " + table + " ADD COLUMN " + column + " BIGINT NULL");
            log.info("已为 {} 增加 {} 列", table, column);
        }
    }

    private void ensureVarcharColumn(String table, String column, int length) {
        try {
            jdbcTemplate.execute("SELECT " + column + " FROM " + table + " WHERE 1 = 0");
        } catch (DataAccessException e) {
            jdbcTemplate.execute("ALTER TABLE " + table + " ADD COLUMN " + column
                    + " VARCHAR(" + length + ") NULL");
            log.info("已为 {} 增加 {} 列", table, column);
        }
    }

    private void ensureIntColumn(String table, String column) {
        try {
            jdbcTemplate.execute("SELECT " + column + " FROM " + table + " WHERE 1 = 0");
        } catch (DataAccessException e) {
            jdbcTemplate.execute("ALTER TABLE " + table + " ADD COLUMN " + column + " INT NULL");
            log.info("已为 {} 增加 {} 列", table, column);
        }
    }

    private void ensureDateTimeColumn(String table, String column) {
        try {
            jdbcTemplate.execute("SELECT " + column + " FROM " + table + " WHERE 1 = 0");
        } catch (DataAccessException e) {
            jdbcTemplate.execute("ALTER TABLE " + table + " ADD COLUMN " + column + " DATETIME NULL");
            log.info("已为 {} 增加 {} 列", table, column);
        }
    }

    private void ensureDecimalColumn(String table, String column) {
        try {
            jdbcTemplate.execute("SELECT " + column + " FROM " + table + " WHERE 1 = 0");
        } catch (DataAccessException e) {
            jdbcTemplate.execute("ALTER TABLE " + table + " ADD COLUMN " + column
                    + " DECIMAL(12,4) NULL");
            log.info("已为 {} 增加 {} 列", table, column);
        }
    }

    private void backfillUserCardCodes() {
        updateCardCode("liyi", "JY001");
        updateCardCode("lier", "JY002");
        updateCardCode("qiyi", "JY003");
    }

    private void updateCardCode(String username, String cardCode) {
        jdbcTemplate.update("UPDATE sys_user SET card_code = ? "
                        + "WHERE username = ? AND (card_code IS NULL OR TRIM(card_code) = '')",
                cardCode, username);
    }

    private void seedUsers() {
        if (userMapper.selectCount(null) > 0) {
            return;
        }
        userMapper.insert(buildUser("admin", "管理员", null, Constants.Role.ADMIN));
        userMapper.insert(buildUser("liyi", "李一", "JY001", Constants.Role.CHECKER));
        userMapper.insert(buildUser("lier", "李二", "JY002", Constants.Role.CHECKER));
        userMapper.insert(buildUser("qiyi", "齐一", "JY003", Constants.Role.REVIEWER));
        log.info("已初始化演示账号（密码均为 123456）：admin / liyi / lier / qiyi");
    }

    private SysUser buildUser(String username, String realName, String cardCode, String role) {
        SysUser u = new SysUser();
        u.setUsername(username);
        u.setPassword(passwordEncoder.encode("123456"));
        u.setRealName(realName);
        u.setCardCode(cardCode);
        u.setRole(role);
        u.setEnabled(1);
        return u;
    }

    private void seedMasterData() {
        if (weightBoxMapper.selectCount(null) == 0) {
            WeightBox b1 = new WeightBox();
            b1.setBoxNo("FM2512920");
            b1.setWeightL1(new BigDecimal("200"));
            b1.setWeightL2(new BigDecimal("50"));
            b1.setWeightL3(new BigDecimal("10"));
            weightBoxMapper.insert(b1);
            WeightBox b2 = new WeightBox();
            b2.setBoxNo("FM2512921");
            b2.setWeightL1(new BigDecimal("100"));
            b2.setWeightL2(new BigDecimal("20"));
            b2.setWeightL3(new BigDecimal("2"));
            weightBoxMapper.insert(b2);
        }
        if (balanceMapper.selectCount(null) == 0) {
            // 赛多利斯浅色 LCD：120g / 41g（0.1mg / 0.01mg）：100g、20g、2g
            Balance f1 = new Balance();
            f1.setBalanceCode("F001");
            f1.setDept("化学室");
            f1.setUniqueNo("SJS2605002");
            f1.setRangeCount(2);
            f1.setRange1("120g");
            f1.setRange1Precision("0.1mg");
            f1.setRange2("41g");
            f1.setRange2Precision("0.01mg");
            f1.setInternalCalib("自动触发");
            f1.setCheckFreq("每天");
            f1.setWeightBoxId(2L);
            f1.setWeightL1(new BigDecimal("100"));
            f1.setWeightL2(new BigDecimal("20"));
            f1.setWeightL3(new BigDecimal("2"));
            balanceMapper.insert(f1);
            // 梅特勒彩色触摸屏：220g / 0.1mg：200g、50g、10g
            Balance f2 = new Balance();
            f2.setBalanceCode("F002");
            f2.setDept("化学室");
            f2.setUniqueNo("DZTP170911C");
            f2.setRangeCount(1);
            f2.setRange1("220g");
            f2.setRange1Precision("0.1mg");
            f2.setInternalCalib("手动触发");
            f2.setCheckFreq("每天");
            f2.setWeightBoxId(1L);
            f2.setWeightL1(new BigDecimal("200"));
            f2.setWeightL2(new BigDecimal("50"));
            f2.setWeightL3(new BigDecimal("10"));
            balanceMapper.insert(f2);
        }
        restoreDemoBalanceSeeds();
        ensureMissingDemoBalance(1L, "F001", "SJS2605002", 2,
                "120g", "0.1mg", "41g", "0.01mg", "自动触发", 2L, 4L,
                "100", "20", "2", "2026-10-19 20:05:47");
        ensureMissingDemoBalance(2L, "F002", "DZTP170911C", 1,
                "220g", "0.1mg", null, null, "手动触发", 1L, 5L,
                "200", "50", "10", "2026-10-19 20:05:47");
        ensureMissingDemoBalance(4L, "F003", "DZTP131209A", 1,
                "220g", "0.1mg", null, null, "手动触发", 1L, 3L,
                "200", "50", "10", "2026-11-26 22:28:09");
        log.info("已初始化天平主数据：F001、F002、F003");
    }

    private void backfillWeightBoxWeights() {
        jdbcTemplate.update("UPDATE weight_box SET weight_l1 = ?, weight_l2 = ?, weight_l3 = ? "
                        + "WHERE box_no = ? AND (weight_l1 IS NULL OR weight_l2 IS NULL OR weight_l3 IS NULL)",
                new BigDecimal("200"), new BigDecimal("50"), new BigDecimal("10"), "FM2512920");
        jdbcTemplate.update("UPDATE weight_box SET weight_l1 = ?, weight_l2 = ?, weight_l3 = ? "
                        + "WHERE box_no = ? AND (weight_l1 IS NULL OR weight_l2 IS NULL OR weight_l3 IS NULL)",
                new BigDecimal("100"), new BigDecimal("20"), new BigDecimal("2"), "FM2512921");
    }

    private void seedRecordTemplates() {
        ensureTemplate("weight_box_no", "砝码盒编号", 10);
        ensureTemplate("range_text", "天平量程与精度", 20);
        ensureTemplate("checker_name", "检验人员", 30);
        ensureTemplate("remark", "校验备注", 40);
    }

    private void ensureTemplate(String fieldKey, String fieldLabel, int sortNo) {
        Long count = templateMapper.selectCount(
                new QueryWrapper<RecordTemplate>().eq("field_key", fieldKey));
        if (count != null && count > 0) {
            return;
        }
        RecordTemplate template = new RecordTemplate();
        template.setFieldKey(fieldKey);
        template.setFieldLabel(fieldLabel);
        template.setVisible(1);
        template.setRequired(0);
        template.setSortNo(sortNo);
        templateMapper.insert(template);
    }

    private void seedScreenProfiles() {
        normalizeLegacyProfileKeys();

        Long lightId = ensureScreenProfile("SARTORIUS_LIGHT_F001", "赛多利斯浅色 LCD",
                "SARTORIUS", "LCD_LIGHT", "LIGHT", 4);
        Long mettlerId = ensureScreenProfile("METTLER_COLOR_F002", "梅特勒彩色触摸屏",
                "METTLER", "COLOR_TOUCH", "COLOR", 1);
        Long darkId = ensureScreenProfile("SARTORIUS_DARK_F003", "赛多利斯深色 LCD",
                "SARTORIUS", "LCD_DARK", "INVERT", 4);
        ensureDarkScreenRoiIfEmpty();
        ensureMettlerScreenRoiIfEmpty();

        bindScreenProfile("F001", lightId);
        bindScreenProfile("F002", mettlerId);
        bindScreenProfile("F003", darkId);
    }

    /**
     * F003 深色屏的数字带有完整上下段，默认区域会切掉顶部。
     * 仅在管理员尚未填写 ROI 时写入样片实测区域，后续手工配置不会覆盖。
     */
    private void ensureDarkScreenRoiIfEmpty() {
        jdbcTemplate.update("UPDATE screen_profile "
                        + "SET roi_x = ?, roi_y = ?, roi_width = ?, roi_height = ? "
                        + "WHERE profile_key = ? AND roi_x IS NULL AND roi_y IS NULL "
                        + "AND roi_width IS NULL AND roi_height IS NULL",
                new BigDecimal("18"), new BigDecimal("64.8"),
                new BigDecimal("62"), new BigDecimal("7.5"),
                "SARTORIUS_DARK_F003");
    }

    private void ensureMettlerScreenRoiIfEmpty() {
        jdbcTemplate.update("UPDATE screen_profile "
                        + "SET roi_x = ?, roi_y = ?, roi_width = ?, roi_height = ? "
                        + "WHERE profile_key = ? AND roi_x IS NULL AND roi_y IS NULL "
                        + "AND roi_width IS NULL AND roi_height IS NULL",
                new BigDecimal("27"), new BigDecimal("62"),
                new BigDecimal("68"), new BigDecimal("11"),
                "METTLER_COLOR_F002");
    }

    /**
     * 旧种子把 F001/F002 的屏幕型号写反了，且显示名有错别字。
     * 已有旧 key 时优先原地改名（保留管理员调整过的 ROI 等参数），新 key 已存在则只停用旧记录。
     */
    private void normalizeLegacyProfileKeys() {
        renameSeedProfile("SARTORIUS_LIGHT_F002", "SARTORIUS_LIGHT_F001", "赛多利斯浅色 LCD");
        renameSeedProfile("METTLER_COLOR_F001", "METTLER_COLOR_F002", "梅特勒彩色触摸屏");
        jdbcTemplate.update("UPDATE screen_profile SET display_name = ?, expected_decimal_digits = ? "
                        + "WHERE profile_key = ? AND remark LIKE '系统初始化配置%'",
                "梅特勒彩色触摸屏", 1, "METTLER_COLOR_F002");
        jdbcTemplate.update("UPDATE screen_profile SET display_name = ?, expected_decimal_digits = ? "
                        + "WHERE profile_key = ? AND remark LIKE '系统初始化配置%'",
                "赛多利斯浅色 LCD", 4, "SARTORIUS_LIGHT_F001");
        jdbcTemplate.update("UPDATE screen_profile SET display_name = ? "
                        + "WHERE profile_key = ? AND remark LIKE '系统初始化配置%'",
                "赛多利斯深色 LCD", "SARTORIUS_DARK_F003");
    }

    private void renameSeedProfile(String oldKey, String newKey, String displayName) {
        Integer oldCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM screen_profile WHERE profile_key = ?", Integer.class, oldKey);
        if (oldCount == null || oldCount == 0) {
            return;
        }
        Integer newCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM screen_profile WHERE profile_key = ?", Integer.class, newKey);
        if (newCount == null || newCount == 0) {
            jdbcTemplate.update("UPDATE screen_profile SET profile_key = ?, display_name = ? WHERE profile_key = ?",
                    newKey, displayName, oldKey);
        } else {
            jdbcTemplate.update("UPDATE screen_profile SET active = 0, effective_to = CURRENT_TIMESTAMP "
                    + "WHERE profile_key = ? AND active = 1", oldKey);
        }
    }

    private Long ensureScreenProfile(String key, String displayName, String brand,
                                     String model, String preprocess, int decimalDigits) {
        ScreenProfile active = screenProfileMapper.selectOne(
                new QueryWrapper<ScreenProfile>()
                        .eq("profile_key", key)
                        .eq("active", 1)
                        .orderByDesc("version_no")
                        .last("limit 1"));
        if (active != null) {
            if (active.getEffectiveTo() != null) {
                jdbcTemplate.update("UPDATE screen_profile SET effective_to = NULL WHERE id = ?",
                        active.getId());
            }
            return active.getId();
        }

        // 旧库可能保留了该配置的停用版本。直接插入 version=1 会撞唯一键；
        // 复用最新历史版本重新启用，既保持幂等，也保留原版本记录。
        ScreenProfile previous = screenProfileMapper.selectOne(
                new QueryWrapper<ScreenProfile>()
                        .eq("profile_key", key)
                        .orderByDesc("version_no")
                        .last("limit 1"));
        if (previous != null) {
            previous.setDisplayName(displayName);
            previous.setBrand(brand);
            previous.setModel(model);
            previous.setPreprocessMode(preprocess);
            previous.setExpectedDecimalDigits(decimalDigits);
            previous.setActive(1);
            previous.setEffectiveFrom(new Date());
            previous.setEffectiveTo(null);
            screenProfileMapper.updateById(previous);
            // MyBatis-Plus 默认忽略 null 更新，显式清空旧版本的失效时间。
            jdbcTemplate.update("UPDATE screen_profile SET effective_to = NULL WHERE id = ?",
                    previous.getId());
            return previous.getId();
        }
        ScreenProfile profile = new ScreenProfile();
        profile.setProfileKey(key);
        profile.setVersionNo(1);
        profile.setDisplayName(displayName);
        profile.setBrand(brand);
        profile.setModel(model);
        profile.setPreprocessMode(preprocess);
        profile.setExpectedDecimalDigits(decimalDigits);
        profile.setAllowMg(1);
        profile.setStableMode("AUTO");
        profile.setStableSeconds(2);
        profile.setActive(1);
        profile.setEffectiveFrom(new Date());
        profile.setCreatedAt(new Date());
        profile.setRemark("系统初始化配置，可根据样片调整 ROI 和预处理参数");
        screenProfileMapper.insert(profile);
        return profile.getId();
    }

    private void bindScreenProfile(String balanceCode, Long screenProfileId) {
        if (screenProfileId == null) {
            return;
        }
        jdbcTemplate.update("UPDATE balance SET screen_profile_id = ? "
                        + "WHERE balance_code = ? AND (screen_profile_id IS NULL "
                        + "OR screen_profile_id IN (SELECT id FROM screen_profile WHERE profile_key IN (?, ?, ?, ?, ?)))",
                screenProfileId, balanceCode,
                "METTLER_COLOR_F001", "SARTORIUS_LIGHT_F002",
                "SARTORIUS_LIGHT_F001", "METTLER_COLOR_F002", "SARTORIUS_DARK_F003");
    }

    /**
     * 按设备唯一号规范化三台演示天平的编号、量程、砝码盒和精度。
     * 仅处理 SJS2605002 / DZTP170911C / DZTP131209A，不触碰管理员维护的其它设备。
     *
     * <p>实拍视频：F001 = 赛多利斯浅色屏 120g/41g（100/20/2g）；
     * F002 = 梅特勒彩色屏 220g（200/50/10g）。
     */
    private void restoreDemoBalanceSeeds() {
        // 先临时腾空编号，避免管理员误改后 F001/F002 与唯一约束冲突。
        jdbcTemplate.update("UPDATE balance SET balance_code = CONCAT('__RST_', id) "
                + "WHERE unique_no IN ('SJS2605002', 'DZTP170911C', 'DZTP131209A')");
        jdbcTemplate.update("UPDATE balance SET balance_code = 'F001' WHERE unique_no = 'SJS2605002'");
        jdbcTemplate.update("UPDATE balance SET balance_code = 'F002' WHERE unique_no = 'DZTP170911C'");
        jdbcTemplate.update("UPDATE balance SET balance_code = 'F003' WHERE unique_no = 'DZTP131209A'");

        jdbcTemplate.update("UPDATE balance SET range_count = 2, "
                        + "range1 = ?, range1_precision = ?, range2 = ?, range2_precision = ?, "
                        + "internal_calib = ?, check_freq = ?, weight_box_id = 2, "
                        + "weight_l1 = ?, weight_l2 = ?, weight_l3 = ? "
                        + "WHERE unique_no = ?",
                "120g", "0.1mg", "41g", "0.01mg", "自动触发", "每天",
                new BigDecimal("100"), new BigDecimal("20"), new BigDecimal("2"),
                "SJS2605002");
        jdbcTemplate.update("UPDATE balance SET range_count = 1, "
                        + "range1 = ?, range1_precision = ?, range2 = NULL, range2_precision = NULL, "
                        + "internal_calib = ?, check_freq = ?, weight_box_id = 1, "
                        + "weight_l1 = ?, weight_l2 = ?, weight_l3 = ? "
                        + "WHERE unique_no = ?",
                "220g", "0.1mg", "手动触发", "每天",
                new BigDecimal("200"), new BigDecimal("50"), new BigDecimal("10"),
                "DZTP170911C");
    }

    /**
     * 演示主数据被误删时按原主键恢复，保证历史 calibration_record.balance_id 能重新关联。
     * 若主键或编号已被其他设备占用，则只记录警告，不冒险覆盖用户数据。
     */
    private void ensureMissingDemoBalance(Long id, String code, String uniqueNo, int rangeCount,
                                          String range1, String range1Precision,
                                          String range2, String range2Precision,
                                          String internalCalib, Long weightBoxId, Long screenProfileId,
                                          String weightL1, String weightL2, String weightL3,
                                          String createdAt) {
        Long byUnique = balanceMapper.selectCount(
                new QueryWrapper<Balance>().eq("unique_no", uniqueNo));
        if (byUnique != null && byUnique > 0) {
            return;
        }
        Long byCode = balanceMapper.selectCount(
                new QueryWrapper<Balance>().eq("balance_code", code));
        if ((byCode != null && byCode > 0) || balanceMapper.selectById(id) != null) {
            log.warn("演示天平 {} 缺失，但原编号或主键已被占用，跳过自动恢复", code);
            return;
        }
        jdbcTemplate.update("INSERT INTO balance "
                        + "(id, balance_code, dept, unique_no, range_count, range1, range1_precision, "
                        + "range2, range2_precision, internal_calib, check_freq, weight_box_id, "
                        + "screen_profile_id, weight_l1, weight_l2, weight_l3, created_at) "
                        + "VALUES (?, ?, '化学室', ?, ?, ?, ?, ?, ?, ?, '每天', ?, ?, ?, ?, ?, ?)",
                id, code, uniqueNo, rangeCount, range1, range1Precision,
                range2, range2Precision, internalCalib, weightBoxId, screenProfileId,
                new BigDecimal(weightL1), new BigDecimal(weightL2), new BigDecimal(weightL3),
                createdAt);
        log.info("已恢复误删的演示天平 {}（id={}）", code, id);
    }
}
