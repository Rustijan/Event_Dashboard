package com.epam.eventhub.controller;

import com.epam.eventhub.config.SessionAttributes;
import com.epam.eventhub.session.AuthenticatedUser;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.SessionAttribute;

/**
 * Adds the signed-in user to the model of every page, so the shared navigation in fragments/layout.html
 * can show the user's name and role links instead of "Sign in" / "Create account".
 * The value is null when nobody is signed in.
 */
@ControllerAdvice
public class CurrentUserAdvice {

    @ModelAttribute(SessionAttributes.CURRENT_USER)
    public AuthenticatedUser currentUser(
            @SessionAttribute(name = SessionAttributes.CURRENT_USER, required = false) AuthenticatedUser user) {
        return user;
    }
}
