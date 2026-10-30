package com.drizzlepal.domains.content.domain.port;

import java.io.InputStream;

import com.drizzlepal.domains.common.domain.port.DomainPort;

/** 文本抽取端口（从文件二进制流中提取纯文本内容）。 */
public interface TextExtractionPortDomainPort extends DomainPort {

    /** 从输入流中抽取纯文本，失败返回空字符串（永不抛异常）。 */
    String extractText(InputStream inputStream, String mimeType);

}
