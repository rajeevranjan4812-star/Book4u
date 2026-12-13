package com.bookexchange.service;

import com.bookexchange.config.DBConnection;
import com.bookexchange.dao.BookDAO;
import com.bookexchange.dao.ExchangeDAO;
import com.bookexchange.dao.ExchangeRequestDAO;
import com.bookexchange.dao.ReviewDAO;
import com.bookexchange.model.Book;
import com.bookexchange.model.Exchange;
import com.bookexchange.model.ExchangeRequest;
import com.bookexchange.model.Review;
import com.bookexchange.test.TestDatabaseHelper;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.sql.SQLException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Exchange Workflow & Peer Review Integration Tests")
class ReviewServiceTest {

    private BookDAO bookDAO;
    private ExchangeRequestService requestService;
    private ExchangeService exchangeService;
    private ReviewService reviewService;

    private static final Long OWNER = 1L;
    private static final Long REQUESTER = 2L;
    private static final Long THIRD_STUDENT = 3L;

    private static final Long BOOK_TARGET = 101L;
    private static final Long BOOK_OFFERED = 201L;

    @BeforeAll
    static void initDb() {
        TestDatabaseHelper.initDatabase();
    }

    @AfterAll
    static void resetDb() {
        DBConnection.resetConfig();
    }

    @BeforeEach
    void setUp() throws SQLException {
        TestDatabaseHelper.clearTables();
        bookDAO = new BookDAO();
        ExchangeRequestDAO requestDAO = new ExchangeRequestDAO();
        ExchangeDAO exchangeDAO = new ExchangeDAO();
        ReviewDAO reviewDAO = new ReviewDAO();

        requestService = new ExchangeRequestService(requestDAO, exchangeDAO, bookDAO);
        exchangeService = new ExchangeService(exchangeDAO, bookDAO, requestDAO);
        reviewService = new ReviewService(reviewDAO, exchangeDAO);

        TestDatabaseHelper.insertStudent(OWNER, "U001", "Aarav Owner", "aarav@campus.edu", "CS", 5, "Main Campus");
        TestDatabaseHelper.insertStudent(REQUESTER, "U002", "Priya Req", "priya@campus.edu", "CS", 4, "Main Campus");
        TestDatabaseHelper.insertStudent(THIRD_STUDENT, "U003", "Rohan Third", "rohan@campus.edu", "EE", 3, "North Campus");

        TestDatabaseHelper.insertBook(BOOK_TARGET, OWNER, "Database Systems", "Silberschatz", "SWAP", "AVAILABLE", null);
        TestDatabaseHelper.insertBook(BOOK_OFFERED, REQUESTER, "Effective Java", "Bloch", "SWAP", "AVAILABLE", null);
    }

    @Test
    @DisplayName("Review workflow: allowed after COMPLETED, prevents duplicates and unauthorized reviewers")
    void testReviewLifecycle() throws SQLException {
        ExchangeRequest req = requestService.createRequest(REQUESTER, BOOK_TARGET, "SWAP", BOOK_OFFERED, null, "Swap?", "Library");
        Exchange ex = requestService.acceptRequest(req.getId(), OWNER, "Library", "Meet at 2 PM");

        // Cannot review before handover is completed
        assertThrows(IllegalStateException.class, () ->
                reviewService.submitReview(OWNER, ex.getId(), 5, "Too early")
        );

        // Complete dual handover
        exchangeService.confirmHandover(ex.getId(), OWNER);
        Exchange completed = exchangeService.confirmHandover(ex.getId(), REQUESTER);
        assertEquals("COMPLETED", completed.getStatus());

        // Invalid ratings rejected
        assertThrows(IllegalArgumentException.class, () -> reviewService.submitReview(OWNER, ex.getId(), 0, "Bad"));
        assertThrows(IllegalArgumentException.class, () -> reviewService.submitReview(OWNER, ex.getId(), 6, "Bad"));

        // Third party rejected
        assertThrows(SecurityException.class, () -> reviewService.submitReview(THIRD_STUDENT, ex.getId(), 5, "Intruder"));

        // Owner reviews requester
        Review r1 = reviewService.submitReview(OWNER, ex.getId(), 5, "Great book condition and punctual handover!");
        assertNotNull(r1.getId());
        assertEquals(REQUESTER, r1.getRevieweeId());

        // Duplicate review by same participant blocked
        assertThrows(IllegalStateException.class, () ->
                reviewService.submitReview(OWNER, ex.getId(), 4, "Duplicate")
        );

        // Requester reviews owner
        Review r2 = reviewService.submitReview(REQUESTER, ex.getId(), 5, "Smooth swap!");
        assertEquals(OWNER, r2.getRevieweeId());

        List<Review> exReviews = reviewService.getReviewsForExchange(ex.getId());
        assertEquals(2, exReviews.size());
        assertEquals(1, reviewService.getReviewsForStudent(OWNER).size());
        assertEquals(1, reviewService.getReviewsForStudent(REQUESTER).size());
    }

    @Test
    @DisplayName("Exchange cancellation before handover restores both SWAP books to AVAILABLE")
    void testCancelExchangeBeforeHandoverRestoresBooks() throws SQLException {
        ExchangeRequest req = requestService.createRequest(REQUESTER, BOOK_TARGET, "SWAP", BOOK_OFFERED, null, "Swap?", "Library");
        Exchange ex = requestService.acceptRequest(req.getId(), OWNER, "Library", "Meet at 2 PM");

        assertEquals("RESERVED", bookDAO.findById(BOOK_TARGET).getStatus());
        assertEquals("RESERVED", bookDAO.findById(BOOK_OFFERED).getStatus());

        Exchange cancelled = exchangeService.cancelExchange(ex.getId(), REQUESTER);
        assertEquals("CANCELLED", cancelled.getStatus());
        assertEquals("AVAILABLE", bookDAO.findById(BOOK_TARGET).getStatus());
        assertEquals("AVAILABLE", bookDAO.findById(BOOK_OFFERED).getStatus());

        // Cannot cancel again
        assertThrows(IllegalStateException.class, () -> exchangeService.cancelExchange(ex.getId(), OWNER));
    }

    @Test
    @DisplayName("Accepting a SWAP request also rejects competing requests targeting the offered book")
    void testSwapAcceptanceRejectsCompetingRequestsOnOfferedBook() throws SQLException {
        TestDatabaseHelper.insertBook(301L, THIRD_STUDENT, "Operating Systems", "Tanenbaum", "SWAP", "AVAILABLE", null);

        ExchangeRequest competingOnOffered = requestService.createRequest(
                THIRD_STUDENT, BOOK_OFFERED, "SWAP", 301L, null, "Want Effective Java!", "Block A"
        );
        ExchangeRequest primarySwap = requestService.createRequest(
                REQUESTER, BOOK_TARGET, "SWAP", BOOK_OFFERED, null, "Swap for DBMS!", "Library"
        );

        requestService.acceptRequest(primarySwap.getId(), OWNER, "Library", "Accepted");

        ExchangeRequest updatedCompeting = requestService.getRequestById(competingOnOffered.getId(), THIRD_STUDENT);
        assertEquals("REJECTED", updatedCompeting.getStatus(),
                "Competing pending request targeting the reserved offered book must be rejected");
    }
}
