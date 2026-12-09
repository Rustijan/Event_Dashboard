package com.epam.eventhub.exception;

import com.epam.eventhub.config.SessionAttributes;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.UUID;

/**
 * Maps application exceptions to the shared "error" view with a distinct HTTP status for each kind of failure.
 * Technical failures get a generic message and an error reference; details only go to the log.
 */
@ControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler({EntityNotFoundException.class, NoResourceFoundException.class})
    public ModelAndView handleNotFound(Exception exception, HttpServletRequest request) {
        log.info("Not found: {} {}", request.getMethod(), request.getRequestURI());
        String message = exception instanceof EntityNotFoundException
                ? exception.getMessage()
                : "The page you requested does not exist.";
        return errorView(HttpStatus.NOT_FOUND, message, null, request);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ModelAndView handleAccessDenied(AccessDeniedException exception, HttpServletRequest request) {
        log.warn("Access denied: {} {} - {}", request.getMethod(), request.getRequestURI(), exception.getMessage());
        return errorView(HttpStatus.FORBIDDEN, exception.getMessage(), null, request);
    }

    @ExceptionHandler(AuthenticationException.class)
    public ModelAndView handleAuthentication(AuthenticationException exception, HttpServletRequest request) {
        return errorView(HttpStatus.UNAUTHORIZED, exception.getMessage(), null, request);
    }

    /** Fallback for business-rule violations that a controller did not show on its own form. */
    @ExceptionHandler(BusinessRuleException.class)
    public ModelAndView handleBusinessRule(BusinessRuleException exception, HttpServletRequest request) {
        log.info("Business rule violated: {} {} - {}", request.getMethod(), request.getRequestURI(),
                exception.getMessage());
        return errorView(HttpStatus.CONFLICT, exception.getMessage(), null, request);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ModelAndView handleBadParameter(MethodArgumentTypeMismatchException exception,
                                           HttpServletRequest request) {
        return errorView(HttpStatus.BAD_REQUEST,
                "The value '" + exception.getValue() + "' is not valid for " + exception.getName() + ".",
                null, request);
    }

    @ExceptionHandler(Exception.class)
    public ModelAndView handleTechnicalFailure(Exception exception, HttpServletRequest request) {
        if (exception instanceof ErrorResponse errorResponse
                && errorResponse.getStatusCode().is4xxClientError()) {
            // Spring MVC client errors such as an unsupported HTTP method: not a technical failure.
            return errorView(errorResponse.getStatusCode(), "The request could not be processed.", null, request);
        }
        String reference = UUID.randomUUID().toString().substring(0, 8);
        log.error("Technical failure [ref={}] on {} {}", reference, request.getMethod(), request.getRequestURI(),
                exception);
        return errorView(HttpStatus.INTERNAL_SERVER_ERROR,
                "An unexpected technical error occurred. Please try again later.", reference, request);
    }

    private ModelAndView errorView(HttpStatusCode status, String message, String reference,
                                   HttpServletRequest request) {
        ModelAndView modelAndView = new ModelAndView("error");
        modelAndView.setStatus(status);
        modelAndView.addObject("status", status.value());
        modelAndView.addObject("errorMessage", message);
        if (reference != null) {
            modelAndView.addObject("errorReference", reference);
        }
        HttpSession session = request.getSession(false);
        if (session != null) {
            modelAndView.addObject("currentUser", session.getAttribute(SessionAttributes.CURRENT_USER));
        }
        return modelAndView;
    }
}
