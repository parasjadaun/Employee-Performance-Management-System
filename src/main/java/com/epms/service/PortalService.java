package com.epms.service;

import com.epms.dao.JdbcPortalDAO;
import com.epms.dao.PortalDAO;
import com.epms.exception.DAOException;
import com.epms.exception.InvalidRatingException;
import com.epms.model.Goal;
import com.epms.model.Review;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/** Business operations and authorization checks for portal workflows. */
public class PortalService {
    private final PortalDAO portalDAO;

    public PortalService() {
        this(new JdbcPortalDAO());
    }

    public PortalService(PortalDAO portalDAO) {
        this.portalDAO = portalDAO;
    }

    /** Loads employees, optionally filtered by name. */
    public List<Map<String, Object>> employees(String search) throws DAOException {
        return portalDAO.employees(search);
    }

    /** Loads employees assigned to a specific manager. */
    public List<Map<String, Object>> teamEmployees(int managerId) throws DAOException {
        return portalDAO.teamEmployees(managerId);
    }

    /** Loads departments and employee counts. */
    public List<Map<String, Object>> departments() throws DAOException {
        return portalDAO.departments();
    }

    /** Loads active managers for assignment selectors. */
    public List<Map<String, Object>> managers() throws DAOException {
        return portalDAO.managers();
    }

    /** Loads review cycles. */
    public List<Map<String, Object>> cycles() throws DAOException {
        return portalDAO.cycles();
    }

    /** Loads currently open review cycles. */
    public List<Map<String, Object>> openCycles() throws DAOException {
        return portalDAO.openCycles();
    }

    /** Loads goals for an employee or a manager's team. */
    public List<Map<String, Object>> goals(int userId, boolean manager) throws DAOException {
        return portalDAO.goals(userId, manager);
    }

    /** Loads reviews for an employee or a manager's team. */
    public List<Map<String, Object>> reviews(int userId, boolean manager) throws DAOException {
        return portalDAO.reviews(userId, manager);
    }

    /** Loads notifications for a user. */
    public List<Map<String, Object>> notifications(int userId) throws DAOException {
        return portalDAO.notifications(userId);
    }

    /** Creates an employee after validating selected department and manager. */
    public void createEmployee(String name, String email, String passwordHash, int departmentId, int managerId)
            throws DAOException {
        if (!portalDAO.departmentExists(departmentId)) {
            throw new DAOException("The selected department does not exist.", null);
        }
        if (!portalDAO.activeManagerExists(managerId)) {
            throw new DAOException("The selected manager is not valid.", null);
        }
        portalDAO.createEmployee(name, email, passwordHash, departmentId, managerId);
    }

    /** Creates a department. */
    public void createDepartment(String name) throws DAOException {
        portalDAO.createDepartment(name);
    }

    /** Creates a review cycle with valid date range. */
    public void createCycle(String name, LocalDate start, LocalDate end) throws DAOException {
        if (start == null || end == null || end.isBefore(start)) {
            throw new DAOException("Review cycle end date must be on or after the start date.", null);
        }
        portalDAO.createCycle(name, start, end);
    }

    /** Closes an existing review cycle. */
    public void closeCycle(int id) throws DAOException {
        portalDAO.closeCycle(id);
    }

    /** Creates a goal only for an active employee assigned to this manager. */
    public void createGoal(Goal goal) throws DAOException {
        if (!portalDAO.activeEmployeeExists(goal.getEmployeeId())) {
            throw new DAOException("The selected employee is not valid.", null);
        }
        if (!portalDAO.employeeBelongsToManager(goal.getEmployeeId(), goal.getManagerId())) {
            throw new DAOException("You can only assign goals to employees on your team.", null);
        }
        portalDAO.createGoal(goal);
    }

    /** Updates progress only when the goal belongs to the authenticated employee. */
    public void updateProgress(int goalId, int employeeId, int progress) throws DAOException {
        if (progress < 0 || progress > 100) {
            throw new DAOException("Goal progress must be between 0 and 100.", null);
        }
        portalDAO.updateProgress(goalId, employeeId, progress);
    }

    /** Validates reviewer ownership and persists a review transactionally. */
    public void saveReview(Review review, String notification) throws DAOException, InvalidRatingException {
        if (!portalDAO.activeEmployeeExists(review.getEmployeeId())) {
            throw new DAOException("The selected employee is not valid.", null);
        }
        if (!portalDAO.openCycleExists(review.getCycleId())) {
            throw new DAOException("The selected review cycle is not open.", null);
        }
        if ("MANAGER".equals(review.getType())
                && !portalDAO.employeeBelongsToManager(review.getEmployeeId(), review.getReviewerId())) {
            throw new DAOException("You can only review employees on your team.", null);
        }
        if ("SELF".equals(review.getType()) && review.getEmployeeId() != review.getReviewerId()) {
            throw new DAOException("A self-assessment must belong to the signed-in employee.", null);
        }
        new ReviewService().submitReview(review, notification);
    }

    /** Builds report metrics through the persistence adapter. */
    public Map<String, Object> report() throws DAOException {
        return portalDAO.report();
    }
}
