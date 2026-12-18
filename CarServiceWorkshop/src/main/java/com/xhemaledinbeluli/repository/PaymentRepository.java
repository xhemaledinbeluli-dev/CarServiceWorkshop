package com.xhemaledinbeluli.repository;

import com.xhemaledinbeluli.config.DbConnection;
import com.xhemaledinbeluli.model.PaymentMethod;

import java.math.BigDecimal;
import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.SQLException;

/** Database access for payments. */
public class PaymentRepository {

    /** Saves a payment. The procedure also closes the order when nothing is left to pay. */
    public void record(int serviceOrderId, BigDecimal amount, PaymentMethod method, int receivedById)
            throws SQLException {
        try (Connection connection = DbConnection.getConnection();
             CallableStatement call = connection.prepareCall("{call dbo.usp_Payment_Record(?, ?, ?, ?)}")) {
            call.setInt(1, serviceOrderId);
            call.setBigDecimal(2, amount);
            call.setNString(3, method.getDatabaseValue());
            call.setInt(4, receivedById);
            call.execute();
        }
    }
}
