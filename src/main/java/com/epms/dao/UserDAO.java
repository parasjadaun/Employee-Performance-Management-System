package com.epms.dao;
import com.epms.exception.DAOException;
import com.epms.model.User;

/** User persistence operations, including authentication lookup. */
public interface UserDAO extends GenericDAO<User, Integer> {
    User findByEmail(String email) throws DAOException;
}
