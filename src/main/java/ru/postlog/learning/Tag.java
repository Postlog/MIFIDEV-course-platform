package ru.postlog.learning;

import jakarta.persistence.*;

@Entity
@Table(name = "tags", uniqueConstraints = @UniqueConstraint(columnNames = {"name"}))
public class Tag extends RecordId {
    @Column(nullable = false)
    String name;
}
