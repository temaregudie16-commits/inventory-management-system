package com.university.inventory.client.config;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AppConfig {
    private String apiBaseUrl = "http://localhost:8080/api";
    private int connectTimeout = 10000;
    private int readTimeout = 30000;
    private boolean autoLogin = false;
    private String rememberedUsername = "";
    private Theme theme = Theme.LIGHT;
    private Language language = Language.ENGLISH;

    public enum Theme {
        LIGHT, DARK, SYSTEM
    }

    public enum Language {
        ENGLISH, SPANISH, FRENCH
    }
}