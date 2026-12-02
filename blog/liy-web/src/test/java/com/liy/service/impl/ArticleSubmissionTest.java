package com.liy.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.liy.dto.article.ArticlePostDTO;
import com.liy.entity.Article;
import com.liy.exception.BusinessException;
import com.liy.mapper.ArticleMapper;
import com.liy.mapper.TagsMapper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.Test;
import com.liy.config.FileConfig;
import org.mockito.MockedStatic;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ArticleSubmissionTest {
    private final ArticleMapper articles = mock(ArticleMapper.class);
    private final TagsMapper tags = mock(TagsMapper.class);
    private final ApiArticleServiceImpl service = new ApiArticleServiceImpl(
            articles, null, tags, null, null, null, null, null, mock(FileConfig.class));

    @Test
    void authorCanEditADraftWithoutSupplyingAnOwnerOrTags() {
        ArticlePostDTO post = new ArticlePostDTO();
        post.setId(7L);
        post.setIsPublish(3);
        try (MockedStatic<StpUtil> session = mockStatic(StpUtil.class)) {
            session.when(StpUtil::getLoginIdAsString).thenReturn("owner");
            TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), "test"), Article.class);
            when(articles.update(any(Article.class), any())).thenAnswer(call -> {
                Article article = call.getArgument(0);
                assertThat(article.getUserId()).isEqualTo("owner");
                LambdaQueryWrapper<Article> filter = call.getArgument(1);
                assertThat(filter.getSqlSegment()).contains("id =", "user_id =");
                assertThat(filter.getParamNameValuePairs()).containsValues(7L, "owner");
                return 1;
            });
            service.updateMyArticle(post);
        }
        verify(tags).deleteByArticleIds(List.of(7L));
        verifyNoMoreInteractions(tags);
    }

    @Test
    void missingArticleLeavesTagsUntouched() {
        try (MockedStatic<StpUtil> session = mockStatic(StpUtil.class)) {
            session.when(StpUtil::getLoginIdAsString).thenReturn("owner");
            assertThatThrownBy(() -> service.selectMyArticleInfo(99L)).isInstanceOf(BusinessException.class);
            verify(articles).selectMyArticleInfo(99L, "owner");
            assertThatThrownBy(() -> service.deleteMyArticle(99L)).isInstanceOf(BusinessException.class);
        }
        verifyNoInteractions(tags);
    }
}
