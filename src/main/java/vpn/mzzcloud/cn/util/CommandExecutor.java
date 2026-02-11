/**
 * 工具类：提供通用辅助能力。
 */
package vpn.mzzcloud.cn.util;

import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

@Component
public class CommandExecutor {

    /**
     * 触发定时任务或流程。
     *
     * @param command 输入参数。
     * @param workingDir 输入参数。
     * @param timeout 输入参数。
     *
     * @return 处理结果对象。
     */
    public Result run(List<String> command, String workingDir, Duration timeout) {
        try {
            ProcessBuilder processBuilder = new ProcessBuilder(command);
            if (workingDir != null && !workingDir.trim().isEmpty()) {
                processBuilder.directory(new File(workingDir));
            }
            Process process = processBuilder.start();

            ExecutorService executor = Executors.newFixedThreadPool(2);
            Future<String> stdoutFuture = executor.submit(new StreamReader(process.getInputStream()));
            Future<String> stderrFuture = executor.submit(new StreamReader(process.getErrorStream()));

            boolean finished = process.waitFor(timeout.toMillis(), TimeUnit.MILLISECONDS);
            if (!finished) {
                process.destroyForcibly();
                executor.shutdownNow();
                throw new IllegalStateException("Command timeout: " + String.join(" ", command));
            }

            String stdout = getFuture(stdoutFuture);
            String stderr = getFuture(stderrFuture);
            executor.shutdown();
            int exitCode = process.exitValue();
            return new Result(exitCode, stdout, stderr);
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to execute command: " + String.join(" ", command), ex);
        }
    }

    private static String getFuture(Future<String> future) {
        try {
            return future.get();
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while reading process output", ex);
        } catch (ExecutionException ex) {
            throw new IllegalStateException("Failed to read process output", ex.getCause());
        }
    }

    private static final class StreamReader implements Callable<String> {

        private final java.io.InputStream inputStream;

        private StreamReader(java.io.InputStream inputStream) {
            this.inputStream = inputStream;
        }

        @Override
        public String call() throws Exception {
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream, StandardCharsets.UTF_8))) {
                StringBuilder builder = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    builder.append(line).append('\n');
                }
                return builder.toString();
            }
        }
    }

    public static class Result {

        // 数值字段。
        private final int exitCode;
        // 文本字段。
        private final String stdout;
        // 文本字段。
        private final String stderr;

        public Result(int exitCode, String stdout, String stderr) {
            this.exitCode = exitCode;
            this.stdout = stdout;
            this.stderr = stderr;
        }

        public int getExitCode() {
            return exitCode;
        }

        public String getStdout() {
            return stdout;
        }

        public String getStderr() {
            return stderr;
        }

        /**
         * 处理当前业务逻辑。
         */
        public void ensureSuccess() {
            if (exitCode != 0) {
                throw new IllegalStateException("Command failed, exit=" + exitCode + ", stderr=" + stderr);
            }
        }
    }
}
