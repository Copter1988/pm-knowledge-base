package com.tpjy.controller;

import com.tpjy.entity.ScreenProfile;
import com.tpjy.service.ScreenProfileService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import javax.annotation.Resource;
import java.math.BigDecimal;

/** 天平屏幕型号配置与版本历史。 */
@Controller
@RequestMapping("/admin/screen-profiles")
public class ScreenProfileController {

    @Resource
    private ScreenProfileService service;

    @GetMapping("")
    public String list(Model model) {
        model.addAttribute("activeProfiles", service.listActive());
        model.addAttribute("allProfiles", service.listAll());
        return "admin/screen-profiles";
    }

    @GetMapping("/new")
    public String createForm(Model model) {
        ScreenProfile profile = new ScreenProfile();
        profile.setPreprocessMode("GENERIC");
        profile.setAllowMg(1);
        profile.setStableMode("AUTO");
        profile.setStableSeconds(2);
        model.addAttribute("profile", profile);
        model.addAttribute("editing", false);
        return "admin/screen-profile-form";
    }

    @GetMapping("/edit")
    public String editForm(@RequestParam("id") Long id, Model model) {
        ScreenProfile profile = service.get(id);
        if (profile == null) {
            return "redirect:/admin/screen-profiles";
        }
        model.addAttribute("profile", profile);
        model.addAttribute("editing", true);
        return "admin/screen-profile-form";
    }

    @PostMapping("/add")
    public String add(@RequestParam("profileKey") String profileKey,
                      @RequestParam("displayName") String displayName,
                      @RequestParam(value = "brand", required = false) String brand,
                      @RequestParam(value = "model", required = false) String modelName,
                      @RequestParam(value = "roiX", required = false) BigDecimal roiX,
                      @RequestParam(value = "roiY", required = false) BigDecimal roiY,
                      @RequestParam(value = "roiWidth", required = false) BigDecimal roiWidth,
                      @RequestParam(value = "roiHeight", required = false) BigDecimal roiHeight,
                      @RequestParam(value = "preprocessMode", required = false) String preprocessMode,
                      @RequestParam(value = "expectedDecimalDigits", required = false) Integer decimalDigits,
                      @RequestParam(value = "allowMg", required = false, defaultValue = "1") Integer allowMg,
                      @RequestParam(value = "stableMode", required = false) String stableMode,
                      @RequestParam(value = "stableSeconds", required = false) Integer stableSeconds,
                      @RequestParam(value = "remark", required = false) String remark,
                      RedirectAttributes redirectAttributes) {
        ScreenProfile profile = build(displayName, brand, modelName, roiX, roiY, roiWidth, roiHeight,
                preprocessMode, decimalDigits, allowMg, stableMode, stableSeconds, remark);
        profile.setProfileKey(profileKey.trim());
        try {
            service.create(profile);
            redirectAttributes.addFlashAttribute("message", "屏幕配置已创建");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin/screen-profiles";
    }

    @PostMapping("/edit")
    public String publish(@RequestParam("id") Long id,
                          @RequestParam("displayName") String displayName,
                          @RequestParam(value = "brand", required = false) String brand,
                          @RequestParam(value = "model", required = false) String modelName,
                          @RequestParam(value = "roiX", required = false) BigDecimal roiX,
                          @RequestParam(value = "roiY", required = false) BigDecimal roiY,
                          @RequestParam(value = "roiWidth", required = false) BigDecimal roiWidth,
                          @RequestParam(value = "roiHeight", required = false) BigDecimal roiHeight,
                          @RequestParam(value = "preprocessMode", required = false) String preprocessMode,
                          @RequestParam(value = "expectedDecimalDigits", required = false) Integer decimalDigits,
                          @RequestParam(value = "allowMg", required = false, defaultValue = "1") Integer allowMg,
                          @RequestParam(value = "stableMode", required = false) String stableMode,
                          @RequestParam(value = "stableSeconds", required = false) Integer stableSeconds,
                          @RequestParam(value = "remark", required = false) String remark,
                          RedirectAttributes redirectAttributes) {
        ScreenProfile changes = build(displayName, brand, modelName, roiX, roiY, roiWidth, roiHeight,
                preprocessMode, decimalDigits, allowMg, stableMode, stableSeconds, remark);
        try {
            ScreenProfile published = service.publishVersion(id, changes);
            redirectAttributes.addFlashAttribute("message",
                    "已发布新版本 V" + published.getVersionNo());
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin/screen-profiles";
    }

    private ScreenProfile build(String displayName, String brand, String modelName,
                                BigDecimal roiX, BigDecimal roiY, BigDecimal roiWidth,
                                BigDecimal roiHeight, String preprocessMode,
                                Integer decimalDigits, Integer allowMg, String stableMode,
                                Integer stableSeconds, String remark) {
        ScreenProfile profile = new ScreenProfile();
        profile.setDisplayName(displayName);
        profile.setBrand(brand);
        profile.setModel(modelName);
        profile.setRoiX(roiX);
        profile.setRoiY(roiY);
        profile.setRoiWidth(roiWidth);
        profile.setRoiHeight(roiHeight);
        profile.setPreprocessMode(blankDefault(preprocessMode, "GENERIC"));
        profile.setExpectedDecimalDigits(decimalDigits);
        profile.setAllowMg(allowMg == null ? 1 : allowMg);
        profile.setStableMode(blankDefault(stableMode, "AUTO"));
        profile.setStableSeconds(stableSeconds == null ? 2 : stableSeconds);
        profile.setRemark(remark);
        return profile;
    }

    private String blankDefault(String value, String fallback) {
        return value == null || value.trim().isEmpty() ? fallback : value.trim();
    }
}
