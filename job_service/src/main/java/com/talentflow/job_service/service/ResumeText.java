package com.talentflow.job_service.service;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import javax.xml.stream.XMLInputFactory;
import javax.xml.stream.XMLStreamConstants;
import javax.xml.stream.XMLStreamException;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.concurrent.Semaphore;
import java.util.regex.Pattern;
import java.util.zip.ZipInputStream;

@Component
public class ResumeText {
    public static final int MAX_TEXT = 12_000;
    private static final int MAX_FILE = 2 * 1024 * 1024;
    private static final int MAX_DOCX_ENTRY = 512 * 1024;
    private static final int MAX_DOCX_SCAN = 8 * 1024 * 1024;
    private static final String WORD_XML = "http://schemas.openxmlformats.org/wordprocessingml/2006/main";
    private static final String STRICT_WORD_XML = "http://purl.oclc.org/ooxml/wordprocessingml/main";
    private static final Pattern EMAIL = Pattern.compile("(?i)[\\p{Alnum}._%+\\-]{1,64}@[\\p{Alnum}.\\-]{1,253}\\.[a-z]{2,63}");
    private static final Pattern LINK = Pattern.compile("(?i)(?:https?://|www\\.)[^\\s<>]+");
    private static final Pattern PHONE = Pattern.compile("(?<![\\p{L}\\d])\\+?\\(?\\d(?:[(). -]{0,3}\\d){8,14}(?![\\p{L}\\d])");

    private final Semaphore extractionSlots = new Semaphore(2);

    public String extract(MultipartFile file) {
        if (file.isEmpty() || file.getSize() > MAX_FILE) {
            throw invalid("Choose a PDF or DOCX file up to 2 MB.");
        }
        if (!extractionSlots.tryAcquire()) {
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "Document extraction is busy. Try again shortly.");
        }
        try {
            byte[] data = file.getBytes();
            String name = file.getOriginalFilename() == null ? "" : file.getOriginalFilename().toLowerCase(Locale.ROOT);
            String magic = new String(data, 0, Math.min(data.length, 5), StandardCharsets.US_ASCII);
            String text;
            if (name.endsWith(".pdf") && magic.startsWith("%PDF-")) {
                text = pdf(data);
            } else if (name.endsWith(".docx") && magic.startsWith("PK\003\004")) {
                text = docx(data);
            } else {
                throw invalid("Choose a valid PDF or DOCX file.");
            }
            if (text.length() > MAX_TEXT) {
                throw tooMuchText();
            }
            text = redact(text).strip();
            if (text.isEmpty()) {
                throw invalid("This file has no extractable text. You can paste the résumé text instead.");
            }
            if (text.length() > MAX_TEXT) {
                throw tooMuchText();
            }
            return text;
        } catch (IOException | XMLStreamException ex) {
            throw invalid("The file could not be read. Choose another file or paste the text.");
        } finally {
            extractionSlots.release();
        }
    }

    public static String redact(String text) {
        String withoutLinks = LINK.matcher(text).replaceAll("[link removed]");
        String withoutEmail = EMAIL.matcher(withoutLinks).replaceAll("[email removed]");
        return PHONE.matcher(withoutEmail).replaceAll("[phone removed]");
    }

    private static String pdf(byte[] data) throws IOException {
        try (var document = Loader.loadPDF(data)) {
            if (document.getNumberOfPages() > 12 || document.isEncrypted()) {
                throw invalid("Choose an unencrypted PDF with up to 12 pages.");
            }
            var stripper = new PDFTextStripper();
            stripper.setSortByPosition(true);
            var text = new StringBuilder();
            stripper.writeText(document, new Writer() {
                @Override
                public void write(char[] chars, int offset, int length) {
                    if (text.length() + length > MAX_TEXT) {
                        throw tooMuchText();
                    }
                    text.append(chars, offset, length);
                }

                @Override
                public void flush() {
                }

                @Override
                public void close() {
                }
            });
            return text.toString();
        }
    }

    private static String docx(byte[] data) throws IOException, XMLStreamException {
        try (var zip = new ZipInputStream(new ByteArrayInputStream(data))) {
            byte[] buffer = new byte[8192];
            int scanned = 0;
            for (var entry = zip.getNextEntry(); entry != null; entry = zip.getNextEntry()) {
                if (entry.getName().equals("word/document.xml")) {
                    byte[] xml = zip.readNBytes(MAX_DOCX_ENTRY + 1);
                    if (xml.length > MAX_DOCX_ENTRY) {
                        throw invalid("The DOCX document body is too large.");
                    }
                    return wordText(xml);
                }
                for (int read; (read = zip.read(buffer)) != -1; ) {
                    scanned += read;
                    if (scanned > MAX_DOCX_SCAN) {
                        throw invalid("The DOCX archive is too large.");
                    }
                }
            }
        }
        throw invalid("The DOCX document body is missing.");
    }

    private static String wordText(byte[] xml) throws XMLStreamException {
        var factory = XMLInputFactory.newDefaultFactory();
        factory.setProperty(XMLInputFactory.SUPPORT_DTD, false);
        factory.setProperty(XMLInputFactory.IS_SUPPORTING_EXTERNAL_ENTITIES, false);
        var reader = factory.createXMLStreamReader(new ByteArrayInputStream(xml));
        var text = new StringBuilder();
        try {
            while (reader.hasNext()) {
                int event = reader.next();
                if (event == XMLStreamConstants.DTD) {
                    throw invalid("The DOCX contains an unsupported XML declaration.");
                }
                if ((event != XMLStreamConstants.START_ELEMENT && event != XMLStreamConstants.END_ELEMENT)
                        || !(WORD_XML.equals(reader.getNamespaceURI()) || STRICT_WORD_XML.equals(reader.getNamespaceURI()))) {
                    continue;
                }
                if (event == XMLStreamConstants.START_ELEMENT && reader.getLocalName().equals("t")) {
                    text.append(reader.getElementText());
                } else if (event == XMLStreamConstants.END_ELEMENT && reader.getLocalName().equals("p")) {
                    text.append('\n');
                } else if (event == XMLStreamConstants.START_ELEMENT && reader.getLocalName().equals("tab")) {
                    text.append(' ');
                }
            }
            return text.toString();
        } finally {
            reader.close();
        }
    }

    private static ResponseStatusException invalid(String reason) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, reason);
    }

    private static ResponseStatusException tooMuchText() {
        return invalid("The extracted text exceeds 12,000 characters. Paste the relevant sections instead.");
    }
}
