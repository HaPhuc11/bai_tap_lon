public abstract class User extends Entity {
    private String username;
    private String password;

    public User(String username, String password) {
        super();
        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException("User name không được để trống");
        }
        this.username = username;
        this.password = password;
    }

    public String getUsername() {
        return username;
    }

    public boolean checkPassword(String input) {
        return password != null && password.equals(input);
    }

    public void changePassword(String oldPassword, String newPassword) {
        if (!checkPassword(oldPassword)) {
            throw new IllegalArgumentException("Mật khẩu cũ không đúng");
        }
        this.password = newPassword;
    }

    public abstract String getRole();

    public void printInfo() {
        System.out.println("[" + getRole() + "] " + username + " (id=" + getId() + ")");
    }
}