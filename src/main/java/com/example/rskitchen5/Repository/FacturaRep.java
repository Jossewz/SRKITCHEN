package com.example.rskitchen5.Repository;

import com.example.rskitchen5.DTO.EstadoFacturaDTO;
import com.example.rskitchen5.Model.Factura;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface FacturaRep extends JpaRepository<Factura, Long> {

    java.util.List<Factura> findByRestaurantId(Long restaurantId);

    org.springframework.data.domain.Page<Factura> findByRestaurantId(Long restaurantId, org.springframework.data.domain.Pageable pageable);

    @Query("""
            SELECT f FROM Factura f
            WHERE f.restaurantId = :restaurantId
              AND (:q = '' OR LOWER(COALESCE(f.numeroFactura, '')) LIKE CONCAT('%', :q, '%')
                   OR LOWER(COALESCE(f.mesaNum, '')) LIKE CONCAT('%', :q, '%')
                   OR LOWER(COALESCE(f.meseroName, '')) LIKE CONCAT('%', :q, '%')
                   OR LOWER(COALESCE(f.clienteNombre, '')) LIKE CONCAT('%', :q, '%'))
              AND (:estado IS NULL OR f.estado = :estado)
            """)
    Page<Factura> searchByRestaurantId(@Param("restaurantId") Long restaurantId,
                                       @Param("q") String q,
                                       @Param("estado") EstadoFacturaDTO estado,
                                       Pageable pageable);

    Optional<Factura> findByIdAndRestaurantId(Long id, Long restaurantId);

    List<Factura> findByRestaurantIdAndFechaBetween(Long restaurantId, LocalDateTime desde, LocalDateTime hasta);

    default Optional<Factura> findByIdAndRestaurantId(String id, Long restaurantId) {
        if (id == null || id.trim().isEmpty() || restaurantId == null) return Optional.empty();
        try {
            return findByIdAndRestaurantId(Long.parseLong(id.trim()), restaurantId);
        } catch (NumberFormatException e) {
            return Optional.empty();
        }
    }

    default Optional<Factura> findById(String id) {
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
