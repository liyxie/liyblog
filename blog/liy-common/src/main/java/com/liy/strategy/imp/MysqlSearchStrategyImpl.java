package com.liy.strategy.imp;


import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.springframework.web.util.HtmlUtils;
import com.liy.mapper.ArticleMapper;
import com.liy.strategy.SearchStrategy;
import com.liy.utils.PageUtil;
import com.liy.vo.article.ApiArticleSearchVO;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;



@Service("mysqlSearch")
@RequiredArgsConstructor(onConstructor = @__(@Autowired))
public class MysqlSearchStrategyImpl implements SearchStrategy {

    private final ArticleMapper articleMapper;

    @Override
    public Page<ApiArticleSearchVO> searchArticle(String keywords){
        // 搜索文章
        Page<ApiArticleSearchVO> articlePage = articleMapper.selectSearchArticle(new Page<>(PageUtil.getPageNo(), PageUtil.getPageSize()),
                keywords);
        //高亮处理
        String term = HtmlUtils.htmlEscape(keywords);
        articlePage.getRecords().forEach(item -> {
            String title = HtmlUtils.htmlEscape(item.getTitle());
            item.setTitle(title.replace(term, "<mark>" + term + "</mark>"));
        });

        return articlePage;
    }
}
