package com.ljw.dto;

import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 修改个人资料入参。
 *
 * <p>只允许改昵称与头像。用户名、角色、状态不可自助修改——
 * 改密走独立接口（需要校验原密码）。</p>
 */
@Data
public class UpdateProfileCommand {

    @Size(max = 50, message = "昵称不能超过 50 个字符")
    private String nickname;

    @Size(max = 255, message = "头像地址过长")
    private String avatar;
}
