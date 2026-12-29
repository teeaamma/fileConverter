package com.course.krch.fileconverter.conversion.converter;

import com.course.krch.fileconverter.conversion.Converter;
import com.lowagie.text.Document;
import com.lowagie.text.Image;
import com.lowagie.text.Rectangle;
import com.lowagie.text.pdf.PdfWriter;
import org.springframework.stereotype.Component;

import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

@Component
public class ImageConverter implements Converter {
    @Override
    public boolean supports(String fileType) {
        return List.of("png", "jpg", "jpeg").contains(
                fileType.toLowerCase(Locale.ROOT)
        );
    }

    @Override
    public void convert(Path input, Path output) throws IOException {
        Image image = Image.getInstance(input.toString());

        Rectangle pageSize = new Rectangle(image.getWidth(), image.getHeight());

        try (FileOutputStream out = new FileOutputStream(output.toFile());
             Document doc = new Document(pageSize, 0, 0, 0, 0)){
            PdfWriter.getInstance(doc, out);
            doc.open();
            image.setAbsolutePosition(0, 0);
            doc.add(image);
        }
    }
}
