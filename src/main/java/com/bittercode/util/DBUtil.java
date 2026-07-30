package com.bittercode.util;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

import com.bittercode.constant.ResponseCode;
import com.bittercode.model.StoreException;

public class DBUtil {

    private static Connection connection;
    
    // Azure-recommended timeout values for cloud environments (in milliseconds)
    private static final int CONNECTION_TIMEOUT_MS = 30000; // 30 seconds
    private static final int SOCKET_TIMEOUT_MS = 60000; // 60 seconds
    private static final int LOGIN_TIMEOUT_SECONDS = 30; // 30 seconds

    static {

        try {

            Class.forName(DatabaseConfig.DRIVER_NAME);
            
            // Configure connection properties with Azure-recommended timeouts
            Properties connectionProps = new Properties();
            connectionProps.setProperty("user", DatabaseConfig.DB_USER_NAME);
            connectionProps.setProperty("password", DatabaseConfig.DB_PASSWORD);
            
            // Set connection timeout to prevent indefinite hanging
            // This is critical in cloud environments with variable network latency
            connectionProps.setProperty("connectTimeout", String.valueOf(CONNECTION_TIMEOUT_MS));
            
            // Set socket timeout for read operations
            // Prevents connections from hanging on slow or unresponsive database servers
            connectionProps.setProperty("socketTimeout", String.valueOf(SOCKET_TIMEOUT_MS));
            
            // Set login timeout at DriverManager level (applies to all drivers)
            DriverManager.setLoginTimeout(LOGIN_TIMEOUT_SECONDS);
            
            // Create connection with timeout properties
            connection = DriverManager.getConnection(DatabaseConfig.getConnectionString(), connectionProps);
            
        } catch (SQLException | ClassNotFoundException e) {

            e.printStackTrace();

        }

    }// End of static block

    public static Connection getConnection() throws StoreException {

        if (connection == null) {
            throw new StoreException(ResponseCode.DATABASE_CONNECTION_FAILURE);
        }

        return connection;
    }

}
