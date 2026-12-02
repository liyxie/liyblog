package com.liy.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import cn.dev33.satoken.annotation.SaCheckRole;
import com.liy.common.Constants;
import com.liy.annotation.OperationLogger;
import com.liy.common.ResponseResult;
import com.liy.dto.user.SystemUserDTO;
import com.liy.dto.user.UserPasswordDTO;
import com.liy.entity.User;
import com.liy.service.UserService;
import jakarta.validation.Valid;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * @author blue
 * @description:
 * @date 2021/7/30 17:12
 */
@RestController
@RequestMapping("/system/user")
@Tag(name = "系统用户管理-接口")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @GetMapping(value = "/list")
    @Operation(summary = "用户列表")
    public ResponseResult selectUserPage(String username, Integer loginType) {
        return userService.selectUserPage(username,loginType);
    }

    @PostMapping(value = "/add")
    @SaCheckPermission("system:user:add")
    @Operation(summary = "添加用户")
    @OperationLogger(value = "添加用户")
    public ResponseResult addUser(@Valid @RequestBody SystemUserDTO user) {
        return userService.addUser(user);
    }

    @GetMapping(value = "/info/{id}")
    @Operation(summary = "用户详情")
    public ResponseResult selectUserById(@PathVariable String id) {
        return userService.selectUserById(id);
    }

    @PutMapping(value = "/update")
    @SaCheckPermission("system:user:update")
    @Operation(summary = "修改用户")
    @OperationLogger(value = "修改用户")
    public ResponseResult updateUser(@RequestBody User user) {
        return userService.updateUser(user);
    }

    @RequestMapping(value = "/delete",method = RequestMethod.DELETE)
    @SaCheckPermission("system:user:delete")
    @Operation(summary = "删除用户")
    @OperationLogger(value = "删除用户")
    public ResponseResult deleteUSer(@RequestBody List<String> ids) {
        return userService.deleteUSer(ids);
    }

    @GetMapping(value = "/getCurrentUserInfo")
    @Operation(summary = "获取当前登录用户信息")
    public ResponseResult getCurrentUserInfo() {
        return userService.getCurrentUserInfo();
    }

    @GetMapping(value = "/getUserMenu")
    @Operation(summary = "获取用户菜单")
    public ResponseResult getCurrentUserMenu() {
        return userService.getCurrentUserMenu();
    }

    @PostMapping(value = "/updatePassword")
    @SaCheckPermission("system:user:updatePassword")
    @Operation(summary = "修改密码")
    @OperationLogger(value = "修改密码")
    public ResponseResult updatePassword(@RequestBody UserPasswordDTO userPasswordDTO) {
        return userService.updatePassword(userPasswordDTO);
    }

    @SaCheckRole(Constants.ADMIN_CODE)
    @GetMapping(value = "/online")
    @Operation(summary = "查看在线用户")
    public ResponseResult listOnlineUsers(String keywords) {
        return userService.listOnlineUsers(keywords);
    }

    @GetMapping(value = "/kick")
    @SaCheckPermission("system:user:kick")
    @OperationLogger(value = "踢人下线")
    @Operation(summary = "踢人下线")
    public ResponseResult kick(String token) {
        return userService.kick(token);
    }
}
