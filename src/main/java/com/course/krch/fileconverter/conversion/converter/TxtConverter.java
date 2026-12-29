package com.course.krch.fileconverter.conversion.converter;

import com.course.krch.fileconverter.conversion.Converter;
import com.course.krch.fileconverter.exception.conversion.InvalidFileEncodingException;
import com.lowagie.text.Document;
import com.lowagie.text.Font;
import com.lowagie.text.Paragraph;
import com.lowagie.text.pdf.BaseFont;
import com.lowagie.text.pdf.PdfWriter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.MalformedInputException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

@Component
public class TxtConverter implements Converter {

    private final Font font;

    public TxtConverter(
            @Value("${converter.font.path:fonts/NotoSans-Regular.ttf}") String fontPath,
            @Value("${converter.font.size:11}") int fontSize
    ) {
        try (InputStream in = new ClassPathResource(fontPath).getInputStream()) {
            byte[] fontBytes = in.readAllBytes();
            BaseFont baseFont = BaseFont.createFont(
                    fontPath, BaseFont.IDENTITY_H, BaseFont.EMBEDDED, true, fontBytes, null
            );
            this.font = new Font(baseFont, fontSize);
        } catch (IOException e) {
            throw new IllegalStateException("Не удалось загрузить шрифт для PDF по пути: " + fontPath, e);
        }
    }

    @Override
    public boolean supports(String fileType) {
        return "txt".equalsIgnoreCase(fileType);
    }

    @Override
    public void convert(Path input, Path output) throws IOException {
        try (BufferedReader reader = Files.newBufferedReader(input, StandardCharsets.UTF_8);
             FileOutputStream out = new FileOutputStream(output.toFile());
             Document doc = new Document()) {
            PdfWriter.getInstance(doc, out);
            doc.open();

            String line;
            while ((line = reader.readLine()) != null) {
                doc.add(new Paragraph(line, font));
            }
        } catch (MalformedInputException e) {
            throw new InvalidFileEncodingException("Ошибка кодировки в файле", e);
        }
    }
}
