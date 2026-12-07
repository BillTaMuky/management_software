package com.example.management_software.web;

import com.example.management_software.domain.model.Priority;
import com.example.management_software.domain.model.TaskType;
import com.example.management_software.domain.model.VersionRelation;
import com.example.management_software.service.TaskService;
import com.example.management_software.service.TaskService.TaskPage;
import com.example.management_software.web.form.Forms.TaskForm;
import com.example.management_software.web.form.Forms.VersionLinkForm;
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
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.IOException;

@Controller
public class TaskController {

    private final TaskService tasks;

    public TaskController(TaskService tasks) {
        this.tasks = tasks;
    }

    @PostMapping("/projects/{projectId}/tasks")
    public String create(@PathVariable Long projectId, @Valid @ModelAttribute TaskForm form, BindingResult result,
                         HttpServletRequest request, RedirectAttributes ra) {
        String back = Flash.back(request, "/projects/" + projectId + "/board");
        if (result.hasErrors()) {
            ra.addFlashAttribute("error", Flash.firstError(result));
            return "redirect:" + back;
        }
        Long id = tasks.create(projectId, form.toData());
        ra.addFlashAttribute("success", "Задачу #" + id + " створено");
        return "redirect:" + back;
    }

    @GetMapping("/tasks/{id}")
    public String view(@PathVariable Long id, Model model) {
        TaskPage page = tasks.page(id);
        model.addAttribute("page", page);
        model.addAttribute("project", page.project());
        model.addAttribute("types", TaskType.values());
        model.addAttribute("priorities", Priority.values());
        model.addAttribute("relations", VersionRelation.values());
        return "task";
    }

    @PostMapping("/tasks/{id}")
    public String update(@PathVariable Long id, @Valid @ModelAttribute TaskForm form, BindingResult result,
                         RedirectAttributes ra) {
        if (result.hasErrors()) {
            ra.addFlashAttribute("error", Flash.firstError(result));
        } else {
            tasks.update(id, form.toData());
            ra.addFlashAttribute("success", "Задачу збережено");
        }
        return "redirect:/tasks/" + id;
    }

    @PostMapping("/tasks/{id}/assignees")
    public String assign(@PathVariable Long id, @RequestParam Long userId) {
        tasks.assign(id, userId);
        return "redirect:/tasks/" + id;
    }

    @PostMapping("/tasks/{id}/assignees/{userId}/remove")
    public String unassign(@PathVariable Long id, @PathVariable Long userId) {
        tasks.unassign(id, userId);
        return "redirect:/tasks/" + id;
    }

    @PostMapping("/tasks/{id}/comments")
    public String comment(@PathVariable Long id, @RequestParam String body, RedirectAttributes ra) {
        if (body.isBlank()) {
            ra.addFlashAttribute("error", "Коментар порожній");
        } else {
            tasks.comment(id, body);
        }
        return "redirect:/tasks/" + id + "#comments";
    }

    @PostMapping("/tasks/{id}/attachments")
    public String attach(@PathVariable Long id, @RequestParam("file") MultipartFile file,
                         RedirectAttributes ra) throws IOException {
        if (file.isEmpty()) {
            ra.addFlashAttribute("error", "Оберіть файл");
        } else {
            tasks.attach(id, file.getOriginalFilename(), file.getContentType(), file.getSize(), file.getInputStream());
            ra.addFlashAttribute("success", "Файл прикріплено");
        }
        return "redirect:/tasks/" + id;
    }

    @PostMapping("/tasks/{id}/versions")
    public String linkVersion(@PathVariable Long id, @Valid @ModelAttribute VersionLinkForm form, BindingResult result,
                              RedirectAttributes ra) {
        if (result.hasErrors()) {
            ra.addFlashAttribute("error", "Оберіть версію і тип зв'язку");
        } else {
            tasks.linkVersion(id, form.versionId(), form.relation());
        }
        return "redirect:/tasks/" + id;
    }
}
