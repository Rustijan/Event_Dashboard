package com.epam.eventhub.controller;

import com.epam.eventhub.config.SessionAttributes;
import com.epam.eventhub.dto.EventForm;
import com.epam.eventhub.dto.SessionForm;
import com.epam.eventhub.exception.BusinessRuleException;
import com.epam.eventhub.model.Event;
import com.epam.eventhub.model.EventStatus;
import com.epam.eventhub.service.CatalogService;
import com.epam.eventhub.service.EventService;
import com.epam.eventhub.service.RegistrationService;
import com.epam.eventhub.session.AuthenticatedUser;
import jakarta.servlet.http.HttpSession;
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
public class OrganizerController {

    private final EventService eventService;
    private final RegistrationService registrationService;
    private final CatalogService catalogService;

    public OrganizerController(EventService eventService,
                               RegistrationService registrationService,
                               CatalogService catalogService) {
        this.eventService = eventService;
        this.registrationService = registrationService;
        this.catalogService = catalogService;
    }

    @GetMapping("/organizer/events")
    public String showOrganizerEvents(
            HttpSession session,
            Model model
    ){
        AuthenticatedUser authenticatedUser = (AuthenticatedUser)
                session.getAttribute(SessionAttributes.CURRENT_USER);

        model.addAttribute("events",
                            eventService.findForOrganizer(authenticatedUser.getId()));
        return "organizer/events";
    }

    @GetMapping("/organizer/events/create")
    public String showCreateEventForm(Model model){
        model.addAttribute("eventForm", new EventForm());
        model.addAttribute("categories",catalogService.getCategories());
        model.addAttribute("locations", catalogService.getLocations());
        model.addAttribute("pageTitle", "Create Event");
        model.addAttribute("formAction","/organizer/events/create");
        return "organizer/event-form";
    }


