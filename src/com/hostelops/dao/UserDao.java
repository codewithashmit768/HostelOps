package com.hostelops.dao;

import com.hostelops.model.User;
import com.hostelops.model.enums.Role;

import java.util.List;
import java.util.Optional;

public interface UserDao extends Repository<User> {

    Optional<User> findByEmail(String email);

    List<User> findByRole(Role role);
}
