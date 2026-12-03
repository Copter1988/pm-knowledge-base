package com.tpjy.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.tpjy.entity.Balance;
import com.tpjy.entity.RecordTemplate;
import com.tpjy.entity.ScreenProfile;
import com.tpjy.entity.WeightBox;
import com.tpjy.mapper.BalanceMapper;
import com.tpjy.mapper.RecordTemplateMapper;
import com.tpjy.mapper.ScreenProfileMapper;
import com.tpjy.mapper.WeightBoxMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import javax.servlet.http.HttpSession;
import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 主数据维护集成测试（WBS 1.3.7，切片 5 的 UI 接线）。
 * 验证新增天平后列表可见。
 */
@SpringBootTest
@AutoConfigureMockMvc
class MasterDataControllerTest {

    @Autowired
    private MockMvc mvc;
    @Autowired
    private BalanceMapper balanceMapper;
    @Autowired
    private WeightBoxMapper weightBoxMapper;
    @Autowired
    private RecordTemplateMapper templateMapper;
    @Autowired
    private ScreenProfileMapper screenProfileMapper;

    @Test
    @DisplayName("新增天平后列表可见")
    void addBalance_thenListed() throws Exception {
        HttpSession admin = login("admin");

        mvc.perform(post("/admin/masterdata/add")
                        .param("balanceCode", "F100")
                        .param("dept", "测试室")
                        .param("uniqueNo", "U100")
                        .param("range1", "220g")
                        .param("range1Precision", "0.1mg")
                        .param("weightL1", "200")
                        .param("weightL2", "50")
                        .param("weightL3", "10")
                        .session((org.springframework.mock.web.MockHttpSession) admin))
                .andExpect(status().is3xxRedirection());

        mvc.perform(get("/admin/masterdata")
                        .session((org.springframework.mock.web.MockHttpSession) admin))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("F100")));
    }

    @Test
    @DisplayName("新增双量程天平：range2/range2Precision 保存")
    void addBalance_supportsDoubleRange() throws Exception {
        HttpSession admin = login("admin");

        mvc.perform(post("/admin/masterdata/add")
                        .param("balanceCode", "F101")
                        .param("dept", "测试室")
                        .param("uniqueNo", "U101")
                        .param("range1", "120g")
                        .param("range1Precision", "0.1mg")
                        .param("range2", "41g")
                        .param("range2Precision", "0.01mg")
                        .param("weightL1", "100")
                        .param("weightL2", "20")
                        .param("weightL3", "2")
                        .session((org.springframework.mock.web.MockHttpSession) admin))
                .andExpect(status().is3xxRedirection());

        Balance loaded = balanceMapper.selectOne(new QueryWrapper<Balance>().eq("balance_code", "F101"));
        assertEquals("41g", loaded.getRange2());
        assertEquals("0.01mg", loaded.getRange2Precision());
    }

    @Test
    @DisplayName("编辑天平：砝码标称值更新")
    void editBalance_updates() throws Exception {
        HttpSession admin = login("admin");
        mvc.perform(post("/admin/masterdata/add")
                        .param("balanceCode", "F102")
                        .param("dept", "测试室")
                        .param("uniqueNo", "U102")
                        .param("range1", "220g")
                        .param("range1Precision", "0.1mg")
                        .param("weightL1", "200")
                        .param("weightL2", "50")
                        .param("weightL3", "10")
                        .session((org.springframework.mock.web.MockHttpSession) admin))
                .andExpect(status().is3xxRedirection());
        Balance b = balanceMapper.selectOne(new QueryWrapper<Balance>().eq("balance_code", "F102"));

        mvc.perform(post("/admin/masterdata/edit")
                        .param("id", String.valueOf(b.getId()))
                        .param("balanceCode", "F102")
                        .param("dept", "测试室")
                        .param("uniqueNo", "U102")
                        .param("range1", "220g")
                        .param("range1Precision", "0.1mg")
                        .param("weightL1", "500")
                        .param("weightL2", "50")
                        .param("weightL3", "10")
                        .session((org.springframework.mock.web.MockHttpSession) admin))
                .andExpect(status().is3xxRedirection());

        assertEquals(0, new BigDecimal("500").compareTo(balanceMapper.selectById(b.getId()).getWeightL1()));
    }

    @Test
    @DisplayName("新增天平时可关联砝码盒并在列表显示")
    void addBalance_assignsWeightBox() throws Exception {
        HttpSession admin = login("admin");
        WeightBox box = new WeightBox();
        box.setBoxNo("FM-LT-01");
        box.setWeightL1(new BigDecimal("200"));
        box.setWeightL2(new BigDecimal("50"));
        box.setWeightL3(new BigDecimal("10"));
        box.setRemark("天平关联测试");
        weightBoxMapper.insert(box);
        ScreenProfile profile = screenProfileMapper.selectOne(
                new QueryWrapper<ScreenProfile>().eq("profile_key", "SARTORIUS_DARK_F003"));

        mvc.perform(post("/admin/masterdata/add")
                        .param("balanceCode", "F103")
                        .param("dept", "测试室")
                        .param("uniqueNo", "U103")
                        .param("range1", "220g")
                        .param("range1Precision", "0.1mg")
                        .param("weightBoxId", String.valueOf(box.getId()))
                        .param("screenProfileId", String.valueOf(profile.getId()))
                        .param("weightL1", "200")
                        .param("weightL2", "50")
                        .param("weightL3", "10")
                        .session((org.springframework.mock.web.MockHttpSession) admin))
                .andExpect(status().is3xxRedirection());

        Balance loaded = balanceMapper.selectOne(new QueryWrapper<Balance>().eq("balance_code", "F103"));
        assertEquals(box.getId(), loaded.getWeightBoxId());
        assertEquals(profile.getId(), loaded.getScreenProfileId());
        mvc.perform(get("/admin/masterdata")
                        .session((org.springframework.mock.web.MockHttpSession) admin))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("FM-LT-01")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("导入砝码重量")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("记录详情和PDF")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("要显示的信息")));
    }

    @Test
    @DisplayName("模板字段重复添加时给出友好提示且不再插入")
    void duplicateTemplateField_isRejected() throws Exception {
        HttpSession admin = login("admin");
        Long before = templateMapper.selectCount(
                new QueryWrapper<RecordTemplate>().eq("field_key", "range_text"));

        mvc.perform(get("/admin/masterdata")
                        .session((org.springframework.mock.web.MockHttpSession) admin))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("（已添加）")));

        mvc.perform(post("/admin/masterdata/template/add")
                        .param("fieldKey", "range_text")
                        .param("fieldLabel", "重复量程字段")
                        .param("sortNo", "99")
                        .session((org.springframework.mock.web.MockHttpSession) admin))
                .andExpect(status().is3xxRedirection());

        Long after = templateMapper.selectCount(
                new QueryWrapper<RecordTemplate>().eq("field_key", "range_text"));
        assertEquals(before, after);

        mvc.perform(get("/admin/masterdata")
                        .session((org.springframework.mock.web.MockHttpSession) admin))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("该字段已经存在")));
    }

    @Test
    @DisplayName("天平编号重复时停留在维护页并提示重新修改")
    void duplicateBalanceCode_showsFriendlyMessage() throws Exception {
        HttpSession admin = login("admin");

        mvc.perform(post("/admin/masterdata/add")
                        .param("balanceCode", "F001")
                        .param("dept", "测试室")
                        .param("uniqueNo", "U-NOT-USED")
                        .param("range1", "220g")
                        .param("range1Precision", "0.1mg")
                        .param("weightL1", "200")
                        .param("weightL2", "50")
                        .param("weightL3", "10")
                        .session((org.springframework.mock.web.MockHttpSession) admin))
                .andExpect(status().is3xxRedirection());

        mvc.perform(get("/admin/masterdata")
                        .session((org.springframework.mock.web.MockHttpSession) admin))
                .andExpect(status().isOk())
                .andExpect(content().string(
                        org.hamcrest.Matchers.containsString("天平编号与现有天平重复，请重新修改")));
    }

    @Test
    @DisplayName("砝码盒编号重复时给出友好提示")
    void duplicateWeightBoxNo_showsFriendlyMessage() throws Exception {
        HttpSession admin = login("admin");

        mvc.perform(post("/admin/masterdata/weightbox/add")
                        .param("boxNo", "FM2512920")
                        .param("weightL1", "200")
                        .param("weightL2", "50")
                        .param("weightL3", "10")
                        .session((org.springframework.mock.web.MockHttpSession) admin))
                .andExpect(status().is3xxRedirection());

        mvc.perform(get("/admin/masterdata")
                        .session((org.springframework.mock.web.MockHttpSession) admin))
                .andExpect(status().isOk())
                .andExpect(content().string(
                        org.hamcrest.Matchers.containsString("砝码盒编号与现有记录重复，请重新修改")));
    }

    @Test
    @DisplayName("编辑天平改成已有编号时保留原记录并提示")
    void editBalanceToDuplicateCode_showsFriendlyMessage() throws Exception {
        HttpSession admin = login("admin");
        mvc.perform(post("/admin/masterdata/add")
                        .param("balanceCode", "F104")
                        .param("dept", "测试室")
                        .param("uniqueNo", "U104")
                        .param("range1", "220g")
                        .param("range1Precision", "0.1mg")
                        .param("weightL1", "200")
                        .param("weightL2", "50")
                        .param("weightL3", "10")
                        .session((org.springframework.mock.web.MockHttpSession) admin))
                .andExpect(status().is3xxRedirection());
        Balance original = balanceMapper.selectOne(
                new QueryWrapper<Balance>().eq("balance_code", "F104"));

        mvc.perform(post("/admin/masterdata/edit")
                        .param("id", String.valueOf(original.getId()))
                        .param("balanceCode", "F001")
                        .param("dept", "测试室")
                        .param("uniqueNo", "U104")
                        .param("range1", "220g")
                        .param("range1Precision", "0.1mg")
                        .param("weightL1", "200")
                        .param("weightL2", "50")
                        .param("weightL3", "10")
                        .session((org.springframework.mock.web.MockHttpSession) admin))
                .andExpect(status().is3xxRedirection());

        assertEquals("F104", balanceMapper.selectById(original.getId()).getBalanceCode());
        mvc.perform(get("/admin/masterdata")
                        .session((org.springframework.mock.web.MockHttpSession) admin))
                .andExpect(status().isOk())
                .andExpect(content().string(
                        org.hamcrest.Matchers.containsString("天平编号与现有天平重复，请重新修改")));
    }

    private HttpSession login(String username) throws Exception {
        MvcResult login = mvc.perform(post("/login")
                        .param("username", username)
                        .param("password", "123456"))
                .andExpect(status().is3xxRedirection())
                .andReturn();
        return login.getRequest().getSession(false);
    }
}
