package com.drizzlepal.commons.utils;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 进程执行工具：提供 LibreOffice 等外部命令的调用封装。
 */
public final class ProcessUtils {

    private static final String LIBREOFFICE_CMD = System.getenv().getOrDefault("LIBREOFFICE_CMD", "libreoffice");
    private static final int CONVERT_TIMEOUT_SECONDS = 120;

    private ProcessUtils() {
    }

    /**
     * 将文档转换为 PDF（使用 LibreOffice headless 模式）。
     *
     * @param inputBytes   输入文档字节数组
     * @param originalName 原始文件名（用于推断格式）
     * @return PDF 字节数组
     * @throws IOException           进程执行失败
     * @throws InterruptedException  进程被中断
     */
    public static byte[] convertToPdf(byte[] inputBytes, String originalName) throws IOException, InterruptedException {
        Path tempDir = Files.createTempDirectory("libreoffice-convert-");
        try {
            // 写入临时输入文件
            String ext = getExtension(originalName);
            Path inputFile = tempDir.resolve("input" + ext);
            Files.write(inputFile, inputBytes);

            // 执行 LibreOffice 转换
            List<String> cmd = new ArrayList<>();
            cmd.add(LIBREOFFICE_CMD);
            cmd.add("--headless");
            cmd.add("--nologo");
            cmd.add("--nofirststartwizard");
            cmd.add("--convert-to");
            cmd.add("pdf");
            cmd.add("--outdir");
            cmd.add(tempDir.toString());
            cmd.add(inputFile.toString());

            ProcessBuilder pb = new ProcessBuilder(cmd);
            pb.redirectErrorStream(true);
            Process process = pb.start();

            // 读取输出（防止缓冲区满阻塞）
            String output = readProcessOutput(process);

            boolean finished = process.waitFor(CONVERT_TIMEOUT_SECONDS, TimeUnit.SECONDS);
            if (!finished) {
                process.destroyForcibly();
                throw new IOException("LibreOffice 转换超时 (" + CONVERT_TIMEOUT_SECONDS + "s)");
            }
            if (process.exitValue() != 0) {
                throw new IOException("LibreOffice 转换失败 (exit=" + process.exitValue() + "): " + output);
            }

            // 找到生成的 PDF 文件
            String pdfName = getBaseName(originalName) + ".pdf";
            Path pdfFile = tempDir.resolve(pdfName);
            if (!Files.exists(pdfFile)) {
                // 尝试查找目录下的任意 PDF
                try (java.util.stream.Stream<Path> stream = Files.list(tempDir)) {
                    pdfFile = stream.filter(p -> p.toString().endsWith(".pdf")).findFirst()
                            .orElseThrow(() -> new IOException("转换后未找到 PDF 文件"));
                }
            }

            return Files.readAllBytes(pdfFile);
        } finally {
            // 清理临时目录
            deleteRecursively(tempDir);
        }
    }

    private static String getExtension(String fileName) {
        int dot = fileName.lastIndexOf('.');
        return dot > 0 ? fileName.substring(dot) : ".tmp";
    }

    private static String getBaseName(String fileName) {
        int dot = fileName.lastIndexOf('.');
        return dot > 0 ? fileName.substring(0, dot) : fileName;
    }

    private static String readProcessOutput(Process process) throws IOException {
        try (java.io.BufferedReader reader = new java.io.BufferedReader(new java.io.InputStreamReader(process.getInputStream()))) {
            return reader.lines().collect(java.util.stream.Collectors.joining("\n"));
        }
    }

    private static void deleteRecursively(Path path) throws IOException {
        if (Files.exists(path)) {
            Files.walk(path)
                    .sorted(java.util.Comparator.reverseOrder())
                    .forEach(p -> {
                        try {
                            Files.delete(p);
                        } catch (IOException ignored) {
                        }
                    });
        }
    }

}