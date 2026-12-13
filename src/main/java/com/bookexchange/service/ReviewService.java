package com.bookexchange.service;

import com.bookexchange.config.DBConnection;
import com.bookexchange.dao.ExchangeDAO;
import com.bookexchange.dao.ReviewDAO;
import com.bookexchange.model.Exchange;
import com.bookexchange.model.Review;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

/**
 * ============================================================================
 * ReviewService - Business Logic for Peer Exchange Reviews
 * ============================================================================
 * Enforces:
 * 1. Only participants of an exchange can submit a review.
 * 2. Exchange must be COMPLETED or RETURNED before reviewing.
 * 3. Rating must be between 1 and 5 inclusive.
 * 4. Each participant can review an exchange at most once.
 * ============================================================================
 */
public class ReviewService {

    private final ReviewDAO reviewDAO;
    private final ExchangeDAO exchangeDAO;

    public ReviewService() {
        this.reviewDAO = new ReviewDAO();
        this.exchangeDAO = new ExchangeDAO();
    }

    public ReviewService(ReviewDAO reviewDAO, ExchangeDAO exchangeDAO) {
        this.reviewDAO = reviewDAO;
        this.exchangeDAO = exchangeDAO;
    }

    public Review submitReview(Long reviewerId, Long exchangeId, int rating, String reviewText) throws SQLException {
        if (reviewerId == null || reviewerId <= 0) {
            throw new IllegalArgumentException("Authentication required to submit a review.");
        }
        if (exchangeId == null || exchangeId <= 0) {
            throw new IllegalArgumentException("Valid exchange ID is required.");
        }
        if (rating < 1 || rating > 5) {
            throw new IllegalArgumentException("Rating must be between 1 and 5 stars.");
        }
        String sanitizedText = reviewText != null ? reviewText.trim() : null;
        if (sanitizedText != null && sanitizedText.length() > 2000) {
            throw new IllegalArgumentException("Review text cannot exceed 2000 characters.");
        }
        if (sanitizedText != null && sanitizedText.isEmpty()) {
            sanitizedText = null;
        }

        try (Connection conn = DBConnection.getConnection()) {
            boolean originalAutoCommit = conn.getAutoCommit();
            conn.setAutoCommit(false);

            try {
                Exchange ex = exchangeDAO.findByIdForUpdate(conn, exchangeId);
                if (ex == null) {
                    throw new IllegalArgumentException("Exchange not found.");
                }

                boolean isOwner = reviewerId.equals(ex.getOwnerId());
                boolean isRequester = reviewerId.equals(ex.getRequesterId());
                if (!isOwner && !isRequester) {
                    throw new SecurityException("Unauthorized: You can only review exchanges you participated in.");
                }

                if (!"COMPLETED".equalsIgnoreCase(ex.getStatus()) && !"RETURNED".equalsIgnoreCase(ex.getStatus())) {
                    throw new IllegalStateException("Reviews can only be submitted after an exchange is COMPLETED or RETURNED. Current status: " + ex.getStatus());
                }

                if (reviewDAO.existsByExchangeAndReviewer(conn, exchangeId, reviewerId)) {
                    throw new IllegalStateException("You have already submitted a review for this exchange.");
                }

                Long revieweeId = isOwner ? ex.getRequesterId() : ex.getOwnerId();
                Review review = new Review(exchangeId, reviewerId, revieweeId, rating, sanitizedText);
                reviewDAO.createReview(conn, review);
                conn.commit();
                return review;
            } catch (Exception e) {
                DBConnection.rollbackQuietly(conn);
                throw e;
            } finally {
                DBConnection.restoreAutoCommitQuietly(conn, originalAutoCommit);
            }
        }
    }

    public List<Review> getReviewsForExchange(Long exchangeId) throws SQLException {
        if (exchangeId == null || exchangeId <= 0) {
            throw new IllegalArgumentException("Valid exchange ID is required.");
        }
        return reviewDAO.findByExchangeId(exchangeId);
    }

    public List<Review> getReviewsForStudent(Long studentId) throws SQLException {
        if (studentId == null || studentId <= 0) {
            throw new IllegalArgumentException("Valid student ID is required.");
        }
        return reviewDAO.findByRevieweeId(studentId);
    }
}
