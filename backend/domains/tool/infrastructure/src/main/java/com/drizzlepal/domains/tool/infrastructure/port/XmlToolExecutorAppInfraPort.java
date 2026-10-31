package com.drizzlepal.domains.tool.infrastructure.port;

import com.drizzlepal.domains.common.infrastructure.port.InfrastructurePort;

import java.io.StringReader;
import java.io.StringWriter;
import java.util.Map;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;

import org.springframework.stereotype.Component;
import org.w3c.dom.Document;
import org.xml.sax.InputSource;

import com.drizzlepal.domains.tool.application.port.ToolExecutorAppPort;
import com.drizzlepal.domains.tool.domain.exception.ToolExecutionExceptionDomainException;

/** XML 格式化/压缩/校验工具执行器。 */
@Component
public class XmlToolExecutorAppInfraPort implements ToolExecutorAppPort, InfrastructurePort {

    @Override
    public String code() {
        return "xml-format";
    }

    @Override
    public Map<String, Object> execute(Map<String, Object> params) {
        String action = ExecutorParamsDomainInfraPort.action(params, "format");
        String text = ExecutorParamsDomainInfraPort.requireStr(params, "text", "XML 内容");
        Document document = parse(text);
        switch (action) {
            case "format" :
            case "pretty" :
                return Map.of("result", transform(document, true));
            case "minify" :
                return Map.of("result", transform(document, false));
            case "validate" :
                return Map.of("valid", true, "root", document.getDocumentElement().getTagName());
            default :
                throw new ToolExecutionExceptionDomainException("不支持的动作: " + action);
        }
    }

    private Document parse(String text) {
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            factory.setXIncludeAware(false);
            factory.setExpandEntityReferences(false);
            return factory.newDocumentBuilder().parse(new InputSource(new StringReader(text)));
        } catch (Exception ex) {
            throw new ToolExecutionExceptionDomainException("XML 解析失败: " + ex.getMessage(), ex);
        }
    }

    private String transform(Document document, boolean pretty) {
        try {
            TransformerFactory factory = TransformerFactory.newInstance();
            factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
            Transformer transformer = factory.newTransformer();
            transformer.setOutputProperty(OutputKeys.OMIT_XML_DECLARATION, "no");
            transformer.setOutputProperty(OutputKeys.ENCODING, "UTF-8");
            transformer.setOutputProperty(OutputKeys.INDENT, pretty ? "yes" : "no");
            if (pretty) {
                transformer.setOutputProperty("{http://xml.apache.org/xslt}indent-amount", "2");
            }
            StringWriter writer = new StringWriter();
            transformer.transform(new DOMSource(document), new StreamResult(writer));
            return writer.toString();
        } catch (Exception ex) {
            throw new ToolExecutionExceptionDomainException("XML 格式化失败", ex);
        }
    }

}
