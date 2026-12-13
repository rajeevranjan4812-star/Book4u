package com.bookexchange.servlet;

import com.bookexchange.config.DBConnection;
import com.bookexchange.model.Review;
import com.bookexchange.model.User;
import com.bookexchange.service.ReviewService;
import com.bookexchange.util.ValidationUtil;
import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonSyntaxException;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.PrintWriter;
import java.sql.SQLException;
import java.util.List;

/**
 * ============================================================================
 * ReviewServlet - REST Controller for Post-Exchange Peer Reviews
 * ============================================================================
 * Endpoints:
 * - GET  /api/reviews?exchangeId=... : List reviews for a specific exchange
 * - GET  /api/reviews?studentId=...  : List reviews received by a student
 * - POST /api/reviews                : Submit a peer review (rating 1-5)
 * ============================================================================
 */
@WebServlet(name = "ReviewServlet", urlPatterns = {"/api/reviews", "/api/reviews/*"})
public class ReviewServlet extends HttpServlet {

    private final ReviewService reviewService;
    private final Gson gson;

    public ReviewServlet() {
        this.reviewService = new ReviewService();
        this.gson = new Gson();
    }

    public ReviewServlet(ReviewService reviewService) {
        this.reviewService = reviewService;
        this.gson = new Gson();
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        resp.setContentType("application/json");
        resp.setCharacterEncoding("UTF-8");

        String exchangeIdParam = req.getParameter("exchangeId");
        String studentIdParam = req.getParameter("studentId");

        try {
            if (exchangeIdParam != null && !exchangeIdParam.isBlank()) {
                if (!ValidationUtil.isValidPositiveId(exchangeIdParam)) {
                    sendError(resp, HttpServletResponse.SC_BAD_REQUEST, "Invalid numeric exchangeId.");
                    return;
                }
                List<Review> reviews = reviewService.getReviewsForExchange(Long.parseLong(exchangeIdParam.trim()));
                JsonObject res = new JsonObject();
                res.addProperty("success", true);
                res.add("reviews", gson.toJsonTree(reviews));
                res.addProperty("count", reviews.size());
                sendJson(resp, HttpServletResponse.SC_OK, res);
                return;
            }

            if (studentIdParam != null && !studentIdParam.isBlank()) {
                if (!ValidationUtil.isValidPositiveId(studentIdParam)) {
                    sendError(resp, HttpServletResponse.SC_BAD_REQUEST, "Invalid numeric studentId.");
                    return;
                }
                List<Review> reviews = reviewService.getReviewsForStudent(Long.parseLong(studentIdParam.trim()));
                JsonObject res = new JsonObject();
                res.addProperty("success", true);
                res.add("reviews", gson.toJsonTree(reviews));
                res.addProperty("count", reviews.size());
                sendJson(resp, HttpServletResponse.SC_OK, res);
                return;
            }

            sendError(resp, HttpServletResponse.SC_BAD_REQUEST, "Provide exchangeId or studentId parameter.");
        } catch (SQLException e) {
            System.err.println(DBConnection.formatSqlException("ReviewServlet.doGet", e));
            sendError(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Unable to fetch reviews due to an internal database error.");
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        resp.setContentType("application/json");
        resp.setCharacterEncoding("UTF-8");

        User currentUser = getAuthenticatedUser(req);
        if (currentUser == null) {
            sendError(resp, HttpServletResponse.SC_UNAUTHORIZED, "Authentication required to submit a review.");
            return;
        }

        JsonObject payload;
        try {
            StringBuilder sb = new StringBuilder();
            try (BufferedReader reader = req.getReader()) {
                String line;
                while ((line = reader.readLine()) != null) {
                    sb.append(line);
                }
            }
            String body = sb.toString().trim();
            if (body.isEmpty()) {
                sendError(resp, HttpServletResponse.SC_BAD_REQUEST, "Missing JSON body.");
                return;
            }
            JsonElement elem = JsonParser.parseString(body);
            if (elem == null || !elem.isJsonObject()) {
                sendError(resp, HttpServletResponse.SC_BAD_REQUEST, "Invalid JSON object payload.");
                return;
            }
            payload = elem.getAsJsonObject();
        } catch (JsonSyntaxException e) {
            sendError(resp, HttpServletResponse.SC_BAD_REQUEST, "Malformed JSON request payload.");
            return;
        }

        if (!payload.has("exchangeId") || payload.get("exchangeId").isJsonNull()) {
            sendError(resp, HttpServletResponse.SC_BAD_REQUEST, "exchangeId is required.");
            return;
        }
        if (!payload.has("rating") || payload.get("rating").isJsonNull()) {
            sendError(resp, HttpServletResponse.SC_BAD_REQUEST, "rating (1-5) is required.");
            return;
        }

        Long exchangeId;
        int rating;
        try {
            exchangeId = payload.get("exchangeId").getAsLong();
            rating = payload.get("rating").getAsInt();
        } catch (Exception e) {
            sendError(resp, HttpServletResponse.SC_BAD_REQUEST, "Invalid numeric value for exchangeId or rating.");
            return;
        }

        String reviewText = (payload.has("reviewText") && !payload.get("reviewText").isJsonNull())
                ? payload.get("reviewText").getAsString() : null;

        try {
            Review created = reviewService.submitReview(currentUser.getId(), exchangeId, rating, reviewText);
            JsonObject res = new JsonObject();
            res.addProperty("success", true);
            res.addProperty("message", "Peer review submitted successfully!");
            res.add("review", gson.toJsonTree(created));
            sendJson(resp, HttpServletResponse.SC_CREATED, res);
        } catch (IllegalArgumentException e) {
            sendError(resp, HttpServletResponse.SC_BAD_REQUEST, e.getMessage());
        } catch (IllegalStateException e) {
            sendError(resp, HttpServletResponse.SC_CONFLICT, e.getMessage());
        } catch (SecurityException e) {
            sendError(resp, HttpServletResponse.SC_FORBIDDEN, e.getMessage());
        } catch (SQLException e) {
            System.err.println(DBConnection.formatSqlException("ReviewServlet.doPost", e));
            sendError(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Unable to save review due to an internal database error.");
        }
    }

    private User getAuthenticatedUser(HttpServletRequest req) {
        HttpSession session = req.getSession(false);
        if (session != null && session.getAttribute("currentUser") != null) {
            return (User) session.getAttribute("currentUser");
        }
        return null;
    }

    private void sendError(HttpServletResponse resp, int statusCode, String message) throws IOException {
        JsonObject err = new JsonObject();
        err.addProperty("success", false);
        err.addProperty("error", message);
        sendJson(resp, statusCode, err);
    }

    private void sendJson(HttpServletResponse resp, int statusCode, JsonObject body) throws IOException {
        resp.setStatus(statusCode);
        try (PrintWriter out = resp.getWriter()) {
            out.print(gson.toJson(body));
        }
    }
}
