package edu.sst.filmfestivalsubmissionportal.entity;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.util.LinkedHashSet;
import java.util.Set;

@Entity
@Table(name = "film_entries")
public class FilmEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 160)
    private String title;

    @Column(nullable = false, length = 4000)
    private String synopsis;

    @ElementCollection
    @CollectionTable(name = "film_entry_tags", joinColumns = @JoinColumn(name = "film_entry_id"))
    @Column(name = "tag", nullable = false, length = 60)
    private Set<String> tags = new LinkedHashSet<>();

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "owner_id", nullable = false)
    private FilmmakerProfile owner;

    protected FilmEntry() {
    }

    public FilmEntry(String title, String synopsis, Set<String> tags, FilmmakerProfile owner) {
        update(title, synopsis, tags, owner);
    }

    public void update(String title, String synopsis, Set<String> tags, FilmmakerProfile owner) {
        this.title = title;
        this.synopsis = synopsis;
        this.tags.clear();
        this.tags.addAll(tags);
        this.owner = owner;
    }

    public Long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getSynopsis() {
        return synopsis;
    }

    public Set<String> getTags() {
        return Set.copyOf(tags);
    }

    public FilmmakerProfile getOwner() {
        return owner;
    }
}
