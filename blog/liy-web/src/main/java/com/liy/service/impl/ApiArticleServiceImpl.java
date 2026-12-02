package com.liy.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.liy.common.RedisConstants;
import com.liy.common.ResponseResult;
import com.liy.dto.article.ArticlePostDTO;
import com.liy.entity.*;
import com.liy.mapper.*;
import com.liy.enums.ReadTypeEnum;
import com.liy.enums.SearchModelEnum;
import com.liy.exception.BusinessException;
import com.liy.handle.RelativeDateFormat;
import com.liy.service.ApiArticleService;
import com.liy.service.RedisService;
import com.liy.service.SystemConfigService;
import com.liy.strategy.context.SearchStrategyContext;
import com.liy.utils.BeanCopyUtil;
import com.liy.utils.IpUtil;
import com.liy.utils.PageUtil;
import com.liy.vo.article.ApiArchiveVO;
import com.liy.vo.article.ApiArticleInfoVO;
import com.liy.vo.article.ApiArticleListVO;
import com.liy.vo.article.ApiArticleSearchVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.util.*;
import java.util.stream.Collectors;

import static com.liy.common.RedisConstants.*;
import static com.liy.common.ResultCode.ERROR_EXCEPTION_MOBILE_CODE;
import static com.liy.common.ResultCode.PARAMS_ILLEGAL;

@Slf4j
@Service
@RequiredArgsConstructor
public class ApiArticleServiceImpl implements ApiArticleService {
    
    private final ArticleMapper articleMapper;


    private final RedisService redisService;

    private final TagsMapper tagsMapper;

    private final CommentMapper commentMapper;

    private final SystemConfigService systemConfigService;

    private final CollectMapper collectMapper;
    private final FollowedMapper followedMapper;

    private final SearchStrategyContext searchStrategyContext;

    /**
     *  获取文章列表
     * @return
     */
    @Override
    public ResponseResult selectArticleList(Integer categoryId,Integer tagId,String orderByDescColumn) {
        Page<ApiArticleListVO> articlePage = articleMapper.selectPublicArticleList(new Page<>(PageUtil.getPageNo(), PageUtil.getPageSize()),
                categoryId,tagId,orderByDescColumn);
        articlePage.getRecords().forEach(item ->{
            setCommentAndLike(item);
//            //获取文章
//            int collectCount = collectMapper.selectCount(new LambdaQueryWrapper<Collect>().eq(Collect::getArticleId, item.getId()));
//            item.setCollectCount(collectCount);
//            //判断当前登录用户是否收藏该文章 标记为收藏
//            if (StpUtil.getLoginIdDefaultNull() != null) {
//                collectCount = collectMapper.selectCount(new LambdaQueryWrapper<Collect>().eq(Collect::getArticleId, item.getId())
//                        .eq(Collect::getUserId,StpUtil.getLoginIdAsString()));
//                item.setIsCollect(collectCount > 0);
//            }
            //格式化时间为几秒前 几分钟前等
            item.setFormatCreateTime(RelativeDateFormat.format(item.getCreateTime()));
        });
        return ResponseResult.success(articlePage);
    }

    /**
     *  获取文章详情
     * @return
     */
    @Override
    public ResponseResult selectArticleInfo(Integer id) {
        ApiArticleInfoVO apiArticleInfoVO = articleMapper.selectArticleByIdToVO(id);
        if (apiArticleInfoVO == null) {
            throw new BusinessException("抱歉，文章不存在");
        }
        //获取收藏量
        Long collectCount = collectMapper.selectCount(new LambdaQueryWrapper<Collect>().eq(Collect::getArticleId, id));
        apiArticleInfoVO.setCollectCount(Math.toIntExact(collectCount));
        //获取标签
        List<Tags> list = tagsMapper.selectTagByArticleId(apiArticleInfoVO.getId());
        apiArticleInfoVO.setTagList(list);
        Long commentCount = commentMapper.selectCount(new LambdaQueryWrapper<Comment>().eq(Comment::getArticleId, id));
        apiArticleInfoVO.setCommentCount(Math.toIntExact(commentCount));
        Object likeCount = redisService.hGet(ARTICLE_LIKE_COUNT, id.toString());
        apiArticleInfoVO.setLikeCount(likeCount == null ? 0 : likeCount);
        // 获取浏览量
        Object value = redisService.hGet(ARTICLE_READING, id.toString());
        if (value instanceof List) {
            // 转换为List并获取大小
            int listSize = ((List<?>) value).size();
            apiArticleInfoVO.setQuantity(apiArticleInfoVO.getQuantity() + listSize);
        }
        Integer readType = apiArticleInfoVO.getReadType();
        //获取当前登录用户是否点赞该文章
        Object userId = StpUtil.getLoginIdDefaultNull();
        if (userId != null){
            String articleLikeKey = ARTICLE_USER_LIKE + userId;
            if (redisService.sIsMember(articleLikeKey, id)) {
                apiArticleInfoVO.setIsLike(true);
                //校验文章用户是否已经点赞过
                if(Objects.equals(readType, ReadTypeEnum.LIKE.index)){
                    apiArticleInfoVO.setActiveReadType(true);
                }
            }
            //校验文章用户是否已经评论过
            if(Objects.equals(readType, ReadTypeEnum.COMMENT.index)){
                Long count = commentMapper.selectCount(new LambdaQueryWrapper<Comment>()
                        .eq(Comment::getUserId, userId).eq(Comment::getArticleId, id));
                if(count != null && count > 0) {
                    apiArticleInfoVO.setActiveReadType(true);
                }
            }

            //校验用户是否收藏文章
            Long collect = collectMapper.selectCount(new LambdaQueryWrapper<Collect>().eq(Collect::getUserId, userId).eq(Collect::getArticleId, id));
            apiArticleInfoVO.setIsCollect(Math.toIntExact(collect));

            //校验用户是否关注该文章作者
            Long followed = followedMapper.selectCount(new LambdaQueryWrapper<Followed>().eq(Followed::getUserId, userId)
                    .eq(Followed::getFollowedUserId, apiArticleInfoVO.getUserId()));
            apiArticleInfoVO.setIsFollowed(Math.toIntExact(followed));
        }

        //校验文章是否已经进行过扫码验证
        if(Objects.equals(readType, ReadTypeEnum.CODE.index)){
            List<Object> cacheList = redisService.getCacheList(RedisConstants.CHECK_CODE_IP);
            String ip = IpUtil.getIp();
            if (cacheList != null && cacheList.contains(ip)) {
                apiArticleInfoVO.setActiveReadType(true);
            }
        }

        if (!Objects.equals(readType, 0) && !apiArticleInfoVO.getActiveReadType()) {
            apiArticleInfoVO.setContent(null);
            apiArticleInfoVO.setContentMd(null);
        }
        return ResponseResult.success(apiArticleInfoVO);
    }

