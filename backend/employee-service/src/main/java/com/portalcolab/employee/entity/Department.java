package com.portalcolab.employee.entity;

import jakarta.persistence.*;
import java.util.UUID;

@Entity
@Table(name = "departments")
public class Department {
    @Id private UUID id;
    @Column(nullable = false, length = 120) private String name;
    @Column(nullable = false) private boolean active;
    protected Department() {}
    public Department(String name) {
        this.id = UUID.randomUUID();
        this.name = name.strip();
        this.active = true;
    }
    public UUID getId() { return id; }
    public String getName() { return name; }
    public boolean isActive() { return active; }
    public void deactivate() { this.active = false; }
    public void rename(String name) { this.name = name.strip(); }
}
