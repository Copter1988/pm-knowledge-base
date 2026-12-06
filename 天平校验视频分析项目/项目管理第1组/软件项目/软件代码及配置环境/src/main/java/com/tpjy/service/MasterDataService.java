package com.tpjy.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.tpjy.entity.Balance;
import com.tpjy.entity.RecordTemplate;
import com.tpjy.entity.WeightBox;
import com.tpjy.mapper.BalanceMapper;
import com.tpjy.mapper.RecordTemplateMapper;
import com.tpjy.mapper.WeightBoxMapper;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 天平 / 砝码 / 记录模板维护（WBS 1.3.7，成员乙）。
 * 天平、砝码盒、记录呈现模板三类主数据 CRUD。
 */
@Service
public class MasterDataService {

    private final BalanceMapper balanceMapper;
    private final WeightBoxMapper weightBoxMapper;
    private final RecordTemplateMapper templateMapper;

    public MasterDataService(BalanceMapper balanceMapper, WeightBoxMapper weightBoxMapper,
                             RecordTemplateMapper templateMapper) {
        this.balanceMapper = balanceMapper;
        this.weightBoxMapper = weightBoxMapper;
        this.templateMapper = templateMapper;
    }

    public Balance createBalance(Balance balance) {
        checkBalanceUnique(balance, null);
        balanceMapper.insert(balance);
        return balance;
    }

    public Balance updateBalance(Balance balance) {
        checkBalanceUnique(balance, balance.getId());
        balanceMapper.updateById(balance);
        return balance;
    }

    public void deleteBalance(Long id) {
        balanceMapper.deleteById(id);
    }

    public Balance getBalance(Long id) {
        return balanceMapper.selectById(id);
    }

    public List<Balance> listBalances() {
        return balanceMapper.selectList(null);
    }

    public WeightBox createWeightBox(WeightBox box) {
        checkWeightBoxUnique(box, null);
        weightBoxMapper.insert(box);
        return box;
    }

    public WeightBox updateWeightBox(WeightBox box) {
        checkWeightBoxUnique(box, box.getId());
        weightBoxMapper.updateById(box);
        return box;
    }

    public WeightBox getWeightBox(Long id) {
        return weightBoxMapper.selectById(id);
    }

    public void deleteWeightBox(Long id) {
        Long used = balanceMapper.selectCount(
                new QueryWrapper<Balance>().eq("weight_box_id", id));
        if (used != null && used > 0) {
            throw new IllegalStateException("该砝码盒已被 " + used + " 台天平使用，请先解除关联");
        }
        weightBoxMapper.deleteById(id);
    }

    public long countBalancesUsingWeightBox(Long id) {
        Long count = balanceMapper.selectCount(
                new QueryWrapper<Balance>().eq("weight_box_id", id));
        return count == null ? 0 : count;
    }

    public List<WeightBox> listWeightBoxes() {
        return weightBoxMapper.selectList(null);
    }

    private void checkBalanceUnique(Balance balance, Long excludeId) {
        String code = balance.getBalanceCode() == null ? null : balance.getBalanceCode().trim();
        String uniqueNo = balance.getUniqueNo() == null ? null : balance.getUniqueNo().trim();
        if (code == null || code.isEmpty()) {
            throw new IllegalArgumentException("天平编号不能为空");
        }
        if (uniqueNo == null || uniqueNo.isEmpty()) {
            throw new IllegalArgumentException("设备唯一号不能为空");
        }
        balance.setBalanceCode(code);
        balance.setUniqueNo(uniqueNo);
        Balance sameCode = balanceMapper.selectOne(
                new QueryWrapper<Balance>().eq("balance_code", code).last("limit 1"));
        if (sameCode != null && (excludeId == null || !excludeId.equals(sameCode.getId()))) {
            throw new IllegalArgumentException("天平编号与现有天平重复，请重新修改");
        }
        Balance sameUniqueNo = balanceMapper.selectOne(
                new QueryWrapper<Balance>().eq("unique_no", uniqueNo).last("limit 1"));
        if (sameUniqueNo != null && (excludeId == null || !excludeId.equals(sameUniqueNo.getId()))) {
            throw new IllegalArgumentException("设备唯一号与现有天平重复，请重新修改");
        }
    }

    private void checkWeightBoxUnique(WeightBox box, Long excludeId) {
        String boxNo = box.getBoxNo() == null ? null : box.getBoxNo().trim();
        if (boxNo == null || boxNo.isEmpty()) {
            throw new IllegalArgumentException("砝码盒编号不能为空");
        }
        box.setBoxNo(boxNo);
        WeightBox same = weightBoxMapper.selectOne(
                new QueryWrapper<WeightBox>().eq("box_no", boxNo).last("limit 1"));
        if (same != null && (excludeId == null || !excludeId.equals(same.getId()))) {
            throw new IllegalArgumentException("砝码盒编号与现有记录重复，请重新修改");
        }
    }

    public RecordTemplate createTemplate(RecordTemplate template) {
        templateMapper.insert(template);
        return template;
    }

    public RecordTemplate updateTemplate(RecordTemplate template) {
        templateMapper.updateById(template);
        return template;
    }

    public void deleteTemplate(Long id) {
        templateMapper.deleteById(id);
    }

    public RecordTemplate getTemplate(Long id) {
        return templateMapper.selectById(id);
    }

    public RecordTemplate findTemplateByKey(String fieldKey) {
        return templateMapper.selectOne(
                new QueryWrapper<RecordTemplate>().eq("field_key", fieldKey));
    }

    public List<RecordTemplate> listTemplates() {
        return templateMapper.selectList(null);
    }
}
