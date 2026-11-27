package ru.postlog.learning;

import jakarta.persistence.*;

@Entity
@Table(name = "categories", uniqueConstraints = @UniqueConstraint(columnNames = {"name"}))
public class Category extends RecordId {
    @Column(nullable = false)
    String name;
}
