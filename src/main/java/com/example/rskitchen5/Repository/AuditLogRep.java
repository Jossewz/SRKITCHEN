package com.example.rskitchen5.Repository;

import com.example.rskitchen5.Model.AuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AuditLogRep extends JpaRepository<AuditLog, Long> {

    List<AuditLog> findByRestaurantIdOrderByFechaDesc(Long restaurantId);

    @Query("""
            SELECT a FROM AuditLog a
            WHERE a.restaurantId = :restaurantId
              AND (:q = '' OR LOWER(COALESCE(a.usuarioEmail, '')) LIKE CONCAT('%', :q, '%')
                   OR LOWER(COALESCE(a.usuarioNombre, '')) LIKE CONCAT('%', :q, '%')
                   OR LOWER(COALESCE(a.motivo, '')) LIKE CONCAT('%', :q, '%')
                   OR LOWER(COALESCE(a.valorAnterior, '')) LIKE CONCAT('%', :q, '%')
                   OR LOWER(COALESCE(a.valorNuevo, '')) LIKE CONCAT('%', :q, '%')
                   OR LOWER(COALESCE(a.entidadId, '')) LIKE CONCAT('%', :q, '%'))
              AND (:accion = '' OR a.accion = :accion)
            """)
    Page<AuditLog> searchByRestaurantId(@Param("restaurantId") Long restaurantId,
                                        @Param("q") String q,
                                        @Param("accion") String accion,
                                        Pageable pageable);
}
