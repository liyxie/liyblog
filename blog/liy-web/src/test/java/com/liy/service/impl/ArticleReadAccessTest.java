package com.liy.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.liy.mapper.*;
import com.liy.exception.BusinessException;
import com.liy.service.RedisService;
import com.liy.utils.IpUtil;
import com.liy.vo.article.ApiArticleInfoVO;
import org.junit.jupiter.api.Test;
import com.liy.config.FileConfig;
import org.mockito.MockedStatic;

import java.util.List;

import static com.liy.common.RedisConstants.ARTICLE_USER_LIKE;
import static com.liy.common.RedisConstants.CHECK_CODE_IP;
import static com.liy.common.RedisConstants.WECHAT_CODE;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ArticleReadAccessTest {
    private final ArticleMapper articles = mock(ArticleMapper.class);
    private final RedisService redis = mock(RedisService.class);
    private final CommentMapper comments = mock(CommentMapper.class);
    private final ApiArticleServiceImpl service = new ApiArticleServiceImpl(articles, redis, mock(TagsMapper.class),
            comments, null, mock(CollectMapper.class), mock(FollowedMapper.class), null, mock(FileConfig.class));

    private ApiArticleInfoVO detail(Integer readType) {
        // MyBatis returns a fresh result for every HTTP request.
        ApiArticleInfoVO article = new ApiArticleInfoVO();
        article.setId(7L);
        article.setReadType(readType);
        article.setTitle("Headline");
        article.setSummary("Public preview");
        article.setContent("<p>Private HTML</p>");
        article.setContentMd("Private Markdown");
        when(articles.selectArticleByIdToVO(7)).thenReturn(article);
        return (ApiArticleInfoVO) service.selectArticleInfo(7).getData();
    }

    private void assertLocked(ApiArticleInfoVO article) throws Exception {
        assertThat(article.getActiveReadType()).isFalse();
        assertThat(article.getContent()).isNull();
        assertThat(article.getContentMd()).isNull();
        assertThat(new ObjectMapper().writeValueAsString(article))
                .contains("Headline", "Public preview").doesNotContain("Private HTML", "Private Markdown");
    }

    @Test
    void anonymousReaderGetsOnlyPublicContentOrAuthorizedPreview() throws Exception {
        try (MockedStatic<StpUtil> session = mockStatic(StpUtil.class);
             MockedStatic<IpUtil> ip = mockStatic(IpUtil.class)) {
            ip.when(IpUtil::getIp).thenReturn("test-reader");
            ApiArticleInfoVO ordinary = detail(0);
            assertThat(ordinary.getContent()).contains("Private HTML");
            assertThat(ordinary.getContentMd()).isEqualTo("Private Markdown");
            for (Integer type : new Integer[]{1, 2, 3, null, 99}) assertLocked(detail(type));
            when(redis.getCacheList(CHECK_CODE_IP)).thenReturn(List.of("test-reader"));
            assertThat(detail(3).getContentMd()).isEqualTo("Private Markdown");
            assertLocked(detail(2));
        }
    }

    @Test
    void verificationConsumesTheCodeOnceAndAppendsOnlyTheNewGrant() {
        when(redis.deleteObject(WECHAT_CODE + "1234")).thenReturn(true, false);
        try (MockedStatic<IpUtil> ip = mockStatic(IpUtil.class)) {
            ip.when(IpUtil::getIp).thenReturn("test-reader");
            service.checkCode("1234");
            assertThatThrownBy(() -> service.checkCode("1234")).isInstanceOf(BusinessException.class);
            verify(redis, times(1)).setCacheList(CHECK_CODE_IP, List.of("test-reader"));
        }
    }

    @Test
    void likesAndCommentsUnlockOnlyTheirOwnReadingMode() throws Exception {
        try (MockedStatic<StpUtil> session = mockStatic(StpUtil.class)) {
            session.when(StpUtil::getLoginIdDefaultNull).thenReturn("reader");
            assertLocked(detail(2));
            when(redis.sIsMember(ARTICLE_USER_LIKE + "reader", 7)).thenReturn(true);
            assertThat(detail(2).getContent()).contains("Private HTML");
            assertLocked(detail(1));
            when(comments.selectCount(any())).thenReturn(1L);
            assertThat(detail(1).getContentMd()).isEqualTo("Private Markdown");
            when(redis.sIsMember(ARTICLE_USER_LIKE + "reader", 7)).thenReturn(false);
            assertLocked(detail(2));
        }
    }
}
