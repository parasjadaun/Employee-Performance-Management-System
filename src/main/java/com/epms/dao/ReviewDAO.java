package com.epms.dao;

import com.epms.exception.DAOException;
import com.epms.model.Review;

/** Persistence contract for atomic review submission. */
public interface ReviewDAO {
    void submit(Review review, String notification) throws DAOException;
}
