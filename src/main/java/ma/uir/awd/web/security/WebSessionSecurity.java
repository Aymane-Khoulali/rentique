package ma.uir.awd.web.security;

import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;

import ma.uir.awd.metier.service.AuthenticationService;

public final class WebSessionSecurity {

    public static final String USER_ID = "rentique.userId";
    public static final String CSRF_TOKEN = "rentique.csrfToken";

    private static final int SESSION_TIMEOUT_SECONDS = 1800;

    private static final SecureRandom RANDOM =
            new SecureRandom();

    private WebSessionSecurity() {
    }

    public static void establishLogin(
            HttpServletRequest request,
            AuthenticationService.AuthenticatedUser user
    ) {
        if (user == null || user.id() == null) {
            throw new IllegalArgumentException(
                    "Authenticated user required"
            );
        }

        HttpSession session = request.getSession();

        request.changeSessionId();

        session.setAttribute(USER_ID, user.id());

        session.setMaxInactiveInterval(
                SESSION_TIMEOUT_SECONDS
        );

        // Rotate form token whenever login changes identity.
        session.setAttribute(
                CSRF_TOKEN,
                generateToken()
        );
    }

    public static Long currentUserId(
            HttpServletRequest request
    ) {
        HttpSession session = request.getSession(false);

        if (session == null) {
            return null;
        }

        Object stored = session.getAttribute(USER_ID);

        return stored instanceof Long
                ? (Long) stored
                : null;
    }

    public static String csrfToken(
            HttpServletRequest request
    ) {
        HttpSession session = request.getSession();

        Object token = session.getAttribute(CSRF_TOKEN);

        if (token instanceof String) {
            return (String) token;
        }

        String created = generateToken();

        session.setAttribute(CSRF_TOKEN, created);

        return created;
    }

    public static boolean validCsrf(
            HttpServletRequest request
    ) {
        HttpSession session = request.getSession(false);

        if (session == null) {
            return false;
        }

        Object expected = session.getAttribute(CSRF_TOKEN);

        String supplied = request.getParameter("_csrf");

        if (!(expected instanceof String)
                || supplied == null) {
            return false;
        }

        return MessageDigest.isEqual(
                ((String) expected).getBytes(
                        java.nio.charset.StandardCharsets.UTF_8
                ),
                supplied.getBytes(
                        java.nio.charset.StandardCharsets.UTF_8
                )
        );
    }

    public static void logout(
            HttpServletRequest request
    ) {
        HttpSession session = request.getSession(false);

        if (session != null) {
            session.invalidate();
        }
    }

    private static String generateToken() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);

        return Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(bytes);
    }
}
