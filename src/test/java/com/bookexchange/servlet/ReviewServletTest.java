package com.bookexchange.servlet;

import com.bookexchange.model.Review;
import com.bookexchange.model.User;
import com.bookexchange.service.ReviewService;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.BufferedReader;
import java.io.PrintWriter;
import java.io.StringReader;
import java.io.StringWriter;
import java.lang.reflect.Proxy;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("ReviewServlet HTTP Validation & Endpoint Tests")
class ReviewServletTest {

    private final Gson gson = new Gson();
    private User testUser;

    @BeforeEach
    void setUp() {
        testUser = new User("U2024CS01", "Aarav Sharma", "aarav@campus.edu",
                "9876543210", null, "Computer Science", 4, "Main Campus");
        testUser.setId(1L);
    }

    private static class ResponseHolder {
        int status = 200;
        final StringWriter out = new StringWriter();
    }

    private HttpServletRequest createMockRequest(String method, Map<String, String> params, String body, User user) {
        HttpSession session = (HttpSession) Proxy.newProxyInstance(
                HttpSession.class.getClassLoader(),
                new Class[]{HttpSession.class},
                (proxy, m, args) -> "getAttribute".equals(m.getName()) && "currentUser".equals(args[0]) ? user : null
        );
        return (HttpServletRequest) Proxy.newProxyInstance(
                HttpServletRequest.class.getClassLoader(),
                new Class[]{HttpServletRequest.class},
                (proxy, m, args) -> switch (m.getName()) {
                    case "getMethod" -> method;
                    case "getParameter" -> params != null ? params.get(args[0]) : null;
                    case "getSession" -> user != null ? session : null;
                    case "getReader" -> new BufferedReader(new StringReader(body != null ? body : ""));
                    default -> null;
                }
        );
    }

    private HttpServletResponse createMockResponse(ResponseHolder holder) {
        PrintWriter writer = new PrintWriter(holder.out);
        return (HttpServletResponse) Proxy.newProxyInstance(
                HttpServletResponse.class.getClassLoader(),
                new Class[]{HttpServletResponse.class},
                (proxy, m, args) -> {
                    if ("setStatus".equals(m.getName())) {
                        holder.status = (Integer) args[0];
                    } else if ("getWriter".equals(m.getName())) {
                        return writer;
                    }
                    return null;
                }
        );
    }

    @Test
    @DisplayName("GET /api/reviews without parameters returns HTTP 400")
    void testGetWithoutParametersReturns400() throws Exception {
        ReviewServlet servlet = new ReviewServlet();
        ResponseHolder holder = new ResponseHolder();
        servlet.doGet(createMockRequest("GET", Map.of(), null, testUser), createMockResponse(holder));

        assertEquals(400, holder.status);
        JsonObject json = gson.fromJson(holder.out.toString(), JsonObject.class);
        assertFalse(json.get("success").getAsBoolean());
    }

    @Test
    @DisplayName("GET /api/reviews?exchangeId=10 returns serialized review list")
    void testGetByExchangeIdReturns200() throws Exception {
        ReviewService stubService = new ReviewService() {
            @Override
            public List<Review> getReviewsForExchange(Long exchangeId) {
                Review r = new Review(exchangeId, 1L, 2L, 5, "Excellent!");
                r.setId(99L);
                return List.of(r);
            }
        };
        ReviewServlet servlet = new ReviewServlet(stubService);
        ResponseHolder holder = new ResponseHolder();
        servlet.doGet(createMockRequest("GET", Map.of("exchangeId", "10"), null, testUser), createMockResponse(holder));

        assertEquals(200, holder.status);
        JsonObject json = gson.fromJson(holder.out.toString(), JsonObject.class);
        assertTrue(json.get("success").getAsBoolean());
        assertEquals(1, json.get("count").getAsInt());
    }

    @Test
    @DisplayName("POST /api/reviews unauthenticated returns HTTP 401")
    void testPostUnauthenticatedReturns401() throws Exception {
        ReviewServlet servlet = new ReviewServlet();
        ResponseHolder holder = new ResponseHolder();
        servlet.doPost(createMockRequest("POST", null, "{\"exchangeId\":1,\"rating\":5}", null), createMockResponse(holder));

        assertEquals(401, holder.status);
    }

    @Test
    @DisplayName("POST /api/reviews with valid payload returns HTTP 201")
    void testPostValidReviewReturns201() throws Exception {
        ReviewService stubService = new ReviewService() {
            @Override
            public Review submitReview(Long reviewerId, Long exchangeId, int rating, String reviewText) {
                Review r = new Review(exchangeId, reviewerId, 2L, rating, reviewText);
                r.setId(55L);
                return r;
            }
        };
        ReviewServlet servlet = new ReviewServlet(stubService);
        ResponseHolder holder = new ResponseHolder();
        String body = "{\"exchangeId\":10,\"rating\":5,\"reviewText\":\"Great handover!\"}";
        servlet.doPost(createMockRequest("POST", null, body, testUser), createMockResponse(holder));

        assertEquals(201, holder.status);
        JsonObject json = gson.fromJson(holder.out.toString(), JsonObject.class);
        assertTrue(json.get("success").getAsBoolean());
        assertEquals(55L, json.getAsJsonObject("review").get("id").getAsLong());
    }

    @Test
    @DisplayName("POST /api/reviews when already reviewed returns HTTP 409 Conflict")
    void testPostDuplicateReviewReturns409() throws Exception {
        ReviewService stubService = new ReviewService() {
            @Override
            public Review submitReview(Long reviewerId, Long exchangeId, int rating, String reviewText) {
                throw new IllegalStateException("You have already submitted a review for this exchange.");
            }
        };
        ReviewServlet servlet = new ReviewServlet(stubService);
        ResponseHolder holder = new ResponseHolder();
        String body = "{\"exchangeId\":10,\"rating\":5}";
        servlet.doPost(createMockRequest("POST", null, body, testUser), createMockResponse(holder));

        assertEquals(409, holder.status);
        JsonObject json = gson.fromJson(holder.out.toString(), JsonObject.class);
        assertFalse(json.get("success").getAsBoolean());
    }
}
