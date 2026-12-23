package com.example.rskitchen5.Repository;

import com.example.rskitchen5.Model.Platillo;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface PlatilloRep extends JpaRepository<Platillo, Long> {

    Optional<Platillo> findByName(String name);

    java.util.List<Platillo> findByRestaurantId(Long restaurantId);

    @Query("""
            SELECT p FROM Platillo p
            WHERE p.restaurantId = :restaurantId
              AND (:q = '' OR LOWER(p.name) LIKE CONCAT('%', :q, '%')
                   OR LOWER(COALESCE(p.cant, '')) LIKE CONCAT('%', :q, '%'))
            """)
    Page<Platillo> searchByRestaurantId(@Param("restaurantId") Long restaurantId,
                                        @Param("q") String q,
                                        Pageable pageable);

    Optional<Platillo> findByIdAndRestaurantId(Long id, Long restaurantId);

    default Optional<Platillo> findByIdAndRestaurantId(String id, Long restaurantId) {
        if (id == null || id.trim().isEmpty() || restaurantId == null) return Optional.empty();
        try {
            return findByIdAndRestaurantId(Long.parseLong(id.trim()), restaurantId);
        } catch (NumberFormatException e) {
            return Optional.empty();
        }
    }

    default Optional<Platillo> findById(String id) {
        if (id == null || id.trim().isEmpty()) return Optional.empty();
        try {
            return findById(Long.parseLong(id));
        } catch (NumberFormatException e) {
            return Optional.empty();
        }
    }

    default boolean existsById(String id) {
        if (id == null || id.trim().isEmpty()) return false;
        try {
            return existsById(Long.parseLong(id));
        } catch (NumberFormatException e) {
            return false;
        }
    }

    default void deleteById(String id) {
        if (id != null && !id.trim().isEmpty()) {
            try {
                deleteById(Long.parseLong(id));
            } catch (NumberFormatException ignored) {}
        }
    }
}
