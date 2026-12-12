package com.epam.eventhub.controller;

import com.epam.eventhub.model.Category;
import com.epam.eventhub.service.CatalogService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Supplies the category bar shown under the main navigation on every page.
 * The labels and their order are fixed; each one links to the event list
 * filtered by the database category with the same name (case-insensitive).
 */
@ControllerAdvice
public class NavigationAdvice {

    static final List<String> TOP_CATEGORIES = List.of(
            "Conferences", "Exhibitions", "Forums", "Offline",
            "Online", "Blog", "Catering", "Venue Directory");

    private static final Logger log = LoggerFactory.getLogger(NavigationAdvice.class);

    private final CatalogService catalogService;

    public NavigationAdvice(CatalogService catalogService) {
        this.catalogService = catalogService;
    }

    @ModelAttribute("topCategories")
    public List<NavCategory> topCategories() {
        Map<String, Long> idsByName = loadCategoryIds();
        return TOP_CATEGORIES.stream()
                .map(name -> new NavCategory(name, idsByName.get(name.toLowerCase())))
                .toList();
    }

    private Map<String, Long> loadCategoryIds() {
        try {
            return catalogService.getCategories().stream()
                    .collect(Collectors.toMap(c -> c.getName().toLowerCase(), Category::getId,
                            (first, second) -> first));
        } catch (RuntimeException e) {
            log.warn("Could not load categories for the navigation bar", e);
            return Map.of();
        }
    }

    /** A label in the category bar; {@code id} is null when no such category exists yet. */
    public record NavCategory(String name, Long id) {
    }
}
