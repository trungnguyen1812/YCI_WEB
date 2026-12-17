package org.example.yci_web.Repository;

import org.example.yci_web.Entity.BannedWordEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface BannedWordRepository extends JpaRepository<BannedWordEntity, Long> {
    Optional<BannedWordEntity> findByWord(String word);
    boolean existsByWord(String word);
}
