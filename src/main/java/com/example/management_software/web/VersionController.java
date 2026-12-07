package com.example.management_software.web;

import com.example.management_software.service.VersionService;
import com.example.management_software.service.VersionService.VersionsPage;
import com.example.management_software.web.form.Forms.VersionForm;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.IOException;

@Controller
public class VersionController {

    private final VersionService versions;

    public VersionController(VersionService versions) {
        this.versions = versions;
    }

    @GetMapping("/projects/{id}/versions")
    public String list(@PathVariable Long id, Model model) {
        VersionsPage page = versions.page(id);
        model.addAttribute("page", page);
        model.addAttribute("project", page.project());
        return "versions";
    }

    @PostMapping("/projects/{id}/versions")
    public String register(@PathVariable Long id, @Valid @ModelAttribute VersionForm form, BindingResult result,
                           @RequestParam(value = "build", required = false) MultipartFile build,
                           RedirectAttributes ra) throws IOException {
        if (result.hasErrors()) {
            ra.addFlashAttribute("error", Flash.firstError(result));
        } else if (build == null || build.isEmpty()) {
            ra.addFlashAttribute("error", "Версія реєструється разом із білдом: оберіть файл");
        } else {
            versions.register(id, form.toNewVersion(), build.getOriginalFilename(), build.getSize(), build.getInputStream());
            ra.addFlashAttribute("success", "Версію " + form.versionNumber() + " зареєстровано");
        }
        return "redirect:/projects/" + id + "/versions";
    }
}
