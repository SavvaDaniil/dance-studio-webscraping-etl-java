package org.dancestudioparser.shared.config;

import io.github.cdimascio.dotenv.Dotenv;

import java.io.IOException;

public class DatabaseConfiguration {

    private final String url;
    private final String username;
    private final String password;

    public DatabaseConfiguration() throws IOException {
        Dotenv dotenv = Dotenv.load();

        this.url = dotenv.get("DATABASE_URL");
        this.username = dotenv.get("DATABASE_USERNAME");
        this.password = dotenv.get("DATABASE_PASSWORD");

        if (url == null || username == null || password == null) {
            throw new IOException("Database configuration is wrong");
        }
    }

    public String getUrl() {
        return url;
    }

    public String getUsername() {
        return username;
    }

    public String getPassword() {
        return password;
    }
}
