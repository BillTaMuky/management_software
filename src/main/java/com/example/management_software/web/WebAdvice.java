package com.example.management_software.web;

import com.example.management_software.domain.CurrentUser;
import com.example.management_software.service.ForbiddenException;
import com.example.management_software.service.NotFoundException;
import com.example.management_software.service.NotificationService;
import com.example.management_software.service.RuleViolationException;
import com.example.management_software.service.Views.UserView;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.FlashMap;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.support.RequestContextUtils;

@ControllerAdvice
public class WebAdvice {

    private static final Logger log = LoggerFactory.getLogger(WebAdvice.class);

    private final CurrentUser currentUser;
    private final NotificationService notifications;

    public WebAdvice(CurrentUser currentUser, NotificationService notifications) {
        this.currentUser = currentUser;
        this.notifications = notifications;
    }

    @ModelAttribute("me")
    public UserView me() {
        return currentUser.find().map(UserView::of).orElse(null);
    }

    @ModelAttribute("unread")
    public long unread() {
        return currentUser.find().map(notifications::unreadCount).orElse(0L);
    }

    @ExceptionHandler(RuleViolationException.class)
    public String rule(RuleViolationException e, HttpServletRequest request) {
        return backWithError(request, e.getMessage());
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public String tooLarge(HttpServletRequest request) {
        return backWithError(request, "Файл перевищує допустимий розмір");
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public String integrity(DataIntegrityViolationException e, HttpServletRequest request) {
        log.warn("Порушення обмеження БД: {}", e.getMostSpecificCause().getMessage());
        return backWithError(request, "Дані суперечать обмеженням бази (дублікат або перетин дат)");
    }

    @ExceptionHandler(ForbiddenException.class)
    public ModelAndView forbidden(ForbiddenException e, HttpServletResponse response) {
        return errorPage(response, 403, e.getMessage());
    }

    @ExceptionHandler(NotFoundException.class)
    public ModelAndView notFound(NotFoundException e, HttpServletResponse response) {
        return errorPage(response, 404, e.getMessage());
    }

    private static String backWithError(HttpServletRequest request, String message) {
        FlashMap flash = RequestContextUtils.getOutputFlashMap(request);
        flash.put("error", message);
        return "redirect:" + Flash.back(request, "/projects");
    }

    private ModelAndView errorPage(HttpServletResponse response, int status, String message) {
        response.setStatus(status);
        ModelAndView mav = new ModelAndView("error");
        mav.addObject("status", status);
        mav.addObject("message", message);
        mav.addObject("me", me());
        return mav;
    }
}
