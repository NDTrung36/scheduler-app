package com.scheduler;

import com.scheduler.config.CleanupConfig;
import com.scheduler.task.LogCleanupTask;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Calendar;
import java.util.Date;
import java.util.Timer;

/**
 * Ứng dụng Java độc lập (Standalone) thực hiện tác vụ tự động dọn dẹp file log hàng ngày.
 * <p>
 * Sử dụng {@link java.util.Timer} và {@link java.util.TimerTask} để lập lịch chạy
 * tác vụ xóa các file log cũ vượt quá ngưỡng lưu trữ cho phép.
 * </p>
 *
 * <h3>Cách sử dụng:</h3>
 * <pre>
 * // Chạy với cấu hình mặc định:
 * java com.scheduler.LogCleanupScheduler
 *
 * // Chạy với tham số tùy chỉnh:
 * java com.scheduler.LogCleanupScheduler [logDirectory] [retentionDays] [executionHour]
 *
 * // Ví dụ:
 * java com.scheduler.LogCleanupScheduler ./logs 7 2
 * </pre>
 *
 * <h3>Tham số dòng lệnh (tùy chọn):</h3>
 * <ul>
 *     <li>{@code args[0]} - logDirectory: Đường dẫn thư mục chứa file log (mặc định: ./logs)</li>
 *     <li>{@code args[1]} - retentionDays: Số ngày lưu trữ tối đa (mặc định: 7)</li>
 *     <li>{@code args[2]} - executionHour: Giờ thực thi hàng ngày, 0-23 (mặc định: 2)</li>
 * </ul>
 *
 * @author scheduler-app
 * @version 1.0
 */
public class LogCleanupScheduler {

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final long PERIOD_24_HOURS = 24L * 60 * 60 * 1000; // 24 giờ tính bằng milliseconds

    /**
     * Điểm vào chính của ứng dụng.
     *
     * @param args Tham số dòng lệnh tùy chọn: [logDirectory] [retentionDays] [executionHour]
     */
    public static void main(String[] args) {
        printBanner();

        // ---- Bước 1: Khởi tạo cấu hình ----
        CleanupConfig config = buildConfig(args);
        if (config == null) {
            return; // Lỗi cấu hình đã được log
        }

        // ---- Bước 2: Tạo TimerTask ----
        LogCleanupTask cleanupTask = new LogCleanupTask(config);

        // ---- Bước 3: Tính toán thời điểm thực thi đầu tiên ----
        Date firstExecutionTime = calculateFirstExecutionTime(config.getExecutionHour(), config.getExecutionMinute());

        // ---- Bước 4: Đăng ký Shutdown Hook để dọn dẹp Timer khi tắt ứng dụng ----
        Timer timer = new Timer("LogCleanupTimer-Daemon", true);
        registerShutdownHook(timer);

        // ---- Bước 5: Lập lịch chạy tác vụ ----
        timer.scheduleAtFixedRate(cleanupTask, firstExecutionTime, PERIOD_24_HOURS);

        // ---- Bước 6: In thông tin lập lịch ----
        printScheduleInfo(config, firstExecutionTime);

        // ---- Giữ Main Thread chạy (vì Timer Thread là daemon) ----
        keepAlive();
    }

    // ========================= Configuration =========================

    /**
     * Xây dựng đối tượng {@link CleanupConfig} từ tham số dòng lệnh hoặc giá trị mặc định.
     *
     * @param args Tham số dòng lệnh
     * @return Đối tượng cấu hình, hoặc null nếu tham số không hợp lệ
     */
    private static CleanupConfig buildConfig(String[] args) {
        try {
            if (args.length == 0) {
                System.out.println("[INFO] Không có tham số dòng lệnh. Sử dụng cấu hình mặc định.");
                return new CleanupConfig();
            }

            String logDirectory = args.length >= 1 ? args[0] : CleanupConfig.DEFAULT_LOG_DIRECTORY;
            int retentionDays = args.length >= 2 ? Integer.parseInt(args[1]) : CleanupConfig.DEFAULT_RETENTION_DAYS;
            int executionHour = args.length >= 3 ? Integer.parseInt(args[2]) : CleanupConfig.DEFAULT_EXECUTION_HOUR;

            return new CleanupConfig(logDirectory, retentionDays, executionHour);

        } catch (NumberFormatException e) {
            System.err.println("[ERROR] Tham số dòng lệnh không hợp lệ. retentionDays và executionHour phải là số nguyên.");
            printUsage();
            return null;
        } catch (IllegalArgumentException e) {
            System.err.printf("[ERROR] Cấu hình không hợp lệ: %s%n", e.getMessage());
            return null;
        }
    }

    // ========================= Scheduling =========================

    /**
     * Tính toán thời điểm thực thi đầu tiên.
     * <p>
     * Nếu giờ hẹn của ngày hôm nay đã trôi qua, lịch thực thi sẽ được dời
     * sang giờ hẹn của ngày tiếp theo.
     * </p>
     *
     * @param executionHour   Giờ thực thi (0-23)
     * @param executionMinute Phút thực thi (0-59)
     * @return Đối tượng Date biểu diễn thời điểm thực thi đầu tiên
     */
    private static Date calculateFirstExecutionTime(int executionHour, int executionMinute) {
        Calendar calendar = Calendar.getInstance();
        calendar.set(Calendar.HOUR_OF_DAY, executionHour);
        calendar.set(Calendar.MINUTE, executionMinute);
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);

