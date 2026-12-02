package com.liy.mapper;

import org.apache.ibatis.builder.xml.XMLMapperBuilder;
import org.apache.ibatis.io.Resources;
import org.apache.ibatis.session.Configuration;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class ArticleMapperTest {
    private final Configuration configuration = new Configuration();

    ArticleMapperTest() throws Exception {
        for (String resource : new String[]{"mapper/ArticleMapper.xml", "mapper/CollectMapper.xml"}) {
            try (InputStream xml = Resources.getResourceAsStream(resource)) {
                new XMLMapperBuilder(xml, configuration, resource, configuration.getSqlFragments()).parse();
            }
        }
    }

    private String sql(String method, Map<String, ?> arguments) {
        return configuration.getMappedStatement(ArticleMapper.class.getName() + "." + method)
                .getBoundSql(arguments).getSql().replaceAll("\\s+", " ").trim();
    }

    @Test
    void sortsPublicArticlesByTheRequestedSupportedField() {
        assertThat(sql("selectPublicArticleList", Map.of("orderByDescColumn", "quantity")))
                .endsWith("a.quantity desc , a.id desc");
        for (String name : new String[]{"create_time", "unknown"}) {
            assertThat(sql("selectPublicArticleList", Map.of("orderByDescColumn", name)))
                    .endsWith("a.create_time desc , a.id desc");
        }
    }

    @Test
    void profileAndCollectionRowsExposeBodyOnlyForPublicReadingMode() {
        String collectionSql = configuration.getMappedStatement(CollectMapper.class.getName() + ".selectCollectList")
                .getBoundSql(Map.of("userId", "reader")).getSql();
        for (String query : new String[]{sql("selectMyArticle", Map.of("userId", "author")), collectionSql}) {
            assertThat(query).contains("CASE WHEN a.read_type = 0 THEN a.content END AS content", "a.summary")
                    .doesNotContain("a.*", "content_md");
        }
    }

    @Test
    void appliesPublicationAndOwnershipFilters() {
        assertThat(sql("selectArticleByIdToVO", Map.of("id", 7))).contains("a.is_publish = 1");
        assertThat(sql("selectRecommendArticle", Map.of())).contains("is_publish = 1");
        assertThat(sql("selectMyArticleInfo", Map.of("id", 7, "userId", "owner")))
                .endsWith("where id = ? and user_id = ?");
        assertThat(sql("selectMyArticle", Map.of("userId", "owner", "type", 0)))
                .contains("a.is_publish = ?");
    }
}
