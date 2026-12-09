package com.epms.service;

import static org.junit.jupiter.api.Assertions.assertThrows;

import com.epms.dao.PortalDAO;
import com.epms.exception.DAOException;
import com.epms.model.Goal;
import com.epms.model.Review;
import java.lang.reflect.Proxy;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;
import org.junit.jupiter.api.Test;

/** Unit tests for team ownership and self-assessment authorization rules. */
class PortalServiceAuthorizationTest {
    @Test
    void managerCannotAssignGoalOutsideTheirTeam() {
        PortalService service = new PortalService(portalDAO((method, args) -> {
            if ("activeEmployeeExists".equals(method)) return true;
            if ("employeeBelongsToManager".equals(method)) return false;
            return defaultValue(method);
        }));
        Goal goal = new Goal();
        goal.setEmployeeId(99);
        goal.setManagerId(3);
        goal.setTitle("Goal");
        goal.setWeight(20);
        goal.setDueDate(LocalDate.now().plusDays(7));

        assertThrows(DAOException.class, () -> service.createGoal(goal));
    }

    @Test
    void employeeCannotSubmitSelfAssessmentForAnotherUser() {
        PortalService service = new PortalService(portalDAO((method, args) -> {
            if ("activeEmployeeExists".equals(method) || "openCycleExists".equals(method)) return true;
            return defaultValue(method);
        }));
        Review review = new Review(1, 21, 22, 4, "", "", "", "SELF");

        assertThrows(DAOException.class, () -> service.saveReview(review, "Review submitted"));
    }

    @Test
    void managerCannotReviewAnEmployeeOutsideTheirTeam() {
        PortalService service = new PortalService(portalDAO((method, args) -> {
            if ("activeEmployeeExists".equals(method) || "openCycleExists".equals(method)) return true;
            if ("employeeBelongsToManager".equals(method)) return false;
            return defaultValue(method);
        }));
        Review review = new Review(1, 21, 22, 4, "", "", "", "MANAGER");

        assertThrows(DAOException.class, () -> service.saveReview(review, "Review submitted"));
    }

    @Test
    void employeeCreationRejectsUnknownManager() {
        PortalService service = new PortalService(portalDAO((method, args) -> {
            if ("departmentExists".equals(method)) return true;
            if ("activeManagerExists".equals(method)) return false;
            return defaultValue(method);
        }));

        assertThrows(DAOException.class,
                () -> service.createEmployee("A User", "user@example.test", "hash", 2, 99));
    }

    private static PortalDAO portalDAO(BiFunction<String, Object[], Object> handler) {
        return (PortalDAO) Proxy.newProxyInstance(PortalDAO.class.getClassLoader(),
                new Class<?>[]{PortalDAO.class}, (proxy, method, args) -> handler.apply(method.getName(), args));
    }

    private static Object defaultValue(String method) {
        if ("departmentExists".equals(method) || "activeManagerExists".equals(method)
                || "activeEmployeeExists".equals(method) || "employeeBelongsToManager".equals(method)
                || "openCycleExists".equals(method)) return false;
        if ("employees".equals(method) || "teamEmployees".equals(method) || "departments".equals(method)
                || "managers".equals(method) || "cycles".equals(method) || "openCycles".equals(method)
                || "goals".equals(method) || "reviews".equals(method) || "notifications".equals(method)) return List.of();
        if ("report".equals(method)) return Map.of();
        return null;
    }
}
