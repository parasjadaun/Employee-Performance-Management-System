package com.epms.dao;

import com.epms.exception.DAOException;
import com.epms.model.*;
import com.epms.util.DBConnection;
import com.epms.util.ConnectionProvider;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/** JDBC implementation for user authentication and administration. */
public class JdbcUserDAO implements UserDAO {
    private static final String COLUMNS = "id,name,email,password_hash,role,department_id,manager_id";
    private final ConnectionProvider connections;

    public JdbcUserDAO() {
        this(DBConnection::getConnection);
    }

    public JdbcUserDAO(ConnectionProvider connections) {
        this.connections = connections;
    }

    @Override public User findByEmail(String email) throws DAOException {
        String sql = "SELECT " + COLUMNS + " FROM users WHERE email=? AND active=true";
        try (Connection c = connections.getConnection(); PreparedStatement p = c.prepareStatement(sql)) {
            p.setString(1, email);
            try (ResultSet r = p.executeQuery()) { return r.next() ? map(r) : null; }
        } catch (SQLException e) { throw new DAOException("Unable to find user", e); }
    }
    @Override public User save(User user) throws DAOException {
        String sql = "INSERT INTO users(name,email,password_hash,role,department_id,manager_id) VALUES(?,?,?,?,?,?)";
        try (Connection c = connections.getConnection();
             PreparedStatement p = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bindUser(p, user);
            if (p.executeUpdate() != 1) throw new SQLException("User insert did not create one row");
            try (ResultSet keys = p.getGeneratedKeys()) {
                if (!keys.next()) throw new SQLException("Database did not return the new user ID");
                user.setId(keys.getInt(1));
            }
            return user;
        } catch (SQLException e) { throw new DAOException("Unable to create user", e); }
    }

    @Override public User findById(Integer id) throws DAOException {
        String sql = "SELECT " + COLUMNS + " FROM users WHERE id=? AND active=true";
        try (Connection c = connections.getConnection(); PreparedStatement p = c.prepareStatement(sql)) {
            p.setInt(1, id);
            try (ResultSet r = p.executeQuery()) { return r.next() ? map(r) : null; }
        } catch (SQLException e) { throw new DAOException("Unable to find user", e); }
    }

    @Override public List<User> findAll() throws DAOException {
        String sql = "SELECT " + COLUMNS + " FROM users WHERE active=true ORDER BY id";
        List<User> users = new ArrayList<>();
        try (Connection c = connections.getConnection(); PreparedStatement p = c.prepareStatement(sql);
             ResultSet r = p.executeQuery()) {
            while (r.next()) users.add(map(r));
            return users;
        } catch (SQLException e) { throw new DAOException("Unable to list users", e); }
    }

    @Override public void update(User user) throws DAOException {
        String sql = "UPDATE users SET name=?,email=?,password_hash=?,role=?,department_id=?,manager_id=? WHERE id=? AND active=true";
        try (Connection c = connections.getConnection(); PreparedStatement p = c.prepareStatement(sql)) {
            bindUser(p, user);
            p.setInt(7, user.getId());
            if (p.executeUpdate() != 1) throw new SQLException("User does not exist or is inactive");
        } catch (SQLException e) { throw new DAOException("Unable to update user", e); }
    }

    @Override public void delete(Integer id) throws DAOException {
        try (Connection c = connections.getConnection();
             PreparedStatement p = c.prepareStatement("UPDATE users SET active=false WHERE id=? AND active=true")) {
            p.setInt(1, id);
            if (p.executeUpdate() != 1) throw new SQLException("User does not exist or is already inactive");
        } catch (SQLException e) { throw new DAOException("Unable to deactivate user", e); }
    }

    private static void bindUser(PreparedStatement p, User user) throws SQLException {
        p.setString(1, user.getName());
        p.setString(2, user.getEmail());
        p.setString(3, user.getPasswordHash());
        p.setString(4, user.getRole());
        p.setObject(5, user.getDepartmentId());
        p.setObject(6, user.getManagerId());
    }
    private User map(ResultSet r) throws SQLException {
        int id = r.getInt("id"); String role = r.getString("role");
        User user = switch (role) {
            case "ADMIN" -> new Admin(id, r.getString("name"), r.getString("email"), r.getString("password_hash"), (Integer) r.getObject("department_id"));
            case "MANAGER" -> new Manager(id, r.getString("name"), r.getString("email"), r.getString("password_hash"), (Integer) r.getObject("department_id"));
            case "EMPLOYEE" -> new Employee(id, r.getString("name"), r.getString("email"), r.getString("password_hash"), (Integer) r.getObject("department_id"));
            default -> throw new SQLException("Unsupported user role: " + role);
        };
        user.setManagerId((Integer) r.getObject("manager_id"));
        return user;
    }
}
