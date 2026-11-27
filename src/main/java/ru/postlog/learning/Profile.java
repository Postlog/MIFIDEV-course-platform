package ru.postlog.learning;

import jakarta.persistence.*;

@Entity
@Table(name = "profiles")
public class Profile extends RecordId {
    @Column(nullable = true, columnDefinition = "text")
    String bio;

    String avatarUrl;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "account_id", nullable = false, unique = true)
    Account account;
}
