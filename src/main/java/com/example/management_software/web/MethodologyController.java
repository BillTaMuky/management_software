package com.example.management_software.web;

import com.example.management_software.domain.methodology.MethodologySettings;
import com.example.management_software.domain.methodology.MigrationPlan;
import com.example.management_software.service.MethodologyService;
import com.example.management_software.service.ProjectService;
import com.example.management_software.web.form.Forms.MethodologyForm;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class MethodologyController {

    private final MethodologyService methodologies;
    private final ProjectService projects;

    public MethodologyController(MethodologyService methodologies, ProjectService projects) {
        this.methodologies = methodologies;
        this.projects = projects;
    }

    @GetMapping("/projects/{id}/methodology/preview")
    public String preview(@PathVariable Long id, @Valid @ModelAttribute("form") MethodologyForm form,
                          BindingResult result, Model model, RedirectAttributes ra) {
        if (result.hasErrors()) {
            ra.addFlashAttribute("error", Flash.firstError(result));
            return "redirect:/projects/" + id + "/settings";
        }
        MethodologySettings settings = MethodologyService.settings(form.wipInProgress(), form.wipTesting());
        MigrationPlan plan = methodologies.preview(id, form.methodology(), settings);
        model.addAttribute("project", projects.header(id));
        model.addAttribute("plan", plan);
        return "methodology-preview";
    }

    @PostMapping("/projects/{id}/methodology")
    public String change(@PathVariable Long id, @Valid @ModelAttribute MethodologyForm form,
                         BindingResult result, RedirectAttributes ra) {
        if (result.hasErrors()) {
            ra.addFlashAttribute("error", Flash.firstError(result));
            return "redirect:/projects/" + id + "/settings";
        }
        MigrationPlan plan = methodologies.change(id, form.methodology(),
                MethodologyService.settings(form.wipInProgress(), form.wipTesting()));
        ra.addFlashAttribute("success", "Методологію змінено на " + form.methodology()
                + ". Перенесено задач: " + plan.movedTasks());
        return "redirect:/projects/" + id + "/board";
    }
}
