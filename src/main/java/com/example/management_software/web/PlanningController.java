package com.example.management_software.web;

import com.example.management_software.service.PlanningService;
import com.example.management_software.service.PlanningService.PhasesPage;
import com.example.management_software.service.PlanningService.SprintsPage;
import com.example.management_software.web.form.Forms.SprintForm;
import jakarta.servlet.http.HttpServletRequest;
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
public class PlanningController {

    private final PlanningService planning;

    public PlanningController(PlanningService planning) {
        this.planning = planning;
    }

    @GetMapping("/projects/{id}/sprints")
    public String sprints(@PathVariable Long id, Model model) {
        SprintsPage page = planning.sprints(id);
        model.addAttribute("page", page);
        model.addAttribute("project", page.project());
        return "sprints";
    }

    @PostMapping("/projects/{id}/sprints")
    public String createSprint(@PathVariable Long id, @Valid @ModelAttribute SprintForm form, BindingResult result,
                               RedirectAttributes ra) {
        if (result.hasErrors()) {
            ra.addFlashAttribute("error", Flash.firstError(result));
        } else {
            planning.createSprint(id, form.name(), form.goal(), form.startDate(), form.endDate());
            ra.addFlashAttribute("success", "Спринт «" + form.name() + "» заплановано");
        }
        return "redirect:/projects/" + id + "/sprints";
    }

    @PostMapping("/sprints/{id}/tasks")
    public String addToSprint(@PathVariable Long id, @RequestParam Long taskId, HttpServletRequest request,
                              RedirectAttributes ra) {
        planning.addToSprint(id, taskId).ifPresent(w -> ra.addFlashAttribute("warning", w));
        return "redirect:" + Flash.back(request, "/projects");
    }

    @PostMapping("/tasks/{id}/backlog")
    public String toBacklog(@PathVariable Long id, HttpServletRequest request) {
        planning.moveToBacklog(id);
        return "redirect:" + Flash.back(request, "/projects");
    }

    @PostMapping("/sprints/{id}/start")
    public String start(@PathVariable Long id, HttpServletRequest request, RedirectAttributes ra) {
        planning.startSprint(id);
        ra.addFlashAttribute("success", "Спринт запущено");
        return "redirect:" + Flash.back(request, "/projects");
    }

    @PostMapping("/sprints/{id}/close")
    public String close(@PathVariable Long id, HttpServletRequest request, RedirectAttributes ra) {
        planning.closeSprint(id);
        ra.addFlashAttribute("success", "Спринт закрито, невиконані задачі перенесено");
        return "redirect:" + Flash.back(request, "/projects");
    }

    @GetMapping("/projects/{id}/phases")
    public String phases(@PathVariable Long id, Model model) {
        PhasesPage page = planning.phases(id);
        model.addAttribute("page", page);
        model.addAttribute("project", page.project());
        return "phases";
    }

    @PostMapping("/phases/{id}/complete")
    public String completePhase(@PathVariable Long id, HttpServletRequest request, RedirectAttributes ra) {
        planning.completePhase(id);
        ra.addFlashAttribute("success", "Фазу завершено, контрольну точку пройдено");
        return "redirect:" + Flash.back(request, "/projects");
    }
}
