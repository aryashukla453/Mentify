package com.mentify.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.util.Locale;
import java.util.Objects;

/**
 * A skill or topic. Mentors list skills they teach; mentees list the same vocabulary as interests,
 * so matching is a real set comparison rather than free-text guessing.
 * Equality uses the (case-insensitive) name because the name is the natural unique key.
 */
@Entity
@Table(name = "skills")
public class Skill extends BaseEntity {

    @Column(nullable = false, unique = true, length = 80)
    private String name;

    protected Skill() {
    }

    public Skill(String name) {
        this.name = name;
    }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Skill other)) return false;
        return name != null && other.name != null
                && name.toLowerCase(Locale.ROOT).equals(other.name.toLowerCase(Locale.ROOT));
    }

    @Override
    public int hashCode() {
        return Objects.hash(name == null ? null : name.toLowerCase(Locale.ROOT));
    }
}
