package com.research.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.research.entity.User;

public interface UserService extends IService<User> {

    User getByUsername(String username);
}
