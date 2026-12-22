package com.example.rskitchen5.Repository;

import com.example.rskitchen5.Model.CierreCaja;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CierreCajaRep extends JpaRepository<CierreCaja, Long> {

    Optional<CierreCaja> findFirstByRestaurantIdAndEstadoOrderByFechaAperturaDesc(Long restaurantId, String estado);

    List<CierreCaja> findByRestaurantIdOrderByFechaAperturaDesc(Long restaurantId);
}
