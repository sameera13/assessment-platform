package com.example.engineeringplatform.shortener;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ClickEventRepository extends JpaRepository<ClickEvent, UUID> {
	List<ClickEvent> findByShortUrlIdOrderByClickedAtDesc(UUID shortUrlId);
	long countByShortUrlId(UUID shortUrlId);
}
