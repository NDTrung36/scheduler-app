package com.scheduler;

import com.scheduler.config.CleanupConfig;
import com.scheduler.task.LogCleanupTask;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Calendar;
import java.util.Date;
import java.util.Timer;






























public class LogCleanupScheduler {

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final long PERIOD_24_HOURS = 24L * 60 * 60 * 1000;






    public static void main(String[] args) {
        printBanner();


        CleanupConfig config = buildConfig(args);
        if (config == null) {
            return;
        }


        LogCleanupTask cleanupTask = new LogCleanupTask(config);


        Date firstExecutionTime = calculateFirstExecutionTime(config.getExecutionHour(), config.getExecutionMinute());


        Timer timer = new Timer("LogCleanupTimer-Daemon", true);
        registerShutdownHook(timer);


        timer.scheduleAtFixedRate(cleanupTask, firstExecutionTime, PERIOD_24_HOURS);


        printScheduleInfo(config, firstExecutionTime);


        keepAlive();
    }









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














    private static Date calculateFirstExecutionTime(int executionHour, int executionMinute) {
        Calendar calendar = Calendar.getInstance();
        calendar.set(Calendar.HOUR_OF_DAY, executionHour);
        calendar.set(Calendar.MINUTE, executionMinute);
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);


        if (calendar.getTime().before(new Date())) {
            calendar.add(Calendar.DAY_OF_MONTH, 1);
            System.out.printf("[INFO] Giờ hẹn %02d:%02d hôm nay đã qua. Dời lịch sang ngày mai.%n",
                    executionHour, executionMinute);
        }

        return calendar.getTime();
    }








    private static void registerShutdownHook(Timer timer) {
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            System.out.printf("%n[%s] [SHUTDOWN] Đang dừng LogCleanupScheduler...%n",
                    LocalDateTime.now().format(FORMATTER));
            timer.cancel();
            System.out.println("[SHUTDOWN] Timer đã được hủy thành công. Tạm biệt!");
        }, "ShutdownHook-LogCleanup"));
    }








    private static void keepAlive() {
        System.out.println("[INFO] Ứng dụng đang chạy. Nhấn Ctrl+C để dừng.");
        System.out.println();

        try {

            Thread.currentThread().join();
        } catch (InterruptedException e) {
            System.out.println("[INFO] Main thread bị interrupt. Đang tắt ứng dụng...");
            Thread.currentThread().interrupt();
        }
    }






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
