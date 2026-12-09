package com.epms.dao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.epms.exception.DAOException;
import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Integration tests for role-scoped team data and employee-owned goal updates. */
class JdbcPortalDAOTest {
    private JdbcPortalDAO portalDAO;

    @BeforeEach
    void setUp() throws Exception {
        JdbcDataSource dataSource = new JdbcDataSource();
        dataSource.setURL("jdbc:h2:mem:portal-" + System.nanoTime() + ";DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE");
        try (var connection = dataSource.getConnection(); var statement = connection.createStatement()) {
            statement.execute("CREATE TABLE departments (id INTEGER PRIMARY KEY, name VARCHAR(100))");
            statement.execute("CREATE TABLE users (id INTEGER PRIMARY KEY, name VARCHAR(120), email VARCHAR(160), " +
                    "role VARCHAR(20), department_id INTEGER, manager_id INTEGER, active BOOLEAN DEFAULT TRUE)");
            statement.execute("CREATE TABLE goals (id INTEGER PRIMARY KEY, employee_id INTEGER, manager_id INTEGER, " +
                    "title VARCHAR(160), description CLOB, weight DECIMAL(5,2), due_date DATE, progress INTEGER DEFAULT 0)");
            statement.execute("INSERT INTO users(id,name,email,role,manager_id) VALUES" +
                    "(1,'Manager One','manager1@test','MANAGER',NULL)," +
                    "(2,'Manager Two','manager2@test','MANAGER',NULL)," +
                    "(11,'Employee One','employee1@test','EMPLOYEE',1)," +
                    "(12,'Employee Two','employee2@test','EMPLOYEE',2)");
            statement.execute("INSERT INTO goals(id,employee_id,manager_id,title,weight,due_date,progress) " +
                    "VALUES(101,11,1,'Goal One',50,CURRENT_DATE,0)");
        }
        portalDAO = new JdbcPortalDAO(dataSource::getConnection);
    }

    @Test
    void managerReadsOnlyTheirTeamAndEmployeeOnlyUpdatesTheirOwnGoal() throws Exception {
        assertEquals(1, portalDAO.teamEmployees(1).size());
        assertEquals("Employee One", portalDAO.teamEmployees(1).get(0).get("name"));
        assertEquals(1, portalDAO.goals(11, false).size());
        assertEquals(1, portalDAO.goals(1, true).size());

        assertThrows(DAOException.class, () -> portalDAO.updateProgress(101, 12, 75));
        portalDAO.updateProgress(101, 11, 75);
        assertEquals(75, portalDAO.goals(11, false).get(0).get("progress"));
    }
}
