package com.example.management_software.web;

import com.example.management_software.service.ReportService;
import com.example.management_software.service.ReportService.Report;
import com.example.management_software.service.ReportService.ReportType;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDate;

@Controller
public class ReportController {

    private final ReportService reports;

    public ReportController(ReportService reports) {
        this.reports = reports;
    }

    @GetMapping("/projects/{id}/reports")
    public String report(@PathVariable Long id,
                         @RequestParam(required = false) ReportType type,
                         @RequestParam(required = false) LocalDate from,
                         @RequestParam(required = false) LocalDate to,
                         Model model) {
        Report report = reports.build(id, type, from, to);
        model.addAttribute("report", report);
        model.addAttribute("project", report.project());
        model.addAttribute("types", ReportType.values());
        return "reports";
    }
}
