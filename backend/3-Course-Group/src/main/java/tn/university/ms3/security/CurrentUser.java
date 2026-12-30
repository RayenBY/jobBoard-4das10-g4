package tn.university.ms3.security;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.server.ResponseStatusException;
import tn.university.ms3.entity.Course;

/** Who is calling: the account ("sub") and the roles of the Keycloak token. */
public final class CurrentUser {

    private CurrentUser() {
    }

    /** Keycloak account of the caller, or null outside an authenticated request. */
    public static String accountId() {
        Authentication user = SecurityContextHolder.getContext().getAuthentication();
        return user == null ? null : user.getName();
    }

    /** True for a student who is neither a tutor nor an admin. */
    public static boolean isStudentOnly() {
        return hasRole("STUDENT") && !hasRole("TUTOR") && !hasRole("ADMIN");
    }

    /**
     * A tutor may only manage the courses they created; an admin may manage every course.
     * Courses created before ownerAccountId existed have no owner and stay open to every tutor.
     */
    public static void requireCourseOwner(Course course) {
        if (accountId() == null || hasRole("ADMIN")) {
            return;
        }
        String owner = course.getOwnerAccountId();
        if (owner != null && !owner.equals(accountId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "This course belongs to another tutor");
        }
    }

    private static boolean hasRole(String role) {
        Authentication user = SecurityContextHolder.getContext().getAuthentication();
        return user != null && user.getAuthorities().stream()
                .anyMatch(authority -> ("ROLE_" + role).equals(authority.getAuthority()));
    }
}
