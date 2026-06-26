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

/**
 * TimerTask chịu trách nhiệm quét và xóa các file log cũ.
 * <p>
 * Logic xử lý:
 * <ol>
 *     <li>Kiểm tra tính hợp lệ của thư mục log (tồn tại, là thư mục, quyền đọc)</li>
 *     <li>Lọc các file có đuôi mở rộng {@code .log}</li>
 *     <li>So sánh {@code lastModified} với ngưỡng thời gian (retentionDays)</li>
 *     <li>Xóa file quá hạn và ghi nhận kết quả chi tiết ra console</li>
 * </ol>
 * </p>
 * <p>
 * Toàn bộ logic trong {@link #run()} được bao bọc bởi try-catch để đảm bảo
 * Timer Thread không bị dừng bởi bất kỳ ngoại lệ nào.
 * </p>
 *
 * @author scheduler-app
 * @version 1.0
 */
public class LogCleanupTask extends TimerTask {

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final String SEPARATOR = "=".repeat(70);
    private static final String SUB_SEPARATOR = "-".repeat(50);

    private final CleanupConfig config;

    /**
     * Khởi tạo task dọn dẹp với cấu hình đã cho.
     *
     * @param config Đối tượng cấu hình chứa thông tin thư mục, ngưỡng ngày, v.v.
     * @throws IllegalArgumentException nếu config là null
     */
    public LogCleanupTask(CleanupConfig config) {
        if (config == null) {
            throw new IllegalArgumentException("[TASK ERROR] CleanupConfig không được null.");
        }
        this.config = config;
    }

    /**
     * Phương thức chạy chính của TimerTask.
     * <p>
     * Được gọi tự động bởi Timer theo lịch đã lập.
     * Toàn bộ logic được bao bọc trong try-catch cấp cao nhất
     * để đảm bảo Timer Thread không bao giờ bị dừng.
     * </p>
     */
    @Override
    public void run() {
        try {
            executeCleanup();
        } catch (Exception e) {
            // ---- Bắt tất cả ngoại lệ để bảo vệ Timer Thread ----
            System.err.printf("[%s] [CRITICAL] Lỗi nghiêm trọng không mong muốn trong LogCleanupTask: %s%n",
                    getCurrentTimestamp(), e.getMessage());
            e.printStackTrace(System.err);
        }
    }

    /**
     * Thực thi toàn bộ quy trình dọn dẹp file log.
     */
    private void executeCleanup() {
        String timestamp = getCurrentTimestamp();
        System.out.println();
        System.out.println(SEPARATOR);
        System.out.printf("[%s] [START] Bắt đầu tác vụ dọn dẹp file log...%n", timestamp);
        System.out.printf("[INFO] Cấu hình: %s%n", config);
        System.out.println(SUB_SEPARATOR);

        // ---- Bước 1: Kiểm tra tính hợp lệ của thư mục ----
        File logDir = new File(config.getLogDirectory());

        if (!validateDirectory(logDir)) {
            return; // Đã log lỗi bên trong validateDirectory
        }

        // ---- Bước 2: Lọc các file log ----
        File[] logFiles = getLogFiles(logDir);

        if (logFiles == null || logFiles.length == 0) {
            System.out.printf("[%s] [INFO] Không tìm thấy file '%s' nào trong thư mục: %s%n",
                    getCurrentTimestamp(), config.getLogExtension(), logDir.getAbsolutePath());
            printFooter(0, 0);
            return;
        }

        System.out.printf("[INFO] Tìm thấy %d file '%s' trong thư mục.%n",
                logFiles.length, config.getLogExtension());

        // ---- Bước 3: Kiểm tra và xóa file quá hạn ----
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

        // ---- Bước 4: In kết quả tổng kết ----
        printFooter(deletedCount, failedCount);
    }

    // ========================= Validation Methods =========================

    /**
     * Kiểm tra tính hợp lệ của thư mục log.
     *
     * @param directory Đối tượng File đại diện cho thư mục cần kiểm tra
     * @return {@code true} nếu thư mục hợp lệ, {@code false} nếu không
     */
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

    // ========================= File Operations =========================

    /**
     * Lấy danh sách file log từ thư mục đã cho.
     * Chỉ trả về các file (không phải thư mục con) có đuôi mở rộng phù hợp.
     *
     * @param directory Thư mục cần quét
     * @return Mảng các file log, hoặc null nếu không có file nào
     */
    private File[] getLogFiles(File directory) {
        FilenameFilter logFilter = (dir, name) ->
                name.toLowerCase().endsWith(config.getLogExtension().toLowerCase());

        File[] files = directory.listFiles(logFilter);

        // Lọc bỏ thư mục con (chỉ giữ file thuần)
        if (files != null) {
            return java.util.Arrays.stream(files)
                    .filter(File::isFile)
                    .toArray(File[]::new);
        }
        return files;
    }

    /**
     * Kiểm tra file đã quá hạn lưu trữ chưa.
     *
     * @param file            File cần kiểm tra
     * @param cutoffTimeMillis Ngưỡng thời gian (milliseconds) — file có lastModified nhỏ hơn giá trị này sẽ bị coi là quá hạn
     * @return {@code true} nếu file đã quá hạn
     */
    private boolean isFileExpired(File file, long cutoffTimeMillis) {
        long lastModified = file.lastModified();
        // lastModified() trả về 0L nếu file không tồn tại hoặc lỗi I/O
        if (lastModified == 0L) {
            System.err.printf("[%s] [WARN] Không thể đọc thời gian sửa đổi của file: %s%n",
                    getCurrentTimestamp(), file.getName());
            return false;
        }
        return lastModified < cutoffTimeMillis;
    }

    /**
     * Tính tuổi của file (tính bằng ngày) dựa trên {@code lastModified}.
     *
     * @param file File cần tính tuổi
     * @return Số ngày kể từ lần sửa đổi cuối cùng
     */
    private long getFileAgeInDays(File file) {
        long ageMillis = System.currentTimeMillis() - file.lastModified();
        return TimeUnit.MILLISECONDS.toDays(ageMillis);
    }

    // ========================= Time Calculation =========================

    /**
     * Tính ngưỡng thời gian (cutoff) dựa trên {@code retentionDays}.
     * <p>
     * Mọi file có {@code lastModified} trước thời điểm này sẽ bị xóa.
     * </p>
     *
     * @return Ngưỡng thời gian tính bằng milliseconds
     */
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

    // ========================= Reporting =========================

    /**
     * In báo cáo tổng kết sau khi hoàn thành tác vụ dọn dẹp.
     *
     * @param deletedCount Số file đã xóa thành công
     * @param failedCount  Số file xóa thất bại
     */
    private void printFooter(int deletedCount, int failedCount) {
        System.out.println(SUB_SEPARATOR);
        System.out.printf("[%s] [SUMMARY] Kết quả dọn dẹp:%n", getCurrentTimestamp());
        System.out.printf("  → Tổng file đã xóa thành công : %d%n", deletedCount);
        System.out.printf("  → Tổng file xóa thất bại      : %d%n", failedCount);
        System.out.printf("[%s] [END] Tác vụ dọn dẹp hoàn tất.%n", getCurrentTimestamp());
        System.out.println(SEPARATOR);
    }

    /**
     * Lấy timestamp hiện tại theo định dạng {@code yyyy-MM-dd HH:mm:ss}.
     *
     * @return Chuỗi timestamp
     */
    private String getCurrentTimestamp() {
        return LocalDateTime.now().format(FORMATTER);
    }
}
