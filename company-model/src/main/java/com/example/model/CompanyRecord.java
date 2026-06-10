package com.example.model;

import java.io.Serializable;
import java.util.List;
import java.util.Objects;

public class CompanyRecord implements Serializable {

    private static final long serialVersionUID = 1L;

    private String id;
    private String name;
    private String country;
    private List<String> permissions;

    public CompanyRecord() {
    }

    public CompanyRecord(String id, String name, String country, List<String> permissions) {
        this.id = id;
        this.name = name;
        this.country = country;
        this.permissions = permissions;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getCountry() {
        return country;
    }

    public void setCountry(String country) {
        this.country = country;
    }

    public List<String> getPermissions() {
        return permissions;
    }

    public void setPermissions(List<String> permissions) {
        this.permissions = permissions;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        CompanyRecord that = (CompanyRecord) o;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return "CompanyRecord{" +
                "id='" + id + '\'' +
                ", name='" + name + '\'' +
                ", country='" + country + '\'' +
                ", permissions=" + permissions +
                '}';
    }
}
