package com.bookexchange.servlet;

import com.bookexchange.model.User;
import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonSyntaxException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.PrintWriter;

/**
 * Shared HTTP / JSON helper utilities for REST-style Jakarta Servlets.
 */
final class ServletSupport {

    private ServletSupport() {
    }

    static User getAuthenticatedUser(HttpServletRequest req) {
        HttpSession session = req.getSession(false);
        if (session != null && session.getAttribute("currentUser") != null) {
            return (User) session.getAttribute("currentUser");
        }
        return null;
    }

    static String readRequestBody(HttpServletRequest req) throws IOException {
        StringBuilder sb = new StringBuilder();
        try (BufferedReader reader = req.getReader()) {
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line);
            }
        }
        return sb.toString().trim();
    }

    static JsonObject parseJsonObject(String body) throws JsonSyntaxException {
        if (body == null || body.isBlank()) {
            return null;
        }
        JsonElement element = JsonParser.parseString(body);
        if (element != null && element.isJsonObject()) {
            return element.getAsJsonObject();
        }
        return null;
    }

    static void sendJson(HttpServletResponse resp, Gson gson, int statusCode, JsonObject body) throws IOException {
        resp.setStatus(statusCode);
        try (PrintWriter out = resp.getWriter()) {
            out.print(gson.toJson(body));
        }
    }

    static void sendError(HttpServletResponse resp, Gson gson, int statusCode, String message) throws IOException {
        JsonObject err = new JsonObject();
        err.addProperty("success", false);
        err.addProperty("error", message);
        sendJson(resp, gson, statusCode, err);
    }
}
