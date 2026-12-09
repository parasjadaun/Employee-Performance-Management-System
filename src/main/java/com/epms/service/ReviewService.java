package com.epms.service;

import com.epms.dao.JdbcReviewDAO;
import com.epms.dao.ReviewDAO;
import com.epms.exception.DAOException;
import com.epms.exception.InvalidRatingException;
import com.epms.model.Review;

/** Validates review rules and delegates atomic persistence to a review DAO. */
public class ReviewService {
    private final ReviewDAO reviewDAO;

    public ReviewService() {
        this(new JdbcReviewDAO());
    }

    public ReviewService(ReviewDAO reviewDAO) {
        this.reviewDAO = reviewDAO;
    }

    /** Saves a valid review and its notification atomically. */
    public void submitReview(Review review, String notification) throws DAOException, InvalidRatingException {
        if (review.getRating() < 1 || review.getRating() > 5) {
            throw new InvalidRatingException("Rating must be between 1 and 5.");
        }
        reviewDAO.submit(review, notification);
    }
}
