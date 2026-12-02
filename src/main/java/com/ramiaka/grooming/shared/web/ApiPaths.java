package com.ramiaka.grooming.shared.web;

public final class ApiPaths {

    public static final String API_V1 = "/api/v1";
    public static final String SYSTEM_PING = API_V1 + "/system/ping";
    public static final String AUTH = API_V1 + "/auth";
    public static final String USERS_ME = API_V1 + "/users/me";
    public static final String CLIENTS = API_V1 + "/clients";
    public static final String PETS = API_V1 + "/pets";
    public static final String CATALOGS = API_V1 + "/catalogs";
    public static final String APPOINTMENTS = API_V1 + "/appointments";
    public static final String ADMISSIONS = API_V1 + "/admissions";
    public static final String GROOMING_SESSIONS = API_V1 + "/grooming-sessions";
    public static final String DISCHARGES = API_V1 + "/discharges";
    public static final String GOOGLE_CALENDAR = API_V1 + "/integrations/google-calendar";

    private ApiPaths() {}
}
