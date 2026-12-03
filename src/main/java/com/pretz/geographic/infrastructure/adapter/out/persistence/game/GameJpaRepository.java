package com.pretz.geographic.infrastructure.adapter.out.persistence.game;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface GameJpaRepository extends JpaRepository<GameJpaEntity, Long> {

    List<GameJpaEntity> findByActiveTrue();
}
