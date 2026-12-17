package api.database;

import lombok.Getter;

@Getter
public enum Table {
    CUSTOMERS("customers"),
    ACCOUNTS("accounts"),
    TRANSACTIONS("transactions");

    private final String name;

    Table(String name) {
        this.name = name;
    }
}
