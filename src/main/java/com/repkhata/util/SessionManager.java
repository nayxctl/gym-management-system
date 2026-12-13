package com.repkhata.util;

import com.repkhata.model.User;

/**
 * Holds the currently authenticated user for the desktop session.
 */
public final class SessionManager {
    private static User currentUser;

    private SessionManager() {
    }

    public static User getCurrentUser() {
        return currentUser;
    }

    public static void setCurrentUser(User user) {
        currentUser = user;
    }

    public static void clear() {
        currentUser = null;
    }
}
