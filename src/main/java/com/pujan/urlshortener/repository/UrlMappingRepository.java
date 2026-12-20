package com.pujan.urlshortener.repository;

import com.pujan.urlshortener.model.UrlMapping;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface UrlMappingRepository extends JpaRepository<UrlMapping, Long> {

    Optional<UrlMapping> findByShortCode(String shortCode);

    Optional<UrlMapping> findByLongUrl(String longUrl);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE UrlMapping m SET m.clickCount = m.clickCount + 1 "
            + "WHERE m.shortCode = :shortCode")
    int incrementClickCount(@Param("shortCode") String shortCode);
}
