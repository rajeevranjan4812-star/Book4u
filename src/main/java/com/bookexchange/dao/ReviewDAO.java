package com.bookexchange.dao;

import com.bookexchange.config.DBConnection;
import com.bookexchange.model.Review;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * ============================================================================
 * ReviewDAO - JDBC Data Access for Peer Reviews on Completed Exchanges
 * ============================================================================
 */
public class ReviewDAO {

    private static final String SELECT_JOIN_FIELDS =
            "r.id, r.exchange_id, r.reviewer_id, r.reviewee_id, r.rating, r.review_text, r.created_at, r.updated_at, " +
            "rev.full_name AS reviewer_name, ree.full_name AS reviewee_name, b.title AS book_title ";

    private static final String FROM_JOIN_CLAUSE =
            "FROM reviews r " +
            "JOIN exchanges ex ON r.exchange_id = ex.id " +
            "JOIN books b ON ex.book_id = b.id " +
            "JOIN students rev ON r.reviewer_id = rev.id " +
            "JOIN students ree ON r.reviewee_id = ree.id ";

    public Long createReview(Connection conn, Review review) throws SQLException {
        String sql = "INSERT INTO reviews (exchange_id, reviewer_id, reviewee_id, rating, review_text) " +
                     "VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            stmt.setLong(1, review.getExchangeId());
            stmt.setLong(2, review.getReviewerId());
            stmt.setLong(3, review.getRevieweeId());
            stmt.setInt(4, review.getRating());
            stmt.setString(5, review.getReviewText());

            int affected = stmt.executeUpdate();
            if (affected == 0) {
                throw new SQLException("Creating review failed, no rows affected.");
            }
            try (ResultSet keys = stmt.getGeneratedKeys()) {
                if (keys.next()) {
                    long id = keys.getLong(1);
                    review.setId(id);
                    return id;
                }
                throw new SQLException("Creating review failed, no ID obtained.");
            }
        }
    }

    public Long createReview(Review review) throws SQLException {
        try (Connection conn = DBConnection.getConnection()) {
            return createReview(conn, review);
        }
    }

    public boolean existsByExchangeAndReviewer(Connection conn, Long exchangeId, Long reviewerId) throws SQLException {
        String sql = "SELECT 1 FROM reviews WHERE exchange_id = ? AND reviewer_id = ? LIMIT 1";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setLong(1, exchangeId);
            stmt.setLong(2, reviewerId);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next();
            }
        }
    }

    public List<Review> findByExchangeId(Long exchangeId) throws SQLException {
        List<Review> list = new ArrayList<>();
        String sql = "SELECT " + SELECT_JOIN_FIELDS + FROM_JOIN_CLAUSE +
                     "WHERE r.exchange_id = ? ORDER BY r.created_at DESC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setLong(1, exchangeId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        }
        return list;
    }

    public List<Review> findByRevieweeId(Long revieweeId) throws SQLException {
        List<Review> list = new ArrayList<>();
        String sql = "SELECT " + SELECT_JOIN_FIELDS + FROM_JOIN_CLAUSE +
                     "WHERE r.reviewee_id = ? ORDER BY r.created_at DESC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setLong(1, revieweeId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        }
        return list;
    }

    private Review mapRow(ResultSet rs) throws SQLException {
        Review r = new Review();
        r.setId(rs.getLong("id"));
        r.setExchangeId(rs.getLong("exchange_id"));
        r.setReviewerId(rs.getLong("reviewer_id"));
        r.setRevieweeId(rs.getLong("reviewee_id"));
        r.setRating(rs.getInt("rating"));
        r.setReviewText(rs.getString("review_text"));
        r.setCreatedAt(rs.getTimestamp("created_at"));
        r.setUpdatedAt(rs.getTimestamp("updated_at"));
        r.setReviewerName(rs.getString("reviewer_name"));
        r.setRevieweeName(rs.getString("reviewee_name"));
        r.setBookTitle(rs.getString("book_title"));
        return r;
    }
}
