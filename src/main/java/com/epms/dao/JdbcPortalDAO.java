package com.epms.dao;

import com.epms.exception.DAOException;
import com.epms.model.Goal;
import com.epms.util.ConnectionProvider;
import com.epms.util.DBConnection;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** JDBC persistence adapter for portal data; SQL stays outside business services. */
public class JdbcPortalDAO implements PortalDAO {
    private final ConnectionProvider connections;

    public JdbcPortalDAO() {
        this(DBConnection::getConnection);
    }

    public JdbcPortalDAO(ConnectionProvider connections) {
        this.connections = connections;
    }

    @Override public List<Map<String, Object>> employees(String search) throws DAOException {
        return query("SELECT u.id,u.name,u.email,u.role,u.department_id,d.name department,m.name manager " +
                "FROM users u LEFT JOIN departments d ON d.id=u.department_id LEFT JOIN users m ON m.id=u.manager_id " +
                "WHERE u.role='EMPLOYEE' AND u.active=true AND lower(u.name) LIKE lower(?) ORDER BY u.name",
                "%" + (search == null ? "" : search.trim()) + "%");
    }

    @Override public List<Map<String, Object>> teamEmployees(int managerId) throws DAOException {
        return query("SELECT id,name,email FROM users WHERE role='EMPLOYEE' AND active=true AND manager_id=? ORDER BY name", managerId);
    }

    @Override public List<Map<String, Object>> departments() throws DAOException {
        return query("SELECT d.id,d.name,COUNT(u.id) employee_count FROM departments d " +
                "LEFT JOIN users u ON u.department_id=d.id AND u.role='EMPLOYEE' AND u.active=true " +
                "GROUP BY d.id,d.name ORDER BY d.name");
    }

    @Override public List<Map<String, Object>> managers() throws DAOException {
        return query("SELECT id,name,email FROM users WHERE role='MANAGER' AND active=true ORDER BY name");
    }

    @Override public List<Map<String, Object>> cycles() throws DAOException {
        return query("SELECT id,name,start_date,end_date,status FROM review_cycles ORDER BY start_date DESC");
    }

    @Override public List<Map<String, Object>> openCycles() throws DAOException {
        return query("SELECT id,name,start_date,end_date FROM review_cycles WHERE status='OPEN' ORDER BY start_date DESC");
    }

    @Override public List<Map<String, Object>> goals(int userId, boolean manager) throws DAOException {
        String sql = manager
                ? "SELECT g.*,u.name employee_name FROM goals g JOIN users u ON u.id=g.employee_id WHERE g.manager_id=? ORDER BY g.due_date"
                : "SELECT g.*,u.name employee_name FROM goals g JOIN users u ON u.id=g.employee_id WHERE g.employee_id=? ORDER BY g.due_date";
        return query(sql, userId);
    }

    @Override public List<Map<String, Object>> reviews(int userId, boolean manager) throws DAOException {
        String sql = manager
                ? "SELECT r.*,u.name employee_name,c.name cycle_name FROM reviews r JOIN users u ON u.id=r.employee_id JOIN review_cycles c ON c.id=r.cycle_id WHERE r.reviewer_id=? ORDER BY r.created_at DESC"
                : "SELECT r.*,u.name reviewer_name,c.name cycle_name FROM reviews r JOIN users u ON u.id=r.reviewer_id JOIN review_cycles c ON c.id=r.cycle_id WHERE r.employee_id=? ORDER BY r.created_at DESC";
        return query(sql, userId);
    }

    @Override public List<Map<String, Object>> notifications(int userId) throws DAOException {
        return query("SELECT id,message,is_read,created_at FROM notifications WHERE user_id=? ORDER BY created_at DESC", userId);
    }

    @Override public Map<String, Object> report() throws DAOException {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("departmentAverages", query("SELECT d.name,COALESCE(ROUND(AVG(r.rating)::numeric,2),0) average " +
                "FROM departments d LEFT JOIN users u ON u.department_id=d.id LEFT JOIN reviews r ON r.employee_id=u.id " +
                "GROUP BY d.name ORDER BY d.name"));
        result.put("completion", query("SELECT d.name,COALESCE(ROUND(AVG(g.progress)::numeric,2),0) completion " +
                "FROM departments d LEFT JOIN users u ON u.department_id=d.id LEFT JOIN goals g ON g.employee_id=u.id " +
                "GROUP BY d.name ORDER BY d.name"));
        result.put("distribution", query("SELECT rating,COUNT(*) count FROM reviews GROUP BY rating ORDER BY rating"));
        result.put("topPerformers", query("SELECT u.name,ROUND(AVG(r.rating)::numeric,2) average FROM users u " +
                "JOIN reviews r ON r.employee_id=u.id GROUP BY u.name ORDER BY average DESC LIMIT 5"));
        return result;
    }