    @PostMapping("/organizer/events/create")
    public String createEvent(
            @Valid @ModelAttribute("eventForm") EventForm eventForm,
            BindingResult bindingResult,
            HttpSession session,
            Model model,
            RedirectAttributes redirectAttributes
    ){
        AuthenticatedUser user = (AuthenticatedUser) session.getAttribute(SessionAttributes.CURRENT_USER);

        if(bindingResult.hasErrors()){
            model.addAttribute("categories", catalogService.getCategories());
            model.addAttribute("locations", catalogService.getLocations());
            model.addAttribute("pageTitle", "Create Event");
            model.addAttribute("formAction","/organizer/events/create");
            return "organizer/event-form";
        }
        // The event form only has slots for field errors, so business errors are shown on the events page.
        try {
            Event created = eventService.create(eventForm, user.getId());
            redirectAttributes.addFlashAttribute("message",
                    "Draft \"" + created.getTitle() + "\" created. Add a session before publishing it.");
        } catch (BusinessRuleException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/organizer/events";
    }
    @GetMapping("/organizer/events/{eventId}/edit")
    public String showEditEventForm(
            @PathVariable long eventId,
            HttpSession session,
            Model model,
            RedirectAttributes redirectAttributes
    ){
        AuthenticatedUser authenticatedUser = (AuthenticatedUser)
                session.getAttribute(SessionAttributes.CURRENT_USER);

        Event event = eventService.requireOwner(eventId, authenticatedUser.getId());
        if (event.getStatus() != EventStatus.DRAFT) {
            redirectAttributes.addFlashAttribute("error", "Only draft events can be edited");
            return "redirect:/organizer/events";
        }

        EventForm eventForm = new EventForm();
        eventForm.setTitle(event.getTitle());
        eventForm.setDescription(event.getDescription());
        eventForm.setCategoryId(event.getCategory().getId());
        eventForm.setLocationId(event.getLocation().getId());


        model.addAttribute("eventForm", eventForm);
        model.addAttribute("categories", catalogService.getCategories());
        model.addAttribute("locations", catalogService.getLocations());
        model.addAttribute("pageTitle", "Edit Event");
        model.addAttribute("formAction",
                "/organizer/events/" + eventId + "/edit");

        return "organizer/event-form";

    }

    @PostMapping("/organizer/events/{eventId}/edit")
    public String editEvent(
            @PathVariable long eventId,
            @Valid @ModelAttribute("eventForm") EventForm eventForm,
            BindingResult bindingResult,
            HttpSession session,
            Model model,
            RedirectAttributes redirectAttributes
    ) {
        AuthenticatedUser user = (AuthenticatedUser)
                session.getAttribute(SessionAttributes.CURRENT_USER);

        if (bindingResult.hasErrors()) {
            model.addAttribute("categories", catalogService.getCategories());
            model.addAttribute("locations", catalogService.getLocations());
            model.addAttribute("pageTitle", "Edit Event");
            model.addAttribute("formAction",
                    "/organizer/events/" + eventId + "/edit");

            return "organizer/event-form";
        }

        try {
            eventService.update(eventId, eventForm, user.getId());
            redirectAttributes.addFlashAttribute("message", "Event updated.");
        } catch (BusinessRuleException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/organizer/events";
    }


    @GetMapping("/organizer/events/{eventId}/sessions/add")
    public String showAddSessionForm(
            @PathVariable long eventId,
            HttpSession session,
            Model model
    ) {
        AuthenticatedUser user = (AuthenticatedUser)
                session.getAttribute(SessionAttributes.CURRENT_USER);

        Event event = eventService.requireOwner(eventId, user.getId());

        model.addAttribute("event", event);
        model.addAttribute("sessions", eventService.getSessions(eventId));
        model.addAttribute("sessionForm", new SessionForm());

        return "organizer/session-form";
    }

    @PostMapping("/organizer/events/{eventId}/sessions/add")
    public String addSession(
            @PathVariable long eventId,
            @Valid @ModelAttribute("sessionForm") SessionForm sessionForm,
            BindingResult bindingResult,
            HttpSession session,
            Model model
    ) {
        AuthenticatedUser user = (AuthenticatedUser)
                session.getAttribute(SessionAttributes.CURRENT_USER);

        Event event = eventService.requireOwner(eventId, user.getId());

        if (bindingResult.hasErrors()) {
            model.addAttribute("event", event);
            model.addAttribute("sessions", eventService.getSessions(eventId));
            return "organizer/session-form";
        }

        try {
            eventService.addSession(eventId, sessionForm, user.getId());
            return "redirect:/organizer/events/" + eventId + "/sessions/add";

        } catch (BusinessRuleException e) {
            model.addAttribute("event", event);
            model.addAttribute("sessions", eventService.getSessions(eventId));
            model.addAttribute("error", e.getMessage());

            return "organizer/session-form";
        }

    }

    @PostMapping("/organizer/events/{eventId}/publish")
    public String publishEvent(
            @PathVariable long eventId,
            HttpSession session,
            RedirectAttributes redirectAttributes
    ) {
        AuthenticatedUser user = (AuthenticatedUser)
                session.getAttribute(SessionAttributes.CURRENT_USER);
        try {
            eventService.publish(eventId, user.getId());
            redirectAttributes.addFlashAttribute("message", "Event published.");
        } catch (BusinessRuleException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/organizer/events";
    }

    @PostMapping("/organizer/events/{eventId}/cancel")
    public String cancelEvent(
            @PathVariable long eventId,
            HttpSession session,
            RedirectAttributes redirectAttributes
    ){
        AuthenticatedUser user = (AuthenticatedUser)
                session.getAttribute(SessionAttributes.CURRENT_USER);
        try {
            eventService.cancel(eventId, user.getId());
            redirectAttributes.addFlashAttribute("message", "Event cancelled. Its active registrations were cancelled too.");
        } catch (BusinessRuleException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/organizer/events";
    }

    @GetMapping("/organizer/sessions/{sessionId}/participants")
    public String showSessionParticipants(
            @PathVariable long sessionId,
            HttpSession session,
            Model model) {

        AuthenticatedUser user = (AuthenticatedUser)
                session.getAttribute(SessionAttributes.CURRENT_USER);

        eventService.requireSessionOwner(sessionId, user.getId());

        model.addAttribute("sessionId", sessionId);
        model.addAttribute("registrations",
                registrationService.findActiveForSession(sessionId));

        return "organizer/participants";
    }









}
