package org.dancestudioparser.shared.repository;

import org.dancestudioparser.shared.model.load.Branch;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.Collection;

public class BranchRepository {

    private final static String TABLE_NAME = "ds_example_branches";

    public void insertList(Connection connection, Collection<Branch> branches) throws SQLException {
        String sql = "INSERT INTO " + TABLE_NAME + " (id, name) VALUES (?, ?)";

        try (
                //Connection connection = this.databaseLoader.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)
        ) {

            for (Branch branch : branches) {
                statement.setInt(1, branch.getId());
                statement.setString(2, branch.getName());

                statement.addBatch();
            }

            statement.executeBatch();
        }
    }
}
