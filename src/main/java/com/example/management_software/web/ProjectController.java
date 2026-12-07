package com.example.management_software.web;

import com.example.management_software.domain.model.MemberRole;
import com.example.management_software.domain.model.Methodology;
import com.example.management_software.service.MethodologyService;
import com.example.management_software.service.ProjectHeader;
import com.example.management_software.service.ProjectService;
import com.example.management_software.web.form.Forms.MemberForm;
import com.example.management_software.web.form.Forms.ProjectForm;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class ProjectController {

    private final ProjectService projects;
    private final MethodologyService methodologies;

    public ProjectController(ProjectService projects, MethodologyService methodologies) {
        this.projects = projects;
        this.methodologies = methodologies;
    }

    @GetMapping("/projects")
    public String list(Model model) {
        model.addAttribute("projects", projects.myProjects());
        model.addAttribute("methodologies", Methodology.values());
        return "projects";
    }

    @PostMapping("/projects")
    public String create(@Valid @ModelAttribute ProjectForm form, BindingResult result, RedirectAttributes ra) {
        if (result.hasErrors()) {
            ra.addFlashAttribute("error", Flash.firstError(result));
            return "redirect:/projects";
        }
        Long id = projects.create(form.name(), form.description(), form.startDate(), form.endDate(),
                form.methodology(), MethodologyService.settings(form.wipInProgress(), form.wipTesting()));
        if (form.methodology() == null) {
            ra.addFlashAttribute("success", "Проєкт збережено як чернетку. Оберіть методологію, щоб відкрити дошку");
            return "redirect:/projects/" + id + "/settings";
        }
        ra.addFlashAttribute("success", "Проєкт створено");
        return "redirect:/projects/" + id + "/board";
    }

    @GetMapping("/projects/{id}")
    public String open(@PathVariable Long id) {
        return "redirect:/projects/" + id + "/board";
    }

    @GetMapping("/projects/{id}/team")
    public String team(@PathVariable Long id, Model model) {
        model.addAttribute("project", projects.header(id));
        model.addAttribute("members", projects.team(id));
        model.addAttribute("roles", MemberRole.values());
        return "team";
    }

    @PostMapping("/projects/{id}/team")
    public String addMember(@PathVariable Long id, @Valid @ModelAttribute MemberForm form, BindingResult result,
                            RedirectAttributes ra) {
        if (result.hasErrors()) {
            ra.addFlashAttribute("error", Flash.firstError(result));
        } else {
            projects.addMember(id, form.email(), form.role());
            ra.addFlashAttribute("success", "Учасника додано");
        }
        return "redirect:/projects/" + id + "/team";
    }

    @PostMapping("/projects/{id}/team/{userId}/role")
    public String changeRole(@PathVariable Long id, @PathVariable Long userId, @RequestParam MemberRole role) {
        projects.changeRole(id, userId, role);
        return "redirect:/projects/" + id + "/team";
    }

    @PostMapping("/projects/{id}/team/{userId}/remove")
    public String removeMember(@PathVariable Long id, @PathVariable Long userId) {
        projects.removeMember(id, userId);
        return "redirect:/projects/" + id + "/team";
    }

    @GetMapping("/projects/{id}/settings")
    public String settings(@PathVariable Long id, Model model) {
        ProjectHeader header = projects.header(id);
        model.addAttribute("project", header);
        model.addAttribute("history", methodologies.history(id));
        model.addAttribute("methodologies", Methodology.values());
        return "settings";
    }

    @PostMapping("/projects/{id}/settings")
    public String update(@PathVariable Long id, @Valid @ModelAttribute ProjectForm form, BindingResult result,
                         RedirectAttributes ra) {
        if (result.hasErrors()) {
            ra.addFlashAttribute("error", Flash.firstError(result));
        } else {
            projects.update(id, form.name(), form.description(), form.startDate(), form.endDate());
            ra.addFlashAttribute("success", "Зміни збережено");
        }
        return "redirect:/projects/" + id + "/settings";
    }

    @PostMapping("/projects/{id}/archive")
    public String archive(@PathVariable Long id, RedirectAttributes ra) {
        projects.archive(id);
        ra.addFlashAttribute("success", "Проєкт заархівовано");
        return "redirect:/projects";
    }
}
