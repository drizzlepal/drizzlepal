package com.drizzlepal.domains.port.infrastructure.port;
import com.drizzlepal.domains.common.infrastructure.port.InfrastructurePort;

import java.util.Collections;
import java.util.Map;

import org.springframework.stereotype.Component;

import com.drizzlepal.domains.port.domain.exception.PortExecutionExceptionDomainException;
import com.drizzlepal.domains.port.domain.model.enums.PortCategoryDomainEnum;
import com.drizzlepal.domains.port.domain.model.enums.PortTypeDomainEnum;

/**
 * 编码转换端口：Base64 / Hex / URL 编解码互转。
 *
 * <p>
 * 配置参数：
 * <ul>
 * <li>inputEncoding: base64 | hex | url | plain (默认 plain，输入数据的编码格式)</li>
 * <li>outputEncoding: base64 | hex | url | plain (默认 base64，输出数据的编码格式)</li>
 * <li>charset: UTF-8 | UTF-16 | GBK (默认 UTF-8，plain 模式下字符集)</li>
 * </ul>
 * </p>
 *
 * <p>
 * 输入参数：
 * <ul>
 * <li>data: 待转换的数据字符串</li>
 * <li>operation: encode | decode (默认 encode)</li>
 * </ul>
 * </p>
 *
 * <p>
 * 输出：
 * <ul>
 * <li>data: 转换后的数据字符串</li>
 * </ul>
 * </p>
 */
@Component
public  class EncodingInfraPort extends AbstractCryptoInfraPort implements InfrastructurePort {

    @Override
    public Map<String, Object> execute(Map<String, Object> input, Map<String, Object> config)
            throws PortExecutionExceptionDomainException {
        String operation = getStringFromConfig(input, "operation");
        if (operation == null) {
            operation = "encode";
        }
        String inputEncoding = getStringFromConfig(config, "inputEncoding");
        if (inputEncoding == null) {
            inputEncoding = "plain";
        }
        String outputEncoding = getStringFromConfig(config, "outputEncoding");
        if (outputEncoding == null) {
            outputEncoding = "base64";
        }
        String charset = getStringFromConfig(config, "charset");
        if (charset == null) {
            charset = "UTF-8";
        }

        try {
            byte[] bytes;
            String dataStr = getStringFromConfig(input, "data");
            if (dataStr == null || dataStr.isBlank()) {
                fail("ENCODING_DATA_MISSING", "待转换数据不能为空", null);
            }

            // 解码输入
            bytes = decodeInput(dataStr, inputEncoding, charset);

            // 编码输出
            String result = encodeOutput(bytes, outputEncoding, charset);

            return success(Collections.singletonMap("data", result));
        } catch (PortExecutionExceptionDomainException e) {
            throw e;
        } catch (Exception e) {
            fail("ENCODING_EXECUTION_FAILED", "编码转换失败: " + e.getMessage(), e.getClass().getName());
            return Collections.emptyMap();
        }
    }

    private byte[] decodeInput(String data, String encoding, String charset) throws Exception {
        return switch (encoding.toLowerCase()) {
            case "base64" -> decodeBase64(data);
            case "hex" -> decodeHex(data);
            case "url" -> java.net.URLDecoder.decode(data, charset).getBytes(charset);
            case "plain" -> data.getBytes(charset);
            default -> throw new PortExecutionExceptionDomainException("ENCODING_INPUT_INVALID", "不支持的输入编码: " + encoding,
                    "支持: base64, hex, url, plain");
        };
    }

    private String encodeOutput(byte[] bytes, String encoding, String charset) throws Exception {
        return switch (encoding.toLowerCase()) {
            case "base64" -> encodeBase64(bytes);
            case "hex" -> encodeHex(bytes);
            case "url" -> java.net.URLEncoder.encode(new String(bytes, charset), charset);
            case "plain" -> new String(bytes, charset);
            default -> throw new PortExecutionExceptionDomainException("ENCODING_OUTPUT_INVALID", "不支持的输出编码: " + encoding,
                    "支持: base64, hex, url, plain");
        };
    }

    @Override
    public PortCategoryDomainEnum getCategory() {
        return PortCategoryDomainEnum.ENCODING;
    }

    @Override
    public PortTypeDomainEnum getType() {
        return PortTypeDomainEnum.INTERNAL;
    }

    @Override
    public String getCode() {
        return "encoding.transform";
    }

    @Override
    public String getName() {
        return "编码转换";
    }

    @Override
    public String getDescription() {
        return "Base64/Hex/URL/Plain 编解码互转，支持 UTF-8/UTF-16/GBK 字符集";
    }

    @Override
    public String getConfigSchema() {
        return """
                {
                  "type": "object",
                  "properties": {
                    "inputEncoding": { "type": "string", "enum": ["base64", "hex",
                        "url", "plain"], "default": "plain", "description": "输入数据编码" },
                    "outputEncoding": { "type": "string", "enum": ["base64", "hex",
                        "url", "plain"], "default": "base64", "description": "输出数据编码" },
                    "charset": { "type": "string", "enum": ["UTF-8", "UTF-16",
                        "GBK"], "default": "UTF-8", "description": "字符集" }
                  }
                }
                """;
    }
}