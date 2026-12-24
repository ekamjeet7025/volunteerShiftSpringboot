package edu.sst.volunteershifthub.entity;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "organizer_profiles")
public class OrganizerProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "organization_name", nullable = false, length = 150)
    private String organizationName;

    // Always stored in lower case, so this constraint is case-insensitive in practice
    @Column(nullable = false, unique = true, length = 254)
    private String email;

    @Column(nullable = false, length = 2000)
    private String mission;

    // Stored in its own table, one row per tag
    @ElementCollection
    @CollectionTable(name = "organizer_profile_causes", joinColumns = @JoinColumn(name = "profile_id"))
    @Column(name = "cause", nullable = false, length = 50)
    private Set<String> causes = new HashSet<>();

    public Long getId() {
        return id;
    }

    public String getOrganizationName() {
        return organizationName;
    }

    public void setOrganizationName(String organizationName) {
        this.organizationName = organizationName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getMission() {
        return mission;
    }

    public void setMission(String mission) {
        this.mission = mission;
    }

    public Set<String> getCauses() {
        return causes;
    }

    public void setCauses(Set<String> causes) {
        this.causes.clear();
        this.causes.addAll(causes);
    }
}
