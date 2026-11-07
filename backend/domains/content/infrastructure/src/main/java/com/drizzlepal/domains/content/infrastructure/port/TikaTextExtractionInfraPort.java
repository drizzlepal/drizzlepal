package com.drizzlepal.domains.content.infrastructure.port;

import com.drizzlepal.domains.common.infrastructure.port.InfrastructurePort;

import java.io.InputStream;

import org.apache.tika.Tika;
import org.springframework.stereotype.Component;

import com.drizzlepal.domains.content.domain.port.TextExtractionPortDomainPort;

/** 文本抽取端口 Apache Tika 实现。 */
@Component
public class TikaTextExtractionInfraPort implements TextExtractionPortDomainPort, InfrastructurePort {

    /** Tika 文本抽取器实例。 */
    private final Tika tika = new Tika();

    @Override
    public String extractText(InputStream inputStream, String mimeType) {
        if (inputStream == null) {
            return "";
        }
        try {
            String text = tika.parseToString(inputStream, new org.apache.tika.metadata.Metadata());
            return text == null ? "" : text.strip();
        } catch (Exception e) {
            return "";
        }
    }

}
