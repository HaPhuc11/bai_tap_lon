package com.uet.auction.server.dao;

import com.uet.auction.common.model.User;
import java.util.List;

public interface IUserRepository {
    boolean registerUser(User user, String rawPassword);
    User authenticate(String username, String password);
    User findByUsername(String username);
    List<User> getAllUsers();
}
