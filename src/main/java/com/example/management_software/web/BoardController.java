package com.example.management_software.web;

import com.example.management_software.domain.model.Priority;
import com.example.management_software.domain.model.TaskType;
import com.example.management_software.service.BoardService;
import com.example.management_software.service.BoardService.BoardPage;
import com.example.management_software.service.ProjectService;
import com.example.management_software.service.TaskService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class BoardController {

    private final BoardService boards;
    private final TaskService tasks;
    private final ProjectService projects;

    public BoardController(BoardService boards, TaskService tasks, ProjectService projects) {
        this.boards = boards;
        this.tasks = tasks;
        this.projects = projects;
    }

    @GetMapping("/projects/{id}/board")
    public String board(@PathVariable Long id, @RequestParam(required = false) Long iteration,
                        Model model, RedirectAttributes ra) {
        if (projects.header(id).isDraft()) {
            ra.addFlashAttribute("error", "Проєкт є чернеткою: оберіть методологію, щоб сформувати дошку");
            return "redirect:/projects/" + id + "/settings";
        }
        BoardPage page = boards.board(id, iteration);
        model.addAttribute("page", page);
        model.addAttribute("project", page.project());
        model.addAttribute("assignable", tasks.assignableMembers(id));
        model.addAttribute("iterationOptions", tasks.formIterations(id));
        model.addAttribute("stories", tasks.formStories(id));
        model.addAttribute("types", TaskType.values());
        model.addAttribute("priorities", Priority.values());
        return "board";
    }
}
