package com.tpjy.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.tpjy.entity.ScreenProfile;
import com.tpjy.mapper.ScreenProfileMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Date;
import java.util.List;

/** 天平屏幕型号配置与版本管理。 */
@Service
public class ScreenProfileService {

    private final ScreenProfileMapper mapper;

    public ScreenProfileService(ScreenProfileMapper mapper) {
        this.mapper = mapper;
    }

    public List<ScreenProfile> listActive() {
        return mapper.selectList(new QueryWrapper<ScreenProfile>()
                .eq("active", 1)
                .orderByAsc("brand")
                .orderByAsc("display_name"));
    }

    public List<ScreenProfile> listAll() {
        return mapper.selectList(new QueryWrapper<ScreenProfile>()
                .orderByAsc("profile_key")
                .orderByDesc("version_no"));
    }

    public ScreenProfile get(Long id) {
        return mapper.selectById(id);
    }

    public ScreenProfile create(ScreenProfile profile) {
        ScreenProfile existing = mapper.selectOne(new QueryWrapper<ScreenProfile>()
                .eq("profile_key", profile.getProfileKey())
                .orderByDesc("version_no")
                .last("limit 1"));
        if (existing != null) {
            throw new IllegalArgumentException("屏幕配置标识已存在：" + profile.getProfileKey());
        }
        profile.setVersionNo(1);
        profile.setActive(1);
        profile.setEffectiveFrom(new Date());
        profile.setCreatedAt(new Date());
        mapper.insert(profile);
        return profile;
    }

    /**
     * 编辑不覆盖旧版本：关闭当前版本，再插入新的版本记录。
     */
    @Transactional
    public ScreenProfile publishVersion(Long baseId, ScreenProfile changes) {
        ScreenProfile base = mapper.selectById(baseId);
        if (base == null) {
            throw new IllegalArgumentException("屏幕配置不存在");
        }
        ScreenProfile active = mapper.selectOne(new QueryWrapper<ScreenProfile>()
                .eq("profile_key", base.getProfileKey())
                .eq("active", 1)
                .orderByDesc("version_no")
                .last("limit 1"));
        if (active == null) {
            active = base;
        }
        Date now = new Date();
        active.setActive(0);
        active.setEffectiveTo(now);
        mapper.updateById(active);

        ScreenProfile next = new ScreenProfile();
        next.setProfileKey(active.getProfileKey());
        next.setVersionNo(active.getVersionNo() == null ? 2 : active.getVersionNo() + 1);
        next.setDisplayName(changes.getDisplayName());
        next.setBrand(changes.getBrand());
        next.setModel(changes.getModel());
        next.setRoiX(changes.getRoiX());
        next.setRoiY(changes.getRoiY());
        next.setRoiWidth(changes.getRoiWidth());
        next.setRoiHeight(changes.getRoiHeight());
        next.setPreprocessMode(changes.getPreprocessMode());
        next.setExpectedDecimalDigits(changes.getExpectedDecimalDigits());
        next.setAllowMg(changes.getAllowMg());
        next.setStableMode(changes.getStableMode());
        next.setStableSeconds(changes.getStableSeconds());
        next.setRemark(changes.getRemark());
        next.setActive(1);
        next.setEffectiveFrom(now);
        next.setCreatedAt(now);
        mapper.insert(next);
        return next;
    }
}
