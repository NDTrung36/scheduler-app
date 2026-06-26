package com.scheduler;

import com.scheduler.config.CleanupConfig;
import com.scheduler.task.LogCleanupTask;

/**
 * Lớp tiện ích để kiểm thử nhanh LogCleanupTask mà không cần chờ Timer.
 * <p>
 * Chạy tác vụ dọn dẹp ngay lập tức với cấu hình truyền vào qua dòng lệnh
 * hoặc cấu hình mặc định.
 * </p>
 *
 * <h3>Cách sử dụng:</h3>
 * <pre>
 * java com.scheduler.QuickTestRunner [logDirectory] [retentionDays]
 * java com.scheduler.QuickTestRunner ./test-logs 7
 * </pre>
 *
 * @author scheduler-app
 * @version 1.0
 */
public class QuickTestRunner {

    public static void main(String[] args) {
        System.out.println("╔══════════════════════════════════════════════════════════════╗");
        System.out.println("║         QUICK TEST - Log Cleanup Task (Chạy ngay)          ║");
        System.out.println("╚══════════════════════════════════════════════════════════════╝");
        System.out.println();

        String logDirectory = args.length >= 1 ? args[0] : "./test-logs";
        int retentionDays = args.length >= 2 ? Integer.parseInt(args[1]) : 7;

        CleanupConfig config = new CleanupConfig(logDirectory, retentionDays, 2);
        LogCleanupTask task = new LogCleanupTask(config);

        System.out.println("[TEST] Chạy LogCleanupTask ngay lập tức...");
        task.run();

        System.out.println();
        System.out.println("[TEST] Hoàn tất. Kiểm tra kết quả ở trên.");
    }
}
