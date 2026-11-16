package com.uet.auction.common.model;

public abstract class User extends Entity {

    private String username;
    private String password;
    private String email;

    public User(String username, String password, String email) {
        super();

        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException("Tên đăng nhập không được để trống");
        }

        if (password == null || password.isBlank()) {
            throw new IllegalArgumentException("Mật khẩu không được để trống");
        }

        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException("Email không được để trống");
        }

        this.username = username;
        this.password = password;
        this.email = email;
    }
    public User(String username, String password) {
        this(username, password, username + "@auction.uet.vn");
    }

    public User(String id, String username, String password, String email) {
        super(id);

        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException("Tên đăng nhập không được để trống");
        }

        if (password == null || password.isBlank()) {
            throw new IllegalArgumentException("Mật khẩu không được để trống");
        }

        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException("Email không được để trống");
        }

        this.username = username;
        this.password = password;
        this.email = email;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException("Tên đăng nhập không được để trống");
        }

        this.username = username;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException("Email không được để trống");
        }

        this.email = email;
    }

    public boolean checkPassword(String input) {
        return password != null && password.equals(input);
    }

    public void changePassword(String oldPassword, String newPassword) {
        if (!checkPassword(oldPassword)) {
            throw new IllegalArgumentException("Mật khẩu cũ không đúng");
        }

        if (newPassword == null || newPassword.isBlank()) {
            throw new IllegalArgumentException("Mật khẩu mới không được để trống");
        }

        this.password = newPassword;
    }

    public abstract String getRole();

    @Override
    public void printInfo() {
        System.out.println("[" + getRole() + "] "
                + username + " (ID=" + getId()
                + ", Email=" + email + ")");
    }
}
