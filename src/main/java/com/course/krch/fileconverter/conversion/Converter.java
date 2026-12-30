package com.course.krch.fileconverter.conversion;

import java.io.IOException;
import java.nio.file.Path;

public interface Converter {

    boolean supports(String fileType);

    void convert(Path input, Path output) throws IOException;
}
