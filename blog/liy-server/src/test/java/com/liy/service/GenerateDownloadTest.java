package com.liy.service;

import com.liy.dto.ColumnInfo;
import com.liy.dto.TableInfo;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.tools.ToolProvider;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class GenerateDownloadTest {
    @Test
    void previewAndZipContainTheSameCompilableSources(@TempDir Path directory) throws Exception {
        ColumnInfo id = new ColumnInfo();
        id.setColumnName("id");
        id.setEntityColumnName("id");
        id.setFieldType("Long");
        id.setColumnKey("PRI");
        id.setColumnComment("主键");
        TableInfo table = new TableInfo();
        table.setIdType("Long");
        table.setTableComment("书目");
        table.setTableName("book_record");
        table.setColumns(List.of(id));
        GenerateService generator = spy(new GenerateService(null, null));
        doReturn(table).when(generator).getTableInfo("book_record");
        Map<?, ?> preview = (Map<?, ?>) generator.preview("book_record").getData();
        assertThat(preview).hasSize(6);
        List<String> compilerArgs = new ArrayList<>(List.of("-encoding", "UTF-8", "-proc:none",
                "-classpath", System.getProperty("java.class.path"), "-d", directory.toString()));
        int count = 0;
        try (ZipInputStream zip = new ZipInputStream(new ByteArrayInputStream(generator.download("book_record")))) {
            for (ZipEntry entry; (entry = zip.getNextEntry()) != null; count++) {
                byte[] content = zip.readAllBytes();
                assertThat(preview.containsValue(new String(content, StandardCharsets.UTF_8))).isTrue();
                Path file = directory.resolve(entry.getName()).normalize();
                assertThat(file.startsWith(directory)).isTrue();
                Files.createDirectories(file.getParent());
                Files.write(file, content);
                if (entry.getName().endsWith(".java")) {
                    compilerArgs.add(file.toString());
                }
            }
        }
        assertThat(count).isEqualTo(6);
        assertThat(ToolProvider.getSystemJavaCompiler().run(null, null, null, compilerArgs.toArray(String[]::new))).isZero();
    }
}
