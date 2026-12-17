package com.tofudev.nori.util;

import com.tofudev.nori.model.User;
import com.tofudev.nori.model.UserRole;

public final class SessionManager {
    private static User currentUser;

    private SessionManager(){

    }

    public static void startSession(User user){
        if(user == null || !user.isActive()){
            throw new IllegalArgumentException("Invalid user session.");
        }
        currentUser = user;
    }

    public static User getCurrentUser(){
        return currentUser;
    }

    public static boolean isLoggedIn(){
        return currentUser != null;
    }

    public static boolean hasRole(UserRole role){
        return isLoggedIn() && currentUser.isActive() && currentUser.getRole() == role;
    }

    public static void endSession(){
        currentUser = null;
    }
}
