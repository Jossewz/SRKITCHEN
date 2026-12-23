package com.example.rskitchen5.Repository;

import com.example.rskitchen5.Model.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserRep extends JpaRepository<User, Long> {
    Optional<User> findByMail(String mail);

    default Optional<User> findById(String id) {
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

    @Query("SELECT u FROM User u WHERE UPPER(u.rol) = 'MESERO' OR UPPER(u.rol) = 'ROLE_MESERO'")
    List<User> findAllMeseros();

    List<User> findByRestaurantId(Long restaurantId);

    @Query("SELECT u FROM User u WHERE u.restaurantId = :restaurantId AND (UPPER(u.rol) = 'MESERO' OR UPPER(u.rol) = 'ROLE_MESERO')")
    List<User> findMeserosByRestaurantId(Long restaurantId);

    @Query("""
            SELECT u FROM User u
            WHERE u.restaurantId = :restaurantId
              AND (UPPER(u.rol) = 'MESERO' OR UPPER(u.rol) = 'ROLE_MESERO')
              AND (:q = '' OR LOWER(COALESCE(u.name, '')) LIKE CONCAT('%', :q, '%')
                   OR LOWER(COALESCE(u.mail, '')) LIKE CONCAT('%', :q, '%')
                   OR LOWER(COALESCE(u.id_mesero, '')) LIKE CONCAT('%', :q, '%'))
              AND (:estado = '' OR (:estado = 'ACTIVO' AND u.activo = true)
                   OR (:estado = 'INACTIVO' AND u.activo = false))
            """)
    Page<User> searchMeserosByRestaurantId(@Param("restaurantId") Long restaurantId,
                                           @Param("q") String q,
                                           @Param("estado") String estado,
                                           Pageable pageable);

    Optional<User> findByIdAndRestaurantId(Long id, Long restaurantId);

    default Optional<User> findByIdAndRestaurantId(String id, Long restaurantId) {
        if (id == null || id.trim().isEmpty() || restaurantId == null) return Optional.empty();
        try {
            return findByIdAndRestaurantId(Long.parseLong(id.trim()), restaurantId);
        } catch (NumberFormatException e) {
            return Optional.empty();
        }
    }
}
