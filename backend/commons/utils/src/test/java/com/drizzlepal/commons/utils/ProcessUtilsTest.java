package com.drizzlepal.commons.utils;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class ProcessUtilsTest {

    @Test
    void convertToPdfShouldFailWhenCommandMissing() {
        String command = "/nonexistent/drizzlepal-libreoffice";
        TestIo.input("command", command);
        TestIo.input("originalName", "a.docx");
        IOException error = assertThrows(IOException.class,
                () -> ProcessUtils.convertToPdf(command, "a.docx".getBytes(), "a.docx", 5));
        TestIo.output("error", error.getMessage());
        assertTrue(error.getMessage() != null && !error.getMessage().isEmpty());
    }

    @Test
    void convertToPdfShouldFailWhenCommandExitsNonZero() {
        TestIo.input("command", "/bin/false");
        TestIo.input("originalName", "a.docx");
        IOException error = assertThrows(IOException.class,
                () -> ProcessUtils.convertToPdf("/bin/false", "a.docx".getBytes(), "a.docx", 5));
        TestIo.output("error", error.getMessage());
        assertTrue(error.getMessage().contains("转换失败"));
    }

    @Test
    void convertToPdfShouldFailWhenNoPdfProduced() {
        TestIo.input("command", "/bin/true");
        TestIo.input("originalName", "noext");
        IOException error = assertThrows(IOException.class,
                () -> ProcessUtils.convertToPdf("/bin/true", "noext".getBytes(), "noext", 5));
        TestIo.output("error", error.getMessage());
        assertTrue(error.getMessage().contains("未找到 PDF"));
    }

    @Test
    void convertToPdfShouldFailWhenTimeoutExceeded() throws IOException {
        // 先关闭 stdout/stderr（两路都接在同一根管道上）再长眠：
        // readProcessOutput 立即读到 EOF 返回，进程却仍在运行，从而触发 waitFor 超时分支
        Path script = writeScript("#!/bin/sh\nexec 1>&- 2>&-\nsleep 30\n");
        TestIo.input("command", script.toString());
        TestIo.input("timeoutSeconds", 1);
        IOException error = assertThrows(IOException.class,
                () -> ProcessUtils.convertToPdf(script.toString(), "a.docx".getBytes(), "a.docx", 1));
        TestIo.output("error", error.getMessage());
        assertTrue(error.getMessage().contains("转换超时"));
    }

    @Test
    void convertToPdfShouldReturnPdfBytesWhenCommandSucceeds() throws Exception {
        Path script = writeScript("#!/bin/sh\nbase=$(basename \"$8\")\ncp \"$8\" \"$7/${base%.*}.pdf\"\n");
        byte[] input = "fake pdf content".getBytes();
        TestIo.input("command", script.toString());
        TestIo.input("originalName", "a.docx");
        TestIo.input("inputBytes", input.length + " bytes");
        byte[] result = ProcessUtils.convertToPdf(script.toString(), input, "a.docx", 10);
        TestIo.output("result", result.length + " bytes");
        assertArrayEquals(input, result);
    }

    private Path writeScript(String content) throws IOException {
        Path script = Files.createTempFile("drizzlepal-fake-libreoffice-", ".sh");
        Files.write(script, content.getBytes(StandardCharsets.UTF_8));
        assertTrue(script.toFile().setExecutable(true, false), "脚本需可执行");
        return script;
    }

}
