package com.epms.service;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertFalse;

import com.epms.dao.ReviewDAO;
import com.epms.exception.InvalidRatingException;
import com.epms.model.Review;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.Test;

/** Tests review rating validation before persistence is invoked. */
class ReviewServiceTest {
    @Test
    void rejectsOutOfRangeRatingsBeforeCallingDao() {
        AtomicBoolean persisted = new AtomicBoolean();
        ReviewDAO reviewDAO = (review, notification) -> persisted.set(true);
        ReviewService service = new ReviewService(reviewDAO);

        assertThrows(InvalidRatingException.class,
                () -> service.submitReview(new Review(1, 2, 3, 6, "", "", "", "MANAGER"), "Review"));
        assertFalse(persisted.get());
    }
}
