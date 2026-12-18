package com.portalcolab.employee.entity;

import jakarta.persistence.*;
import java.util.UUID;

@Entity
@Table(name = "employees")
public class Employee {
    @Id private UUID id;
    @Column(nullable=false, length=254, unique=true) private String email;
    @Column(name="full_name", nullable=false, length=150) private String fullName;
    @Column(nullable=false, length=11, unique=true) private String cpf;
    @Column(nullable=false, length=40, unique=true) private String registration;
    @Column(nullable=false, length=20) private String role;
    @ManyToOne(fetch=FetchType.LAZY, optional=false)
    @JoinColumn(name="department_id", nullable=false) private Department department;
    @ManyToOne(fetch=FetchType.LAZY, optional=false)
    @JoinColumn(name="position_id", nullable=false) private Position position;
    @Column(nullable=false) private boolean provisioned;
    @Column(nullable=false) private boolean active = true;
    protected Employee() {}
    public Employee(UUID id, String email, String fullName, String cpf, String registration,
            String role, Department department, Position position) {
        this.id=id; this.email=email; this.fullName=fullName; this.cpf=cpf;
        this.registration=registration; this.role=role; this.department=department; this.position=position;
    }
    public UUID getId() { return id; }
    public String getEmail() { return email; }
    public String getFullName() { return fullName; }
    public String getCpf() { return cpf; }
    public String getRegistration() { return registration; }
    public String getRole() { return role; }
    public Department getDepartment() { return department; }
    public Position getPosition() { return position; }
    public boolean isProvisioned() { return provisioned; }
    public boolean isActive() { return active; }
    public void reassign(Department department,Position position) {
        this.department=department;
        this.position=position;
    }
    public void deactivate() { active=false; }
    public void markProvisioned() { provisioned=true; }
}
