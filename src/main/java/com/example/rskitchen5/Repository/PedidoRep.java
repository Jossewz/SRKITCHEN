package com.example.rskitchen5.Repository;

import com.example.rskitchen5.DTO.EstadoPedidoDTO;
import com.example.rskitchen5.Model.Pedido;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PedidoRep extends JpaRepository<Pedido, Long> {

    List<Pedido> findTop5ByOrderByFechaDesc();

    List<Pedido> findTop5ByRestaurantIdOrderByFechaDesc(Long restaurantId);

    List<Pedido> findByMesaId(String mesaId);

    List<Pedido> findByRestaurantId(Long restaurantId);

    List<Pedido> findByRestaurantIdAndMesaId(Long restaurantId, String mesaId);

    List<Pedido> findByRestaurantIdOrderByFechaDesc(Long restaurantId);

    @Query("""
            SELECT p FROM Pedido p
            WHERE p.restaurantId = :restaurantId
              AND (:q = '' OR LOWER(COALESCE(p.meseroName, '')) LIKE CONCAT('%', :q, '%')
                   OR CAST(p.mesaNum AS string) LIKE CONCAT('%', :q, '%')
                   OR CAST(p.id AS string) LIKE CONCAT('%', :q, '%'))
              AND (:estado IS NULL OR p.estadoPedido = :estado)
            """)
    Page<Pedido> searchByRestaurantId(@Param("restaurantId") Long restaurantId,
                                      @Param("q") String q,
                                      @Param("estado") EstadoPedidoDTO estado,
                                      Pageable pageable);

    List<Pedido> findByRestaurantIdAndEstadoPedidoInOrderByFechaAsc(Long restaurantId, List<EstadoPedidoDTO> estados);

    Optional<Pedido> findByIdAndRestaurantId(Long id, Long restaurantId);

    default Optional<Pedido> findByIdAndRestaurantId(String id, Long restaurantId) {
        if (id == null || id.trim().isEmpty() || restaurantId == null) return Optional.empty();
        try {
            return findByIdAndRestaurantId(Long.parseLong(id.trim()), restaurantId);
        } catch (NumberFormatException e) {
            return Optional.empty();
        }
    }

    default Optional<Pedido> findById(String id) {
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
