package com.odontocita.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

public final class WebSession {

    private static final String USER = WebSession.class.getName() + ".user";
    private static final String CSRF = WebSession.class.getName() + ".csrf";
    private static final SecureRandom RANDOM = new SecureRandom();

    private WebSession() {
    }

    public static AuthenticatedUser current(HttpServletRequest request) {
        var session = request.getSession(false);
        return session != null && session.getAttribute(USER) instanceof AuthenticatedUser user ? user : null;
    }

    public static String csrfToken(HttpSession session) {
        synchronized (session) {
            if (session.getAttribute(CSRF) instanceof String token) {
                return token;
            }
            byte[] bytes = new byte[32];
            RANDOM.nextBytes(bytes);
            String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
            session.setAttribute(CSRF, token);
            return token;
        }
    }

    public static boolean validCsrf(HttpServletRequest request) {
        if (request.getQueryString() != null) {
            return false;
        }
        var session = request.getSession(false);
        String[] submitted = request.getParameterValues("csrf");
        return session != null && session.getAttribute(CSRF) instanceof String token
                && submitted != null && submitted.length == 1 && submitted[0].length() == token.length()
                && MessageDigest.isEqual(token.getBytes(StandardCharsets.UTF_8),
                        submitted[0].getBytes(StandardCharsets.UTF_8));
    }

    public static void signIn(HttpServletRequest request, AuthenticatedUser user) {
        signOut(request);
        var session = request.getSession(true);
        csrfToken(session);
        session.setAttribute(USER, user);
    }

    public static void signOut(HttpServletRequest request) {
        var session = request.getSession(false);
        if (session != null) {
            try {
                session.invalidate();
            } catch (IllegalStateException alreadyInvalidated) {
            }
        }
    }
}
