package com.carrental.model;

/**
 * Domain model mirroring the roles database table.
 */
public class Role {

    private long id;
    private RoleName name;
    private String description;

    public Role() {
    }

    public Role(long id, RoleName name, String description) {
        this.id = id;
        this.name = name;
        this.description = description;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public RoleName getName() {
        return name;
    }

    public void setName(RoleName name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }
}
