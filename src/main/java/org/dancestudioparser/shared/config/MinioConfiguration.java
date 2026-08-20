package org.dancestudioparser.shared.config;

import io.github.cdimascio.dotenv.Dotenv;
import io.minio.errors.*;

import java.io.IOException;

public class MinioConfiguration {

    private final String endpoint;
    private final String accessKey;
    private final String secretKey;
    private final String bucketName;

    public MinioConfiguration() throws IOException {
        Dotenv dotenv = Dotenv.load();

        this.endpoint = require(dotenv.get("MINIO_ENDPOINT"), "MINIO_ENDPOINT");
        this.accessKey = require(dotenv.get("MINIO_ACCESS_KEY"), "MINIO_ACCESS_KEY");
        this.secretKey = require(dotenv.get("MINIO_SECRET_KEY"), "MINIO_SECRET_KEY");
        this.bucketName = require(dotenv.get("MINIO_BUCKET_NAME"), "MINIO_BUCKET_NAME");
    }

    private String require(String value, String name) throws IOException {
        if (value == null || value.isBlank()) {
            throw new IOException(name + " is empty");
        }
        return value;
    }

    public String getEndpoint() {
        return endpoint;
    }

    public String getAccessKey() {
        return accessKey;
    }

    public String getSecretKey() {
        return secretKey;
    }

    public String getBucketName() {
        return bucketName;
    }

}
