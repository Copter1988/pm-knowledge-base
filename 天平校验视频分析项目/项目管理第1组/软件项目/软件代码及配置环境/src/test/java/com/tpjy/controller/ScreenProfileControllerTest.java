package com.tpjy.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.tpjy.entity.ScreenProfile;
import com.tpjy.mapper.ScreenProfileMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import javax.servlet.http.HttpSession;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class ScreenProfileControllerTest {

    @Autowired
    private MockMvc mvc;
    @Autowired
    private ScreenProfileMapper mapper;

    @Test
    @DisplayName("新增屏幕配置并发布新版本时保留历史")
    void createAndPublishVersion() throws Exception {
        HttpSession admin = login("admin");

        mvc.perform(post("/admin/screen-profiles/add")
                        .param("profileKey", "TEST_SCREEN_PROFILE")
                        .param("displayName", "测试屏幕")
                        .param("brand", "TEST")
                        .param("model", "TEST-1")
                        .param("preprocessMode", "INVERT")
                        .param("expectedDecimalDigits", "4")
                        .param("allowMg", "1")
                        .param("stableMode", "BOTH")
                        .param("stableSeconds", "2")
                        .session((org.springframework.mock.web.MockHttpSession) admin))
                .andExpect(status().is3xxRedirection());

        ScreenProfile v1 = mapper.selectOne(new QueryWrapper<ScreenProfile>()
                .eq("profile_key", "TEST_SCREEN_PROFILE")
                .eq("version_no", 1));
        assertNotNull(v1);
        assertEquals(1, v1.getActive());

        mvc.perform(get("/admin/screen-profiles")
                        .session((org.springframework.mock.web.MockHttpSession) admin))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("测试屏幕")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("发布新版本")));

        mvc.perform(post("/admin/screen-profiles/edit")
                        .param("id", String.valueOf(v1.getId()))
                        .param("displayName", "测试屏幕新版")
                        .param("brand", "TEST")
                        .param("model", "TEST-2")
                        .param("preprocessMode", "LIGHT")
                        .param("expectedDecimalDigits", "5")
                        .param("allowMg", "1")
                        .param("stableMode", "TEXT")
                        .param("stableSeconds", "3")
                        .session((org.springframework.mock.web.MockHttpSession) admin))
                .andExpect(status().is3xxRedirection());

        assertEquals(0, mapper.selectById(v1.getId()).getActive());
        ScreenProfile v2 = mapper.selectOne(new QueryWrapper<ScreenProfile>()
                .eq("profile_key", "TEST_SCREEN_PROFILE")
                .eq("version_no", 2));
        assertNotNull(v2);
        assertEquals("测试屏幕新版", v2.getDisplayName());
        assertEquals(1, v2.getActive());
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
