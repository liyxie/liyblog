package com.liy.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import cn.hutool.json.JSONUtil;
import cn.hutool.crypto.digest.DigestUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.liy.common.Constants;
import com.liy.common.RedisConstants;
import com.liy.common.ResponseResult;
import com.liy.config.satoken.OnlineUser;
import com.liy.dto.user.SystemUserDTO;
import com.liy.dto.user.UserPasswordDTO;
import com.liy.entity.Menu;
import com.liy.entity.User;
import com.liy.exception.BusinessException;
import com.liy.mapper.UserMapper;
import com.liy.config.FileConfig;
import com.liy.service.MenuService;
import com.liy.service.RedisService;
import com.liy.service.UserService;
import com.liy.utils.AesEncryptUtil;
import com.liy.utils.BeanCopyUtil;
import com.liy.utils.PageUtil;
import com.liy.vo.menu.RouterVO;
import com.liy.vo.user.SystemUserInfoVO;
import com.liy.vo.user.SystemUserVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.ObjectUtils;

import java.util.*;

import static com.liy.common.ResultCode.ERROR_USER_NOT_EXIST;

/**
 * @author liy
 * @description:
 * @date 2021/7/30 17:25
 */
@Slf4j
@Service
@RequiredArgsConstructor(onConstructor = @__(@Autowired))
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements UserService {

    private final MenuService menuService;

    private final RedisService redisService;

    private final FileConfig fileConfig;


    /**
     * 用户列表
     * @param username
     * @param loginType
     * @return
     */
    @Override
    public ResponseResult selectUserPage(String username, Integer loginType) {
        Page<SystemUserInfoVO> page = baseMapper.selectPageRecord(new Page<>(PageUtil.getPageNo(), PageUtil.getPageSize()), username, loginType);
        page.getRecords().forEach(u -> u.setAvatar(fileConfig.buildUrl(u.getAvatar())));
        return ResponseResult.success(page);
    }

    /**
     * 用户详情
     * @param id
     * @return
     */
    @Override
    public ResponseResult selectUserById(String id) {
        SystemUserVO user = baseMapper.getById(id);
        if (user != null) {
            user.setAvatar(fileConfig.buildUrl(user.getAvatar()));
        }
        return ResponseResult.success(user);
    }

    /**
     *  添加用户
     * @param dto
     * @return
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public ResponseResult addUser(SystemUserDTO dto) {
        Long count = baseMapper.selectCount(new LambdaQueryWrapper<User>().eq(User::getUsername,dto.getUsername()));
        if (count > 0 ){
            throw new BusinessException("用户名已存在!");
        }
        User user = BeanCopyUtil.copyObject(dto,User.class);
        user.setAvatar(fileConfig.stripDomain(user.getAvatar()));
        user.setPassword(AesEncryptUtil.aesEncrypt(user.getPassword()));
        baseMapper.insert(user);
        user.setPassword(null);
        return ResponseResult.success(user);
    }

    /**
     *  修改用户
     * @param user
     * @return
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public ResponseResult updateUser(User user) {
        // 密码由专用接口校验并加密，资料编辑只更新个人资料和角色。
        user = User.builder().id(user.getId()).username(user.getUsername())
                .nickname(user.getNickname()).avatar(fileConfig.stripDomain(user.getAvatar())).intro(user.getIntro())
                .bjCover(fileConfig.stripDomain(user.getBjCover())).webSite(user.getWebSite())
                .roleId(user.getRoleId()).status(user.getStatus()).build();
        baseMapper.updateById(user);
        return ResponseResult.success();
    }

    /**
     * 删除用户
     * @param ids
     * @return
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public ResponseResult deleteUSer(List<String> ids) {
        baseMapper.deleteByIds(ids);
        return ResponseResult.success();
    }

    /**
     * 获取当前登录用户详情
     * @return
     */
    @Override
    public ResponseResult getCurrentUserInfo() {
        SystemUserVO user = baseMapper.getById(StpUtil.getLoginIdAsString());
        user.setAvatar(fileConfig.buildUrl(user.getAvatar()));
        List<String> list = menuService.selectButtonPermissions(user.getId());
        user.setPerms(list);
        return ResponseResult.success(user);
    }

    /**
     * 获取当前登录用户所拥有的菜单权限
     * @return
     */
    @Override
    public ResponseResult getCurrentUserMenu() {
        List<Menu> menus;
        if (StpUtil.hasRole(Constants.ADMIN_CODE)) {
            menus = menuService.list();
        }else {
            List<Integer> menuIds = baseMapper.getMenuId(StpUtil.getLoginIdAsString());
            menus = menuService.listByIds(menuIds);
        }

        List<RouterVO> routerVOS = menuService.buildRouterTree(menus);
        return ResponseResult.success(routerVOS);
    }


    /**
     * 修改密码
     * @return
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public ResponseResult updatePassword(UserPasswordDTO passwordDTO) {

        User user = baseMapper.selectById(StpUtil.getLoginIdAsString());
        if (ObjectUtils.isEmpty(user)) {
            throw new BusinessException(ERROR_USER_NOT_EXIST.getDesc());
        }

        boolean isValid = AesEncryptUtil.validate(user.getPassword(),passwordDTO.getOldPassword());
        if (!isValid) {
            throw new BusinessException("旧密码校验不通过");
        }

        String newPassword = AesEncryptUtil.aesEncrypt(passwordDTO.getNewPassword());
        user.setPassword(newPassword);
        baseMapper.updateById(user);
        return ResponseResult.success("修改成功");
    }

    /**
     * 在线用户
     * @param keywords
     * @return
     */
    @Override
    public ResponseResult listOnlineUsers(String keywords) {

        Collection<String> keys = redisService.keys(RedisConstants.LOGIN_TOKEN + "*");
        String search = StringUtils.trimToEmpty(keywords);
        List<OnlineUser> users = redisService.getCacheObjects(keys).stream()
                .filter(Objects::nonNull)
                .map(value -> JSONUtil.toBean(value.toString(), OnlineUser.class))
                .filter(user -> search.isEmpty() || StringUtils.containsIgnoreCase(user.getNickname(), search))
                .sorted(Comparator.comparing(OnlineUser::getLoginTime, Comparator.nullsLast(Comparator.reverseOrder()))
                        .thenComparing(OnlineUser::getTokenValue, Comparator.nullsLast(Comparator.naturalOrder())))
                .toList();
        long pageSize = Math.min(Integer.MAX_VALUE, Math.max(1L, PageUtil.getPageSize()));
        long pageIndex = Math.min(users.size(), Math.max(1L, PageUtil.getPageNo()) - 1);
        int start = (int) Math.min(users.size(), pageIndex * pageSize);
        int end = (int) Math.min(users.size(), start + pageSize);
        List<OnlineUser> records = users.subList(start, end);
        for (OnlineUser record : records) {
            if (record.getTokenValue() != null) {
                record.setTokenValue(DigestUtil.sha256Hex(record.getTokenValue()));
            }
        }
        return ResponseResult.success(Map.of("total", users.size(), "records", records));
    }

    /**
     * 踢人下线
     * @param token
     * @return
     */
    @Override
    public ResponseResult kick(String token) {
        for (String key : redisService.keys(RedisConstants.LOGIN_TOKEN + "*")) {
            String sessionToken = key.substring(RedisConstants.LOGIN_TOKEN.length());
            if (DigestUtil.sha256Hex(sessionToken).equals(token)) {
                StpUtil.logoutByTokenValue(sessionToken);
                redisService.deleteObject(key);
                break;
            }
        }
        return ResponseResult.success();
    }
}