        // Nếu thời điểm đã qua trong ngày hôm nay → dời sang ngày mai
        if (calendar.getTime().before(new Date())) {
            calendar.add(Calendar.DAY_OF_MONTH, 1);
            System.out.printf("[INFO] Giờ hẹn %02d:%02d hôm nay đã qua. Dời lịch sang ngày mai.%n",
                    executionHour, executionMinute);
        }

        return calendar.getTime();
    }

    // ========================= Lifecycle =========================

    /**
     * Đăng ký Shutdown Hook để hủy Timer một cách an toàn khi JVM tắt.
     *
     * @param timer Timer cần hủy
     */
    private static void registerShutdownHook(Timer timer) {
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            System.out.printf("%n[%s] [SHUTDOWN] Đang dừng LogCleanupScheduler...%n",
                    LocalDateTime.now().format(FORMATTER));
            timer.cancel();
            System.out.println("[SHUTDOWN] Timer đã được hủy thành công. Tạm biệt!");
        }, "ShutdownHook-LogCleanup"));
    }

    /**
     * Giữ Main Thread sống để Timer Thread (daemon) tiếp tục hoạt động.
     * <p>
     * Sử dụng vòng lặp {@code Thread.sleep()} thay vì {@code while(true)}
     * để giảm tải CPU. Bắt InterruptedException để xử lý tín hiệu dừng.
     * </p>
     */
    private static void keepAlive() {
        System.out.println("[INFO] Ứng dụng đang chạy. Nhấn Ctrl+C để dừng.");
        System.out.println();

        try {
            // Giữ main thread sống vô thời hạn
            Thread.currentThread().join();
        } catch (InterruptedException e) {
            System.out.println("[INFO] Main thread bị interrupt. Đang tắt ứng dụng...");
            Thread.currentThread().interrupt();
        }
    }

    // ========================= Display Methods =========================

    /**
     * In banner khởi động ứng dụng.
     */
    private static void printBanner() {
        String banner = """
                
                ╔══════════════════════════════════════════════════════════════╗
                ║           LOG CLEANUP SCHEDULER v1.0                       ║
                ║           Tự động dọn dẹp file log cũ hàng ngày           ║
                ╚══════════════════════════════════════════════════════════════╝
                """;
        System.out.println(banner);
        System.out.printf("[%s] [INIT] Đang khởi tạo ứng dụng...%n", LocalDateTime.now().format(FORMATTER));
    }

    /**
     * In thông tin lập lịch sau khi đăng ký Timer thành công.
     *
     * @param config             Cấu hình đang sử dụng
     * @param firstExecutionTime Thời điểm thực thi đầu tiên
     */
    private static void printScheduleInfo(CleanupConfig config, Date firstExecutionTime) {
        LocalDateTime firstExecLDT = LocalDateTime.ofInstant(
                firstExecutionTime.toInstant(), ZoneId.systemDefault());

        System.out.println();
        System.out.println("┌──────────────────────────────────────────────────────────────┐");
        System.out.println("│                    THÔNG TIN LẬP LỊCH                       │");
        System.out.println("├──────────────────────────────────────────────────────────────┤");
        System.out.printf("│  Thư mục log       : %-39s│%n", config.getLogDirectory());
        System.out.printf("│  Số ngày lưu trữ   : %-39s│%n", config.getRetentionDays() + " ngày");
        System.out.printf("│  Đuôi file quét     : %-39s│%n", config.getLogExtension());
        System.out.printf("│  Giờ chạy hàng ngày : %-39s│%n",
                String.format("%02d:%02d", config.getExecutionHour(), config.getExecutionMinute()));
        System.out.printf("│  Lần chạy tiếp theo : %-39s│%n", firstExecLDT.format(FORMATTER));
        System.out.printf("│  Chu kỳ lặp lại     : %-39s│%n", "24 giờ");
        System.out.println("└──────────────────────────────────────────────────────────────┘");
    }

    /**
     * In hướng dẫn sử dụng khi tham số dòng lệnh không hợp lệ.
     */
    private static void printUsage() {
        System.out.println();
        System.out.println("Cách sử dụng:");
        System.out.println("  java com.scheduler.LogCleanupScheduler [logDirectory] [retentionDays] [executionHour]");
        System.out.println();
        System.out.println("Tham số:");
        System.out.println("  logDirectory  - Đường dẫn thư mục chứa file log (mặc định: ./logs)");
        System.out.println("  retentionDays - Số ngày lưu trữ tối đa (mặc định: 7)");
        System.out.println("  executionHour - Giờ thực thi hàng ngày, 0-23 (mặc định: 2)");
        System.out.println();
        System.out.println("Ví dụ:");
        System.out.println("  java com.scheduler.LogCleanupScheduler ./logs 7 2");
        System.out.println("  java com.scheduler.LogCleanupScheduler C:\\app\\logs 30 3");
    }
}