    /**
     *  搜索文章
     * @return
     */
    @Override
    public ResponseResult searchArticle(String keywords) {
        if (StringUtils.isBlank(keywords)) {
            throw new BusinessException(PARAMS_ILLEGAL.getDesc());
        }
        //获取搜索模式（es搜索或mysql搜索）
        SystemConfig systemConfig = systemConfigService.getCustomizeOne();
        String strategy = SearchModelEnum.getStrategy(systemConfig.getSearchModel());
        //搜索逻辑
        Page<ApiArticleSearchVO> page = searchStrategyContext.executeSearchStrategy(strategy, keywords);

        return ResponseResult.success(page);
    }

    /**
     *  获取归档
     * @return
     */
    @Override
    public ResponseResult archive() {
        List<ApiArchiveVO> articleList = articleMapper.selectListArchive();
        //按日期分组
        Map<String, List<ApiArchiveVO>> resultList = articleList.stream().collect(Collectors.groupingBy(ApiArchiveVO::getTime));
        Object[] keyArr = resultList.keySet().toArray();  //获取resultList的所有key值数组
        Arrays.sort(keyArr);
        List<Map<String,Object>> result = new ArrayList<>();
        for (int i = keyArr.length - 1; i >= 0; i--) {
            Map<String,Object> map = new HashMap<>();
            map.put("time",keyArr[i]);
            List<ApiArchiveVO> list = resultList.get(keyArr[i]);
            Collections.sort(list, (o1, o2) -> o2.getFormatTime().compareTo(o1.getFormatTime()));
            map.put("list",list);
            result.add(map);
        }
        return ResponseResult.success(result).putExtra("total",articleList.size());
    }

    /**
     * 文章点赞
     * @param articleId
     * @return
     */
    @Override
    public ResponseResult articleLike(Integer articleId) {
        String userId = StpUtil.getLoginIdAsString();
        // 判断是否点赞
        String articleLikeKey = ARTICLE_USER_LIKE + userId;
        if (redisService.sIsMember(articleLikeKey, articleId)) {
            // 点过赞则删除文章id
            redisService.sRemove(articleLikeKey, articleId);
            // 文章点赞量-1
            redisService.hDecr(ARTICLE_LIKE_COUNT, articleId.toString(), 1L);
        } else {
            // 未点赞则增加文章id
            redisService.sAdd(articleLikeKey, articleId);
            // 文章点赞量+1
            redisService.hIncr(ARTICLE_LIKE_COUNT, articleId.toString(), 1L);
        }

        return ResponseResult.success();
    }

