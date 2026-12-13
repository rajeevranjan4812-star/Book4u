package com.bookexchange.model;

import java.io.Serializable;
import java.sql.Timestamp;

/**
 * ============================================================================
 * Review Model (Java Bean / POJO)
 * ============================================================================
 * Represents a peer review submitted by one student participant after a
 * completed or returned book exchange.
 * ============================================================================
 */
public class Review implements Serializable {
    private static final long serialVersionUID = 1L;

    private Long id;
    private Long exchangeId;
    private Long reviewerId;
    private Long revieweeId;
    private int rating;
    private String reviewText;
    private Timestamp createdAt;
    private Timestamp updatedAt;

    private String reviewerName;
    private String revieweeName;
    private String bookTitle;

    public Review() {
    }

    public Review(Long exchangeId, Long reviewerId, Long revieweeId, int rating, String reviewText) {
        this.exchangeId = exchangeId;
        this.reviewerId = reviewerId;
        this.revieweeId = revieweeId;
        this.rating = rating;
        this.reviewText = reviewText;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getExchangeId() {
        return exchangeId;
    }

    public void setExchangeId(Long exchangeId) {
        this.exchangeId = exchangeId;
    }

    public Long getReviewerId() {
        return reviewerId;
    }

    public void setReviewerId(Long reviewerId) {
        this.reviewerId = reviewerId;
    }

    public Long getRevieweeId() {
        return revieweeId;
    }

    public void setRevieweeId(Long revieweeId) {
        this.revieweeId = revieweeId;
    }

    public int getRating() {
        return rating;
    }

    public void setRating(int rating) {
        this.rating = rating;
    }

    public String getReviewText() {
        return reviewText;
    }

    public void setReviewText(String reviewText) {
        this.reviewText = reviewText;
    }

    public Timestamp getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Timestamp createdAt) {
        this.createdAt = createdAt;
    }

    public Timestamp getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Timestamp updatedAt) {
        this.updatedAt = updatedAt;
    }

    public String getReviewerName() {
        return reviewerName;
    }

    public void setReviewerName(String reviewerName) {
        this.reviewerName = reviewerName;
    }

    public String getRevieweeName() {
        return revieweeName;
    }

    public void setRevieweeName(String revieweeName) {
        this.revieweeName = revieweeName;
    }

    public String getBookTitle() {
        return bookTitle;
    }

    public void setBookTitle(String bookTitle) {
        this.bookTitle = bookTitle;
    }
}
