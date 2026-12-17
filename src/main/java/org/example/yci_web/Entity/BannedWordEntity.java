package org.example.yci_web.Entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "banned_words")
public class BannedWordEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Từ cấm đã lowercase không dấu — VD: "dit", "di me", "con di" */
    @Column(name = "word", unique = true, nullable = false, length = 100)
    private String word;
}
