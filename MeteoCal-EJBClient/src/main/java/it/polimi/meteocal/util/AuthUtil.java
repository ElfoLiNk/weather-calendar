/*
 * Copyright (C) 2014 Matteo Gazzetta, Alessandro Fato
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */
package it.polimi.meteocal.util;

import it.polimi.meteocal.auth.User;
import jakarta.faces.context.FacesContext;
import java.io.Serializable;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

/**
 * Class that give utility to user authentication in MeteoCal
 *
 * @author Matteo Gazzetta, Alessandro Fato
 */
public class AuthUtil {

    private static final String OAUTH_STATE_KEY = "oauthState";
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private AuthUtil() {
        throw new IllegalStateException("Utility class");
    }

    /**
     * Method that create a user session in MeteoCal
     *
     * @param userID
     */
    public static void makeUserSession(Long userID) {
        FacesContext context = FacesContext.getCurrentInstance();
        if (context != null) {
            HttpServletRequest request = (HttpServletRequest) context
                    .getExternalContext().getRequest();
            HttpSession session = request.getSession(true);
            User authUser = new User(userID);
            session.setAttribute(User.AUTH_KEY, authUser);
        }
    }

    /**
     * Store a value in the current HTTP session
     *
     * @param key the attribute name
     * @param value the attribute value
     */
    public static void setSessionAttribute(String key, Serializable value) {
        FacesContext context = FacesContext.getCurrentInstance();
        if (context != null) {
            HttpServletRequest request = (HttpServletRequest) context
                    .getExternalContext().getRequest();
            request.getSession(true).setAttribute(key, value);
        }
    }

    /**
     * Read and remove a value from the current HTTP session
     *
     * @param key the attribute name
     * @return the attribute value, or null if absent
     */
    public static Object removeSessionAttribute(String key) {
        FacesContext context = FacesContext.getCurrentInstance();
        if (context != null) {
            HttpServletRequest request = (HttpServletRequest) context
                    .getExternalContext().getRequest();
            HttpSession session = request.getSession(false);
            if (session != null) {
                Object value = session.getAttribute(key);
                session.removeAttribute(key);
                return value;
            }
        }
        return null;
    }

    /**
     * Random value that ties a social login to the current session, so that a
     * callback started by somebody else is refused. It stays the same for the
     * whole session because the login links are rendered many times.
     *
     * @return the state to send to the provider, or null without a request
     */
    public static String getOauthState() {
        FacesContext context = FacesContext.getCurrentInstance();
        if (context == null) {
            return null;
        }
        HttpSession session = ((HttpServletRequest) context.getExternalContext()
                .getRequest()).getSession(true);
        String state = (String) session.getAttribute(OAUTH_STATE_KEY);
        if (state == null) {
            byte[] random = new byte[32];
            SECURE_RANDOM.nextBytes(random);
            state = Base64.getUrlEncoder().withoutPadding().encodeToString(random);
            session.setAttribute(OAUTH_STATE_KEY, state);
        }
        return state;
    }

    /**
     * Check the state returned by a social login provider
     *
     * @param state the value received in the callback
     * @return true if it is the one sent from the current session
     */
    public static boolean isOauthStateValid(String state) {
        FacesContext context = FacesContext.getCurrentInstance();
        if (context == null || state == null) {
            return false;
        }
        HttpSession session = ((HttpServletRequest) context.getExternalContext()
                .getRequest()).getSession(false);
        Object expected = session == null ? null : session.getAttribute(OAUTH_STATE_KEY);
        return expected != null && MessageDigest.isEqual(
                expected.toString().getBytes(StandardCharsets.UTF_8),
                state.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * if the user is logged gives the ID in MeteoCal
     *
     * @return The ID of logged user
     */
    public static Long getUserID() {
        if (isUserLogged()) {
            FacesContext context = FacesContext.getCurrentInstance();
            if (context != null) {
                HttpServletRequest request = (HttpServletRequest) context
                        .getExternalContext().getRequest();
                HttpSession sessione = request.getSession();
                User authUser = (User) sessione.getAttribute(User.AUTH_KEY);
                return authUser.getUserID();
            }
        }
        return (long) 0;
    }

    /**
     * Check if the user is logged
     *
     * @return true the user is logged in, false if the user isn't logged or the
     * session is invalid
     */
    public static boolean isUserLogged() {
        FacesContext context = FacesContext.getCurrentInstance();
        if (context != null) {
            HttpServletRequest request = (HttpServletRequest) context
                    .getExternalContext().getRequest();

            HttpSession session = request.getSession();
            if (session == null) {
                return false;
            }
            User authUser = (User) session.getAttribute(User.AUTH_KEY);

            return authUser != null;
        }
        return false;
    }

}
