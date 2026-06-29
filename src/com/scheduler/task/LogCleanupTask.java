package com.scheduler.task;

import com.scheduler.config.CleanupConfig;

import java.io.File;
import java.io.FilenameFilter;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.TimerTask;
import java.util.concurrent.TimeUnit;




















public class LogCleanupTask extends TimerTask {

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final String SEPARATOR = "=".repeat(70);
    private static final String SUB_SEPARATOR = "-".repeat(50);

    private final CleanupConfig config;







    public LogCleanupTask(CleanupConfig config) {
        if (config == null) {
            throw new IllegalArgumentException("[TASK ERROR] CleanupConfig không được null.");
        }
        this.config = config;
    }









    @Override
    public void run() {
        try {
            executeCleanup();
        } catch (Exception e) {

            System.err.printf("[%s] [CRITICAL] Lỗi nghiêm trọng không mong muốn trong LogCleanupTask: %s%n",
                    getCurrentTimestamp(), e.getMessage());
            e.printStackTrace(System.err);
        }
    }




    private void executeCleanup() {
        String timestamp = getCurrentTimestamp();
        System.out.println();
        System.out.println(SEPARATOR);
        System.out.printf("[%s] [START] Bắt đầu tác vụ dọn dẹp file log...%n", timestamp);
        System.out.printf("[INFO] Cấu hình: %s%n", config);
        System.out.println(SUB_SEPARATOR);


        File logDir = new File(config.getLogDirectory());

        if (!validateDirectory(logDir)) {
            return;
        }


        File[] logFiles = getLogFiles(logDir);

        if (logFiles == null || logFiles.length == 0) {
            System.out.printf("[%s] [INFO] Không tìm thấy file '%s' nào trong thư mục: %s%n",
                    getCurrentTimestamp(), config.getLogExtension(), logDir.getAbsolutePath());
            printFooter(0, 0);
            return;
        }

        System.out.printf("[INFO] Tìm thấy %d file '%s' trong thư mục.%n",
                logFiles.length, config.getLogExtension());


        long cutoffTimeMillis = calculateCutoffTime();
        int deletedCount = 0;
        int failedCount = 0;

        for (File file : logFiles) {
            try {
                if (isFileExpired(file, cutoffTimeMillis)) {
                    String fileName = file.getName();
                    long fileAgeInDays = getFileAgeInDays(file);
                    long fileSizeKB = file.length() / 1024;

                    if (file.delete()) {
                        deletedCount++;
                        System.out.printf("[%s] [DELETED] ✓ %s (tuổi: %d ngày, kích thước: %d KB)%n",
                                getCurrentTimestamp(), fileName, fileAgeInDays, fileSizeKB);
                    } else {
                        failedCount++;
                        System.err.printf("[%s] [FAILED] ✗ Không thể xóa file: %s " +
                                        "(file có thể đang bị khóa bởi tiến trình khác)%n",
                                getCurrentTimestamp(), fileName);
                    }
                }
            } catch (SecurityException e) {
                failedCount++;
                System.err.printf("[%s] [ERROR] Lỗi quyền truy cập khi xử lý file '%s': %s%n",
                        getCurrentTimestamp(), file.getName(), e.getMessage());
            } catch (Exception e) {
                failedCount++;
                System.err.printf("[%s] [ERROR] Lỗi không xác định khi xử lý file '%s': %s%n",
                        getCurrentTimestamp(), file.getName(), e.getMessage());
            }
        }


        printFooter(deletedCount, failedCount);
    }









    private boolean validateDirectory(File directory) {
        if (!directory.exists()) {
            System.err.printf("[%s] [ERROR] Thư mục log không tồn tại: %s%n",
                    getCurrentTimestamp(), directory.getAbsolutePath());
            System.err.println("[HINT] Vui lòng kiểm tra lại đường dẫn 'logDirectory' trong cấu hình.");
            printFooter(0, 0);
            return false;
        }

        if (!directory.isDirectory()) {
            System.err.printf("[%s] [ERROR] Đường dẫn không phải là thư mục: %s%n",
                    getCurrentTimestamp(), directory.getAbsolutePath());
            printFooter(0, 0);
            return false;
        }

        if (!directory.canRead()) {
            System.err.printf("[%s] [ERROR] Không có quyền đọc thư mục: %s%n",
                    getCurrentTimestamp(), directory.getAbsolutePath());
            printFooter(0, 0);
            return false;
        }

        return true;
    }










    private File[] getLogFiles(File directory) {
        FilenameFilter logFilter = (dir, name) ->
                name.toLowerCase().endsWith(config.getLogExtension().toLowerCase());

        File[] files = directory.listFiles(logFilter);


        if (files != null) {
            return java.util.Arrays.stream(files)
                    .filter(File::isFile)
                    .toArray(File[]::new);
        }
        return files;
    }








    private boolean isFileExpired(File file, long cutoffTimeMillis) {
        long lastModified = file.lastModified();

        if (lastModified == 0L) {
            System.err.printf("[%s] [WARN] Không thể đọc thời gian sửa đổi của file: %s%n",
                    getCurrentTimestamp(), file.getName());
            return false;
        }
        return lastModified < cutoffTimeMillis;
    }







    private long getFileAgeInDays(File file) {
        long ageMillis = System.currentTimeMillis() - file.lastModified();
        return TimeUnit.MILLISECONDS.toDays(ageMillis);
    }











    private long calculateCutoffTime() {
        long retentionMillis = TimeUnit.DAYS.toMillis(config.getRetentionDays());
        long cutoff = System.currentTimeMillis() - retentionMillis;

        LocalDateTime cutoffDateTime = LocalDateTime.ofInstant(
                Instant.ofEpochMilli(cutoff), ZoneId.systemDefault());

        System.out.printf("[INFO] Ngưỡng thời gian: %s (file cũ hơn %d ngày sẽ bị xóa)%n",
                cutoffDateTime.format(FORMATTER), config.getRetentionDays());
        System.out.println(SUB_SEPARATOR);

        return cutoff;
    }









    private void printFooter(int deletedCount, int failedCount) {
        System.out.println(SUB_SEPARATOR);
        System.out.printf("[%s] [SUMMARY] Kết quả dọn dẹp:%n", getCurrentTimestamp());
        System.out.printf("  → Tổng file đã xóa thành công : %d%n", deletedCount);
        System.out.printf("  → Tổng file xóa thất bại      : %d%n", failedCount);
        System.out.printf("[%s] [END] Tác vụ dọn dẹp hoàn tất.%n", getCurrentTimestamp());
        System.out.println(SEPARATOR);
    }






    private String getCurrentTimestamp() {
        return LocalDateTime.now().format(FORMATTER);
    }
}
