package edu.sst.volunteershifthub.service;

import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/** Tag rules shared by both services. */
final class Tags {

    private Tags() {
    }

    /** Trims each tag and drops duplicates that differ only by case. */
    static Set<String> clean(Collection<String> tags) {
        Set<String> result = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        tags.forEach(tag -> result.add(tag.trim()));
        return result;
    }

    /** Returns tags in a stable alphabetical order for responses. */
    static List<String> sorted(Collection<String> tags) {
        return tags.stream().sorted(String.CASE_INSENSITIVE_ORDER).toList();
    }

    /** Checks and trims the tag supplied to a search. */
    static String searchTerm(String tag) {
        if (tag == null || tag.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "tag must not be blank");
        }
        return tag.trim();
    }
}
