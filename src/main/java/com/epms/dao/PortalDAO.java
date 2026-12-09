package com.epms.dao;

import com.epms.exception.DAOException;
import com.epms.model.Goal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/** Persistence contract for portal-specific database operations. */
public interface PortalDAO {
    List<Map<String, Object>> employees(String search) throws DAOException;
    List<Map<String, Object>> teamEmployees(int managerId) throws DAOException;
    List<Map<String, Object>> departments() throws DAOException;
    List<Map<String, Object>> managers() throws DAOException;
    List<Map<String, Object>> cycles() throws DAOException;
    List<Map<String, Object>> openCycles() throws DAOException;
    List<Map<String, Object>> goals(int userId, boolean manager) throws DAOException;
    List<Map<String, Object>> reviews(int userId, boolean manager) throws DAOException;
    List<Map<String, Object>> notifications(int userId) throws DAOException;
    Map<String, Object> report() throws DAOException;
    boolean departmentExists(int departmentId) throws DAOException;
    boolean activeManagerExists(int managerId) throws DAOException;
    boolean activeEmployeeExists(int employeeId) throws DAOException;
    boolean employeeBelongsToManager(int employeeId, int managerId) throws DAOException;
    boolean openCycleExists(int cycleId) throws DAOException;
    void createEmployee(String name, String email, String passwordHash, int departmentId, int managerId) throws DAOException;
    void createDepartment(String name) throws DAOException;
    void createCycle(String name, LocalDate start, LocalDate end) throws DAOException;
    void closeCycle(int id) throws DAOException;
    void createGoal(Goal goal) throws DAOException;
    void updateProgress(int goalId, int employeeId, int progress) throws DAOException;
}
