package com.scheduler.config;

import java.io.File;

/**
 * Lớp cấu hình cho tác vụ dọn dẹp file log.
 * <p>
 * Quản lý các tham số cấu hình bao gồm:
 * <ul>
 *     <li>Đường dẫn thư mục chứa file log</li>
 *     <li>Số ngày lưu trữ tối đa</li>
 *     <li>Khung giờ chạy tác vụ hàng ngày</li>
 *     <li>Phần mở rộng của file log cần quét</li>
 * </ul>
 * </p>
 *
 * @author scheduler-app
 * @version 1.0
 */
public class CleanupConfig {

    // ========================= Giá trị mặc định =========================

    /** Đường dẫn mặc định đến thư mục chứa file log */
    public static final String DEFAULT_LOG_DIRECTORY = "." + File.separator + "logs";

    /** Số ngày lưu trữ mặc định (7 ngày) */
    public static final int DEFAULT_RETENTION_DAYS = 7;

    /** Giờ thực thi mặc định (2 giờ sáng, dạng 24h: 0-23) */
    public static final int DEFAULT_EXECUTION_HOUR = 2;

    /** Phút thực thi mặc định */
    public static final int DEFAULT_EXECUTION_MINUTE = 0;

    /** Phần mở rộng file log mặc định */
    public static final String DEFAULT_LOG_EXTENSION = ".log";

    // ========================= Thuộc tính Instance =========================

    private final String logDirectory;
    private final int retentionDays;
    private final int executionHour;
    private final int executionMinute;
    private final String logExtension;

    // ========================= Constructors =========================

    /**
     * Khởi tạo cấu hình với các giá trị mặc định.
     */
    public CleanupConfig() {
        this(DEFAULT_LOG_DIRECTORY, DEFAULT_RETENTION_DAYS, DEFAULT_EXECUTION_HOUR,
                DEFAULT_EXECUTION_MINUTE, DEFAULT_LOG_EXTENSION);
    }

    /**
     * Khởi tạo cấu hình với các tham số tùy chỉnh cơ bản.
     *
     * @param logDirectory   Đường dẫn thư mục chứa file log
     * @param retentionDays  Số ngày lưu trữ tối đa (phải > 0)
     * @param executionHour  Giờ thực thi hàng ngày (0-23)
     */
    public CleanupConfig(String logDirectory, int retentionDays, int executionHour) {
        this(logDirectory, retentionDays, executionHour, DEFAULT_EXECUTION_MINUTE, DEFAULT_LOG_EXTENSION);
    }

    /**
     * Khởi tạo cấu hình đầy đủ với tất cả tham số.
     *
     * @param logDirectory    Đường dẫn thư mục chứa file log
     * @param retentionDays   Số ngày lưu trữ tối đa (phải > 0)
     * @param executionHour   Giờ thực thi hàng ngày (0-23)
     * @param executionMinute Phút thực thi (0-59)
     * @param logExtension    Phần mở rộng file log (ví dụ: ".log")
     * @throws IllegalArgumentException nếu tham số không hợp lệ
     */
    public CleanupConfig(String logDirectory, int retentionDays, int executionHour,
                         int executionMinute, String logExtension) {
        // ---- Validation ----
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

    // ========================= Getters =========================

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

    // ========================= Utility =========================

    @Override
    public String toString() {
        return String.format(
                "CleanupConfig { logDirectory='%s', retentionDays=%d, executionTime=%02d:%02d, logExtension='%s' }",
                logDirectory, retentionDays, executionHour, executionMinute, logExtension
        );
    }
}
