package com.scheduler;

import com.scheduler.config.CleanupConfig;
import com.scheduler.task.LogCleanupTask;

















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
