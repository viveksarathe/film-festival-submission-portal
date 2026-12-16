package edu.sst.filmfestivalsubmissionportal.entity;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.util.LinkedHashSet;
import java.util.Set;

@Entity
@Table(name = "filmmaker_profiles", uniqueConstraints =
        @UniqueConstraint(name = "uk_filmmaker_email", columnNames = "email"))
public class FilmmakerProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(nullable = false, length = 254)
    private String email;

    @Column(nullable = false, length = 2000)
    private String bio;

    @ElementCollection
    @CollectionTable(name = "filmmaker_profile_tags", joinColumns = @JoinColumn(name = "filmmaker_id"))
    @Column(name = "tag", nullable = false, length = 60)
    private Set<String> tags = new LinkedHashSet<>();

    protected FilmmakerProfile() {
    }

    public FilmmakerProfile(String name, String email, String bio, Set<String> tags) {
        update(name, email, bio, tags);
    }

    public void update(String name, String email, String bio, Set<String> tags) {
        this.name = name;
        this.email = email;
        this.bio = bio;
        this.tags.clear();
        this.tags.addAll(tags);
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }

    public String getBio() {
        return bio;
    }

    public Set<String> getTags() {
        return Set.copyOf(tags);
    }
}
