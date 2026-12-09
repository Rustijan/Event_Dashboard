package com.epam.eventhub.controller;

import com.epam.eventhub.config.SessionAttributes;
import com.epam.eventhub.exception.BusinessRuleException;
import com.epam.eventhub.service.RegistrationService;
import com.epam.eventhub.session.AuthenticatedUser;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.net.URI;
import java.util.regex.Pattern;

@Controller
public class RegistrationController {
    /** Only an event details page may be used as the "go back" target, so the Referer can't redirect elsewhere. */
    private static final Pattern EVENT_DETAILS_PATH = Pattern.compile("/events/\\d+");

    private final RegistrationService registrationService;

    public RegistrationController(RegistrationService registrationService){
        this.registrationService = registrationService;
    }

    @PostMapping("/sessions/{sessionId}/register")
    public String register(@PathVariable long sessionId,
                           @RequestHeader(value = "Referer", required = false) String referer,
                           HttpSession session,
                           RedirectAttributes redirectAttributes){
        AuthenticatedUser user = (AuthenticatedUser) session.getAttribute(SessionAttributes.CURRENT_USER);
        try {
            long eventId = registrationService.register(sessionId, user.getId());
            redirectAttributes.addFlashAttribute("message", "You are registered for this session.");
            return "redirect:/events/" + eventId;
        } catch (BusinessRuleException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
            return "redirect:" + eventPageFrom(referer);
        }
    }

    @GetMapping("/profile/registrations")
    public String showMyRegistrations(
            HttpSession session,
            Model model
    ){
        AuthenticatedUser user = (AuthenticatedUser) session.getAttribute(SessionAttributes.CURRENT_USER);
        model.addAttribute("registrations",
                registrationService.findForParticipant(user.getId()));
        return "profile/registrations";
    }

    @PostMapping("/registrations/{registrationId}/cancel")
    public String cancelRegistration(
            @PathVariable long registrationId,
            HttpSession session,
            RedirectAttributes redirectAttributes
    ){
        AuthenticatedUser user = (AuthenticatedUser) session.getAttribute(SessionAttributes.CURRENT_USER);
        try {
            registrationService.cancel(registrationId, user.getId());
            redirectAttributes.addFlashAttribute("message", "Registration cancelled.");
        } catch (BusinessRuleException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/profile/registrations";
    }

    private String eventPageFrom(String referer) {
        if (referer != null) {
            try {
                String path = URI.create(referer).getPath();
                if (path != null && EVENT_DETAILS_PATH.matcher(path).matches()) {
                    return path;
                }
            } catch (IllegalArgumentException ignored) {
                // malformed Referer: fall back to the catalog
            }
        }
        return "/events";
    }
}
