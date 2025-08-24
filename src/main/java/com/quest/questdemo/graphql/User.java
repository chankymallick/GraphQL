package com.quest.questdemo.graphql;

/** Simple User POJO used by the GraphQL demo. */
public class User {
    private final String id;
    private final String name;
    private final String email;
    private final Integer age;
    private final String role;
    private final Boolean active;
    private final String city;

    public User(String id, String name, String email, Integer age, String role, Boolean active, String city) {
        this.id = id;
        this.name = name;
        this.email = email;
        this.age = age;
        this.role = role;
        this.active = active;
        this.city = city;
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public String getEmail() { return email; }
    public Integer getAge() { return age; }
    public String getRole() { return role; }
    public Boolean getActive() { return active; }
    public String getCity() { return city; }
}