    @Override public boolean departmentExists(int id) throws DAOException {
        return exists("SELECT 1 FROM departments WHERE id=?", id);
    }

    @Override public boolean activeManagerExists(int id) throws DAOException {
        return exists("SELECT 1 FROM users WHERE id=? AND role='MANAGER' AND active=true", id);
    }

    @Override public boolean activeEmployeeExists(int id) throws DAOException {
        return exists("SELECT 1 FROM users WHERE id=? AND role='EMPLOYEE' AND active=true", id);
    }

    @Override public boolean employeeBelongsToManager(int employeeId, int managerId) throws DAOException {
        return exists("SELECT 1 FROM users WHERE id=? AND role='EMPLOYEE' AND manager_id=? AND active=true", employeeId, managerId);
    }

    @Override public boolean openCycleExists(int id) throws DAOException {
        return exists("SELECT 1 FROM review_cycles WHERE id=? AND status='OPEN'", id);
    }

    @Override public void createEmployee(String name, String email, String passwordHash, int departmentId, int managerId)
            throws DAOException {
        int created = execute("INSERT INTO users(name,email,password_hash,role,department_id,manager_id) " +
                        "SELECT ?,?,?,'EMPLOYEE',?,? WHERE EXISTS (SELECT 1 FROM departments WHERE id=?) " +
                        "AND EXISTS (SELECT 1 FROM users WHERE id=? AND role='MANAGER' AND active=true)",
                name, email, passwordHash, departmentId, managerId, departmentId, managerId);
        if (created != 1) throw new DAOException("Department or manager is no longer valid.", null);
    }

    @Override public void createDepartment(String name) throws DAOException {
        execute("INSERT INTO departments(name) VALUES(?) ON CONFLICT (name) DO NOTHING", name);
    }

    @Override public void createCycle(String name, LocalDate start, LocalDate end) throws DAOException {
        execute("INSERT INTO review_cycles(name,start_date,end_date,status) VALUES(?,?,?,'OPEN')", name, start, end);
    }

    @Override public void closeCycle(int id) throws DAOException {
        execute("UPDATE review_cycles SET status='CLOSED' WHERE id=?", id);
    }

    @Override public void createGoal(Goal goal) throws DAOException {
        int created = execute("INSERT INTO goals(employee_id,manager_id,title,description,weight,due_date,progress) " +
                        "SELECT ?,?,?,?,?,?,0 FROM users WHERE id=? AND role='EMPLOYEE' AND active=true AND manager_id=?",
                goal.getEmployeeId(), goal.getManagerId(), goal.getTitle(), goal.getDescription(), goal.getWeight(),
                goal.getDueDate(), goal.getEmployeeId(), goal.getManagerId());
        if (created != 1) throw new DAOException("Employee is no longer assigned to this manager.", null);
    }

    @Override public void updateProgress(int goalId, int employeeId, int progress) throws DAOException {
        int changed = execute("UPDATE goals SET progress=? WHERE id=? AND employee_id=?", progress, goalId, employeeId);
        if (changed != 1) throw new DAOException("Goal not found for the authenticated employee.", null);
    }

    private List<Map<String, Object>> query(String sql, Object... params) throws DAOException {
        List<Map<String, Object>> rows = new ArrayList<>();
        try (Connection c = connections.getConnection(); PreparedStatement p = c.prepareStatement(sql)) {
            bind(p, params);
            try (ResultSet r = p.executeQuery()) { while (r.next()) rows.add(row(r)); }
            return rows;
        } catch (SQLException e) { throw new DAOException("Unable to load portal data", e); }
    }

    private boolean exists(String sql, Object... params) throws DAOException {
        try (Connection c = connections.getConnection(); PreparedStatement p = c.prepareStatement(sql)) {
            bind(p, params);
            try (ResultSet r = p.executeQuery()) { return r.next(); }
        } catch (SQLException e) { throw new DAOException("Unable to validate portal data", e); }
    }

    private int execute(String sql, Object... params) throws DAOException {
        try (Connection c = connections.getConnection(); PreparedStatement p = c.prepareStatement(sql)) {
            bind(p, params);
            return p.executeUpdate();
        } catch (SQLException e) { throw new DAOException("Unable to save portal data", e); }
    }

    private static void bind(PreparedStatement p, Object[] params) throws SQLException {
        for (int i = 0; i < params.length; i++) p.setObject(i + 1, params[i]);
    }

    private static Map<String, Object> row(ResultSet r) throws SQLException {
        Map<String, Object> row = new LinkedHashMap<>();
        ResultSetMetaData meta = r.getMetaData();
        for (int i = 1; i <= meta.getColumnCount(); i++) row.put(meta.getColumnLabel(i), r.getObject(i));
        return row;
    }
}
