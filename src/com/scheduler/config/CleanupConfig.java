package com.scheduler.config;

import java.io.File;
















public class CleanupConfig {




    public static final String DEFAULT_LOG_DIRECTORY = "." + File.separator + "logs";


    public static final int DEFAULT_RETENTION_DAYS = 7;


    public static final int DEFAULT_EXECUTION_HOUR = 2;


    public static final int DEFAULT_EXECUTION_MINUTE = 0;


    public static final String DEFAULT_LOG_EXTENSION = ".log";



    private final String logDirectory;
    private final int retentionDays;
    private final int executionHour;
    private final int executionMinute;
    private final String logExtension;






    public CleanupConfig() {
        this(DEFAULT_LOG_DIRECTORY, DEFAULT_RETENTION_DAYS, DEFAULT_EXECUTION_HOUR,
                DEFAULT_EXECUTION_MINUTE, DEFAULT_LOG_EXTENSION);
    }








    public CleanupConfig(String logDirectory, int retentionDays, int executionHour) {
        this(logDirectory, retentionDays, executionHour, DEFAULT_EXECUTION_MINUTE, DEFAULT_LOG_EXTENSION);
    }











    public CleanupConfig(String logDirectory, int retentionDays, int executionHour,
                         int executionMinute, String logExtension) {

        if (logDirectory == null || logDirectory.trim().isEmpty()) {
            throw new IllegalArgumentException("[CONFIG ERROR] logDirectory không được để trống.");
        }
        if (retentionDays <= 0) {
            throw new IllegalArgumentException("[CONFIG ERROR] retentionDays phải lớn hơn 0. Giá trị nhận: " + retentionDays);
        }
        if (executionHour < 0 || executionHour > 23) {
            throw new IllegalArgumentException("[CONFIG ERROR] executionHour phải trong khoảng 0-23. Giá trị nhận: " + executionHour);
        }
        if (executionMinute < 0 || executionMinute > 59) {
            throw new IllegalArgumentException("[CONFIG ERROR] executionMinute phải trong khoảng 0-59. Giá trị nhận: " + executionMinute);
        }
        if (logExtension == null || logExtension.trim().isEmpty()) {
            throw new IllegalArgumentException("[CONFIG ERROR] logExtension không được để trống.");
        }

        this.logDirectory = logDirectory.trim();
        this.retentionDays = retentionDays;
        this.executionHour = executionHour;
        this.executionMinute = executionMinute;
        this.logExtension = logExtension.startsWith(".") ? logExtension : "." + logExtension;
    }



    public String getLogDirectory() {
        return logDirectory;
    }

    public int getRetentionDays() {
        return retentionDays;
    }

    public int getExecutionHour() {
        return executionHour;
    }

    public int getExecutionMinute() {
        return executionMinute;
    }

    public String getLogExtension() {
        return logExtension;
    }



    @Override
    public String toString() {
        return String.format(
                "CleanupConfig { logDirectory='%s', retentionDays=%d, executionTime=%02d:%02d, logExtension='%s' }",
                logDirectory, retentionDays, executionHour, executionMinute, logExtension
        );
    }
}
