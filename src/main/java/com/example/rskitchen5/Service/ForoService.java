package com.example.rskitchen5.Service;

import com.example.rskitchen5.Model.Foro;
import com.example.rskitchen5.Repository.ForoRep;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

@Service
public class ForoService {

    private final ForoRep foroRep;

    @Autowired
    public ForoService(ForoRep foroRep) {
        this.foroRep = foroRep;
    }

    public List<Foro> obtenerTodosLosForos() {
        return foroRep.findAll();
    }

    public List<Foro> obtenerForosPorRestaurante(Long restaurantId) {
        if (restaurantId == null) {
            return Collections.emptyList();
        }
        return foroRep.findByRestaurantIdOrderByFechaDesc(restaurantId);
    }

    public Foro crearComentario(String fnombre, String fcomentario) {
        Foro foro = new Foro(fnombre, fcomentario, LocalDateTime.now());
        return foroRep.save(foro);
    }

    public Foro crearComentario(String fnombre, String fcomentario, Long restaurantId) {
        if (restaurantId == null) {
            throw new IllegalStateException("No se puede crear comentario sin un restaurante activo");
        }
        Foro foro = new Foro(fnombre, fcomentario, LocalDateTime.now());
        foro.setRestaurantId(restaurantId);
        return foroRep.save(foro);
    }
}

