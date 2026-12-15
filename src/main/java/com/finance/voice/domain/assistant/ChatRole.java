package com.finance.voice.domain.assistant;

public enum ChatRole {
    SYSTEM("system"),
    USER("user"),
    ASSISTANT("assistant");

    private final String code;

    ChatRole(String code) {
        this.code = code;
    }

    public String getCode() {
        return code;
    }

    public static ChatRole fromCode(String code) {
        for (ChatRole role : values()) {
            if (role.code.equalsIgnoreCase(code)) {
                return role;
            }
        }
        throw new IllegalArgumentException("Papel de mensagem inválido: " + code);
    }
}
