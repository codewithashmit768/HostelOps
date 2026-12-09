package com.hostelops.service;

import com.hostelops.dao.UserDao;
import com.hostelops.exception.AuthenticationException;
import com.hostelops.exception.ValidationException;
import com.hostelops.model.MaintenanceStaff;
import com.hostelops.model.Student;
import com.hostelops.model.User;
import com.hostelops.model.enums.Category;
import com.hostelops.util.ActivityLogger;
import com.hostelops.util.PasswordUtil;
import com.hostelops.util.Validator;

public class AuthService {

    private final UserDao users;

    public AuthService(UserDao users) {
        this.users = users;
    }

    public User login(String email, String password) throws AuthenticationException {
        if (email == null || email.isBlank() || password == null || password.isEmpty()) {
            throw new AuthenticationException("Enter your email and password");
        }
        User user = users.findByEmail(email.trim())
                .orElseThrow(() -> new AuthenticationException("Invalid email or password"));
        if (!PasswordUtil.verify(password, user.getPasswordHash())) {
            ActivityLogger.log(email, "FAILED LOGIN");
            throw new AuthenticationException("Invalid email or password");
        }
        if (!user.isActive()) {
            throw new AuthenticationException("This account has been deactivated");
        }
        ActivityLogger.log(user.getName(), "LOGIN as " + user.getRole());
        return user;
    }

    /** Self-registration is only for students. */
    public Student registerStudent(String name, String email, String password, String phone,
                                   String roomNo, String block) throws ValidationException {
        name = Validator.require("name", name, 3, 100);
        email = Validator.require("email", email, Validator.EMAIL, "use a valid email address").toLowerCase();
        Validator.require("password", password, 6, 50);
        phone = Validator.require("phone", phone, Validator.PHONE, "10-digit mobile number");
        roomNo = Validator.require("room number", roomNo, Validator.ROOM, "e.g. 204 or A-204").toUpperCase();
        block = Validator.require("block", block, 1, 10).toUpperCase();
        ensureEmailFree(email);

        Student s = new Student(name, email, phone, roomNo, block);
        s.setPasswordHash(PasswordUtil.hash(password));
        users.save(s);
        ActivityLogger.log(name, "REGISTERED as student, room " + roomNo);
        return s;
    }

    /** Warden adds maintenance staff accounts. */
    public MaintenanceStaff createStaff(String name, String email, String password, String phone,
                                        Category specialization) throws ValidationException {
        name = Validator.require("name", name, 3, 100);
        email = Validator.require("email", email, Validator.EMAIL, "use a valid email address").toLowerCase();
        Validator.require("password", password, 6, 50);
        phone = Validator.require("phone", phone, Validator.PHONE, "10-digit mobile number");
        ensureEmailFree(email);

        MaintenanceStaff m = new MaintenanceStaff(name, email, phone, specialization);
        m.setPasswordHash(PasswordUtil.hash(password));
        users.save(m);
        ActivityLogger.log("Warden", "ADDED staff " + name + " (" + specialization + ")");
        return m;
    }

    private void ensureEmailFree(String email) throws ValidationException {
        if (users.findByEmail(email).isPresent()) {
            throw new ValidationException("email", "An account with this email already exists");
        }
    }
}
