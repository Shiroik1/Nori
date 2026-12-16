package com.tofudev.nori.database;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class DatabaseConnection{
    private static final String URL = "jdbc:mysql://localhost:3306/nori";
    private static final String USER = "nori_app";

    public static Connection getConnection() throws SQLException{
        //Retrieve the password from the environment variable
        String password = System.getenv("NORI_DB_PASSWORD");

        //Check whether the password has been configured
        if(password==null || password.isBlank()){
            throw new SQLException("NORI_DB_PASSWORD environment variable is not set.");
        }

        //Establish the database connection
        return DriverManager.getConnection(URL, USER, password);
    }
}
