package com.liy.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.liy.common.ResponseResult;
import com.liy.dto.ColumnInfo;
import com.liy.dto.Config;
import com.liy.dto.TableInfo;
import com.liy.dto.Util;
import com.liy.exception.BusinessException;
import com.liy.mapper.SystemConfigMapper;
import com.liy.utils.PageUtil;
import com.liy.vo.system.TableListVO;
import lombok.RequiredArgsConstructor;
import org.beetl.core.Configuration;
import org.beetl.core.GroupTemplate;
import org.beetl.core.Template;
import org.beetl.core.resource.ClasspathResourceLoader;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import javax.lang.model.SourceVersion;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

@Service
@RequiredArgsConstructor
public class GenerateService {
    private final JdbcTemplate jdbcTemplate;
    private final SystemConfigMapper systemConfigMapper;

    private record GeneratedFile(String tab, String path, String content) {}

    public ResponseResult selectListTables() {
        Page<TableListVO> page = systemConfigMapper.selectTables(new Page<>(PageUtil.getPageNo(), PageUtil.getPageSize()));
        return ResponseResult.success(page);
    }

    TableInfo getTableInfo(String tableName) {
        if (tableName == null || !tableName.matches("[A-Za-z_][A-Za-z0-9_]*")) {
            throw new BusinessException("表名无法用于生成 Java 文件");
        }
        TableInfo table = new TableInfo();
        table.setTableName(tableName);
        String sql = """
                SELECT c.COLUMN_NAME, c.ORDINAL_POSITION, c.DATA_TYPE, c.COLUMN_KEY, c.COLUMN_COMMENT, t.TABLE_COMMENT
                FROM information_schema.COLUMNS c
                JOIN information_schema.TABLES t ON t.TABLE_SCHEMA = c.TABLE_SCHEMA AND t.TABLE_NAME = c.TABLE_NAME
                WHERE c.TABLE_SCHEMA = DATABASE() AND c.TABLE_NAME = ?
                ORDER BY c.ORDINAL_POSITION
                """;
        List<ColumnInfo> columns = jdbcTemplate.query(sql, (row, index) -> {
            ColumnInfo column = new ColumnInfo();
            column.setColumnName(row.getString(1));
            column.setEntityColumnName(Util.toEntityName(column.getColumnName()));
            if (!column.getColumnName().matches("[A-Za-z_][A-Za-z0-9_]*")
                    || !SourceVersion.isName(column.getEntityColumnName())) {
                throw new BusinessException("存在无法生成 Java 字段的列名");
            }
            column.setOrdinalPosition(row.getInt(2));
            column.setDataType(row.getString(3));
            column.setFieldType(Util.dbTypeToJavaType(column.getDataType()));
            column.setColumnKey(row.getString(4));
            column.setColumnComment(safeComment(row.getString(5)));
            table.setTableComment(safeComment(row.getString(6)));
            if ("PRI".equals(column.getColumnKey())) {
                if (table.getIdType() != null) {
                    throw new BusinessException("代码生成需要单列主键");
                }
                table.setIdType(column.getFieldType());
            }
            return column;
        }, tableName);
        if (columns.isEmpty()) {
            throw new BusinessException("当前数据库中不存在该表");
        }
        if (table.getIdType() == null) {
            throw new BusinessException("代码生成需要单列主键");
        }
        if (!SourceVersion.isName(Util.toEntityName(tableName)) || !SourceVersion.isName(Util.toEntityTableName(tableName))) {
            throw new BusinessException("表名无法用于生成 Java 类");
        }
        table.setColumns(columns);
        return table;
    }

    private static String safeComment(String comment) {
        return comment == null ? "" : comment.replace("*/", "* /").replace('\\', '/').replaceAll("[\\r\\n]+", " ");
    }

    public ResponseResult preview(String tableName) throws IOException {
        Map<String, String> tabs = new LinkedHashMap<>();
        for (GeneratedFile file : renderFiles(tableName)) {
            tabs.put(file.tab(), file.content());
        }
        return ResponseResult.success(tabs);
    }

    public byte[] download(String tableName) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(bytes, StandardCharsets.UTF_8)) {
            for (GeneratedFile file : renderFiles(tableName)) {
                zip.putNextEntry(new ZipEntry(file.path()));
                zip.write(file.content().getBytes(StandardCharsets.UTF_8));
                zip.closeEntry();
            }
        }
        return bytes.toByteArray();
    }

    private List<GeneratedFile> renderFiles(String tableName) throws IOException {
        TableInfo table = getTableInfo(tableName);
        String name = Util.toEntityTableName(tableName);
        String javaRoot = "src/main/java/com/liy/";
        GroupTemplate group = new GroupTemplate(new ClasspathResourceLoader("beetl-back-end"), Configuration.defaultConfiguration());
        try {
            return List.of(
                    render(group, table, "entity", "vm/java/domain.java.vm", javaRoot + "entity/" + name + ".java"),
                    render(group, table, "mapper-java", "vm/java/mapper.java.vm", javaRoot + "mapper/" + name + "Mapper.java"),
                    render(group, table, "mapper-xml", "vm/xml/mapper.xml.vm", "src/main/resources/mapper/" + name + "Mapper.xml"),
                    render(group, table, "service", "vm/java/service.java.vm", javaRoot + "service/" + name + "Service.java"),
                    render(group, table, "serviceImpl", "vm/java/serviceImpl.java.vm", javaRoot + "service/impl/" + name + "ServiceImpl.java"),
                    render(group, table, "controller", "vm/java/controller.java.vm", javaRoot + "controller/" + name + "Controller.java"));
        } finally {
            group.close();
        }
    }

    private GeneratedFile render(GroupTemplate group, TableInfo table, String templateName, String tab, String path) {
        Template template = group.getTemplate(templateName + ".template");
        template.binding("entityName", Util.toEntityTableName(table.getTableName()));
        template.binding("varName", Util.toEntityName(table.getTableName()));
        template.binding("logicName", Config.logicName);
        template.binding("columns", table.getColumns());
        template.binding("tableName", table.getTableName());
        template.binding("tableComment", table.getTableComment());
        template.binding("idType", table.getIdType());
        return new GeneratedFile(tab, path, template.render());
    }
}
