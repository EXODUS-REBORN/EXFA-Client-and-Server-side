package ru.vedamirs.exfa.browser;

import java.util.Objects;

public record LoginNotice(String name, String ip, String token) {
    public LoginNotice(String name, String ip) {
        this(name, ip, "");
    }

    public LoginNotice {
        name = name == null ? "" : name.trim();
        ip = ip == null ? "" : ip.trim();
        token = token == null ? "" : token.trim();
    }

    public String id() {
        return name + "\n" + ip + "\n" + token;
    }

    public boolean sameAs(LoginNotice other) {
        return other != null && id().equals(other.id());
    }

    public String playerLabel() {
        return name.isBlank() ? "Игрок" : name;
    }

    public String ipLabel() {
        return ip.isBlank() ? "IP неизвестен" : "IP " + ip;
    }

    @Override
    public boolean equals(Object object) {
        return object instanceof LoginNotice other && sameAs(other);
    }

    @Override
    public int hashCode() {
        return Objects.hash(name, ip, token);
    }
}