    /**
     * 用户添加文章
     * @param dto
     * @return
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public ResponseResult insertArticle(ArticlePostDTO dto) {
        Article article = submission(dto);
        article.setId(null);
        int insert = articleMapper.insert(article);
        //添加标签
        if (insert > 0 && dto.getTagList() != null && !dto.getTagList().isEmpty()){
            tagsMapper.saveArticleTags(article.getId(),dto.getTagList());
        }
        return ResponseResult.success();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ResponseResult updateMyArticle(ArticlePostDTO dto) {
        Article article = submission(dto);
        int updated = articleMapper.update(article, new LambdaQueryWrapper<Article>()
                .eq(Article::getId, article.getId()).eq(Article::getUserId, article.getUserId()));
        if (updated == 0) {
            throw new BusinessException("文章不存在或不属于当前用户");
        }

        //先删出所有标签
        tagsMapper.deleteByArticleIds(Collections.singletonList(article.getId()));
        //然后新增标签
        if (dto.getTagList() != null && !dto.getTagList().isEmpty()) {
            tagsMapper.saveArticleTags(article.getId(), dto.getTagList());
        }
        return ResponseResult.success();
    }

    private Article submission(ArticlePostDTO dto) {
        if (!Objects.equals(dto.getIsPublish(), 2) && !Objects.equals(dto.getIsPublish(), 3)) {
            throw new BusinessException("请选择保存草稿或提交审核");
        }
        Article article = BeanCopyUtil.copyObject(dto, Article.class);
        article.setUserId(StpUtil.getLoginIdAsString());
        return article;
    }

    @Override
    public ResponseResult readMarkdownFile(MultipartFile file) {
        String fileName = file.getOriginalFilename().split(".md")[0];
        StringBuilder sb = new StringBuilder();
        try {
            InputStream inputStream = file.getInputStream();
            byte[] buffer = new byte[1024];

            int length;
            while ((length = inputStream.read(buffer)) != -1) {
                sb.append(new String(buffer, 0, length));
            }

            inputStream.close();

        } catch (IOException e) {
            log.error("文件读取失败,错误原因:{}", e);
           throw new BusinessException("文件读取失败");
        }
        Map<String, Object> map = new HashMap<>();
        map.put("content", sb.toString());
        map.put("fileName", fileName);
        return ResponseResult.success(map);
    }

    @Override
    public ResponseResult selectArticleByUserId(String userId, Integer type) {
        String viewerId = StpUtil.getLoginIdAsString();
        userId = StringUtils.isNotBlank(userId) ? userId : viewerId;
        if (!viewerId.equals(userId)) {
            type = 1;
        }
        Page<ApiArticleListVO> list = articleMapper.selectMyArticle(new Page<>(PageUtil.getPageNo(), PageUtil.getPageSize()),userId,type);
        list.getRecords().forEach(item ->{
            List<Tags> tags = tagsMapper.selectTagByArticleId(item.getId());
            item.setTagList(tags);

            item.setFormatCreateTime(RelativeDateFormat.format(item.getCreateTime()));
        });
        return ResponseResult.success(list);

    }

    /**
     * 删除我的文章
     * @param id
     * @return
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public ResponseResult deleteMyArticle(Long id) {
        int deleted = articleMapper.delete(new LambdaQueryWrapper<Article>()
                .eq(Article::getId, id).eq(Article::getUserId, StpUtil.getLoginIdAsString()));
        if (deleted == 0) {
            throw new BusinessException("文章不存在或不属于当前用户");
        }
        tagsMapper.deleteByArticleIds(Collections.singletonList(id));
        return ResponseResult.success();
    }

    /**
     * 获取我的文章详情
     * @param id
     * @return
     */
    @Override
    public ResponseResult selectMyArticleInfo(Long id) {
        ArticlePostDTO articlePostDTO = articleMapper.selectMyArticleInfo(id, StpUtil.getLoginIdAsString());
        if (articlePostDTO == null) {
            throw new BusinessException("文章不存在或不属于当前用户");
        }
        List<Tags> tags = tagsMapper.selectTagByArticleId(id);
        List<Long> tagList = tags.stream().map(Tags::getId).collect(Collectors.toList());
        articlePostDTO.setTagList(tagList);
        return ResponseResult.success(articlePostDTO);
    }

    /**
     *  校验文章验证码(验证码通过关注公众号获取)
     * @return
     */
    @Override
    public ResponseResult checkCode(String code) {
        //校验验证码
        String key = RedisConstants.WECHAT_CODE + code;
        if (StringUtils.isBlank(code) || !redisService.deleteObject(key)) {
            throw new BusinessException(ERROR_EXCEPTION_MOBILE_CODE.getDesc());
        }

        //将ip存在redis 有效期一天，当天无需再进行验证码校验
        redisService.setCacheList(CHECK_CODE_IP, Collections.singletonList(IpUtil.getIp()));
        return ResponseResult.success("验证成功");
    }



    /**
     * 设置评论量和点赞量
     * @param item
     */
    private void setCommentAndLike(ApiArticleListVO item) {
        List<Tags> list = tagsMapper.selectTagByArticleId(item.getId());
        Long commentCount = commentMapper.selectCount(new LambdaQueryWrapper<Comment>()
                .eq(Comment::getArticleId, item.getId()));
        //获取点赞数量
        Map<String, Object> map = redisService.getCacheMap(ARTICLE_LIKE_COUNT);
        if (map!= null && map.size() > 0){
            Object obj = map.get(item.getId().toString());
            item.setLikeCount(obj == null ? 0 : obj);
        }
        item.setTagList(list);
        item.setCommentCount(Math.toIntExact(commentCount));
    }
}
