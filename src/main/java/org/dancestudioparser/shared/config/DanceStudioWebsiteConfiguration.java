package org.dancestudioparser.shared.config;

import io.github.cdimascio.dotenv.Dotenv;


public class DanceStudioWebsiteConfiguration {

    private String baseUrl;

    public DanceStudioWebsiteConfiguration()  {
        Dotenv dotenv = Dotenv.load();
        this.baseUrl = dotenv.get("BASE_URL");
        if(this.baseUrl == null || this.baseUrl.isBlank()){
            throw new IllegalStateException("BASE_URL is empty");
        }
        this.baseUrl = this.baseUrl.replaceAll("/+$", "");
    }

    public String getBaseUrl() {
        return baseUrl;
    }
}
