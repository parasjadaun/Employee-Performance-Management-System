package com.epms.dao;

import com.epms.exception.DAOException;
import com.epms.model.Review;
import com.epms.util.ConnectionProvider;
import com.epms.util.DBConnection;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

/** JDBC adapter that atomically stores a review and its employee notification. */
public class JdbcReviewDAO implements ReviewDAO {
    private final ConnectionProvider connections;

    public JdbcReviewDAO() {
        this(DBConnection::getConnection);
    }

    public JdbcReviewDAO(ConnectionProvider connections) {
        this.connections = connections;
    }

    @Override
    public void submit(Review review, String notification) throws DAOException {
        String insertReview = "INSERT INTO reviews(cycle_id,employee_id,reviewer_id,rating,comments,strengths,improvements,type) " +
                "SELECT ?,?,?,?,?,?,?,? WHERE EXISTS (SELECT 1 FROM review_cycles c WHERE c.id=? AND c.status='OPEN') " +
                "AND EXISTS (SELECT 1 FROM users u WHERE u.id=? AND u.role='EMPLOYEE' AND u.active=true " +
                "AND ((?='MANAGER' AND u.manager_id=? AND EXISTS " +
                "(SELECT 1 FROM users m WHERE m.id=? AND m.role='MANAGER' AND m.active=true)) " +
                "OR (?='SELF' AND u.id=?)))";
        try (Connection connection = connections.getConnection()) {
            connection.setAutoCommit(false);
            try (PreparedStatement reviewStatement = connection.prepareStatement(insertReview);
                 PreparedStatement notificationStatement = connection.prepareStatement(
                         "INSERT INTO notifications(user_id,message) VALUES(?,?)")) {
                reviewStatement.setInt(1, review.getCycleId());
                reviewStatement.setInt(2, review.getEmployeeId());
                reviewStatement.setInt(3, review.getReviewerId());
                reviewStatement.setInt(4, review.getRating());
                reviewStatement.setString(5, review.getComments());
                reviewStatement.setString(6, review.getStrengths());
                reviewStatement.setString(7, review.getImprovements());
                reviewStatement.setString(8, review.getType());
                reviewStatement.setInt(9, review.getCycleId());
                reviewStatement.setInt(10, review.getEmployeeId());
                reviewStatement.setString(11, review.getType());
                reviewStatement.setInt(12, review.getReviewerId());
                reviewStatement.setInt(13, review.getReviewerId());
                reviewStatement.setString(14, review.getType());
                reviewStatement.setInt(15, review.getReviewerId());
                if (reviewStatement.executeUpdate() != 1) {
                    throw new SQLException("Review target or cycle is not valid for this reviewer");
                }

                notificationStatement.setInt(1, review.getEmployeeId());
                notificationStatement.setString(2, notification);
                notificationStatement.executeUpdate();
                connection.commit();
            } catch (SQLException failure) {
                rollback(connection, failure);
                throw failure;
            }
        } catch (SQLException e) {
            throw new DAOException("Unable to submit review", e);
        }
    }

    private static void rollback(Connection connection, SQLException failure) {
        try {
            connection.rollback();
        } catch (SQLException rollbackFailure) {
            failure.addSuppressed(rollbackFailure);
        }
    }
}
