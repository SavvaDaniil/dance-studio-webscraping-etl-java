package org.dancestudioparser.load;

import org.dancestudioparser.shared.config.DatabaseConfiguration;
import org.dancestudioparser.shared.model.load.*;
import org.dancestudioparser.shared.model.stage.Price;
import org.dancestudioparser.shared.repository.*;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Collection;
import java.util.List;

public class DatabaseLoader {

    private final DatabaseConfiguration configuration;
    private final StyleRepository styleRepository;
    private final TeacherRepository teacherRepository;
    private final BranchRepository branchRepository;
    private final LevelRepository levelRepository;
    private final PriceRepository priceRepository;
    private final ScheduleRepository scheduleRepository;
    private final WorkshopRepository workshopRepository;


    public DatabaseLoader(DatabaseConfiguration configuration) {
        this.configuration = configuration;
        this.styleRepository = new StyleRepository();
        this.teacherRepository = new TeacherRepository();
        this.branchRepository = new BranchRepository();
        this.levelRepository = new LevelRepository();
        this.priceRepository = new PriceRepository();
        this.scheduleRepository = new ScheduleRepository();
        this.workshopRepository = new WorkshopRepository();
    }

    public Connection getConnection() throws SQLException {
        return DriverManager.getConnection(
                configuration.getUrl(),
                configuration.getUsername(),
                configuration.getPassword()
        );
    }

    public void load(
            List<Price> prices,
            Collection<Teacher> teachers,
            Collection<Style> styles,
            Collection<Branch> branches,
            Collection<Level> levels,
            List<LoadWorkshop> workshops,
            List<LoadSchedule> schedules
    ) throws SQLException {

        try (Connection connection = getConnection()) {

            connection.setAutoCommit(false);

            try {
                truncateTables(connection);

                this.priceRepository.insertList(connection, prices);
                this.teacherRepository.insertList(connection, teachers);
                this.styleRepository.insertList(connection, styles);
                this.branchRepository.insertList(connection, branches);
                this.levelRepository.insertList(connection, levels);
                this.workshopRepository.insertList(connection, workshops);
                this.scheduleRepository.insertList(connection, schedules);

                connection.commit();

            } catch (Exception e) {
                try {
                    connection.rollback();
                } catch (SQLException rollbackException) {
                    e.addSuppressed(rollbackException);
                }
                throw e;
            }
        }
    }

    private void truncateTables(Connection connection) throws SQLException {

        try (Statement statement = connection.createStatement()) {
            statement.executeUpdate("""
            TRUNCATE TABLE
                mdcnrg_prices,
                mdcnrg_styles,
                mdcnrg_teachers,
                mdcnrg_branches,
                mdcnrg_levels,
                mdcnrg_workshops,
                mdcnrg_schedules
            CASCADE
            """);
        }
    }
}
