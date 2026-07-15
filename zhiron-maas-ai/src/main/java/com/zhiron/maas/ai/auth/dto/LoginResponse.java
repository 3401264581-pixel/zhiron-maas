package com.zhiron.maas.ai.auth.dto;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.Set;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@ApiModel(description = "登录响应体")
public class LoginResponse implements Serializable {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty("访问Token")
    private String token;

    @ApiModelProperty("Token过期时间(秒)")
    private Long expiresIn;

    @ApiModelProperty("用户ID")
    private Long userId;

    @ApiModelProperty("用户名")
    private String username;

    @ApiModelProperty("昵称")
    private String nickName;

    @ApiModelProperty("角色列表")
    private Set<String> roles;

    @ApiModelProperty("套餐即将到期提醒")
    private Boolean planExpiringSoon;

    @ApiModelProperty("套餐到期时间")
    private String planExpireTime;
}
