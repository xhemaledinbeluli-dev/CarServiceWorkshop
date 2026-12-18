package com.xhemaledinbeluli.repository;

import com.xhemaledinbeluli.config.DbConnection;
import com.xhemaledinbeluli.model.Make;
import com.xhemaledinbeluli.model.VehicleModel;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** Reads the makes and models for the vehicle form. */
public class MakeRepository {

    public List<Make> findAllMakes() throws SQLException {
        String sql = "SELECT MakeId, Name FROM dbo.Makes ORDER BY Name";
        try (Connection connection = DbConnection.getConnection();
             PreparedStatement query = connection.prepareStatement(sql);
             ResultSet row = query.executeQuery()) {
            List<Make> makes = new ArrayList<>();
            while (row.next()) {
                makes.add(new Make(row.getInt("MakeId"), row.getNString("Name")));
            }
            return makes;
        }
    }

    /** Only the models of one make. */
    public List<VehicleModel> findModels(int makeId) throws SQLException {
        String sql = "SELECT ModelId, MakeId, Name FROM dbo.Models WHERE MakeId = ? ORDER BY Name";
        try (Connection connection = DbConnection.getConnection();
             PreparedStatement query = connection.prepareStatement(sql)) {
            query.setInt(1, makeId);
            try (ResultSet row = query.executeQuery()) {
                List<VehicleModel> models = new ArrayList<>();
                while (row.next()) {
                    models.add(new VehicleModel(row.getInt("ModelId"), row.getInt("MakeId"), row.getNString("Name")));
                }
                return models;
            }
        }
    }
}
