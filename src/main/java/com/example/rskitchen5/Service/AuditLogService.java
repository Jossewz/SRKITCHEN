package com.example.rskitchen5.Service;

import com.example.rskitchen5.Model.AuditLog;
import com.example.rskitchen5.Repository.AuditLogRep;
import com.example.rskitchen5.Security.TenantContext;
import com.example.rskitchen5.Security.UserPrincipal;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
public class AuditLogService {

    @Autowired
    private AuditLogRep auditLogRep;

    public AuditLog registrar(Long restaurantId,
                              String accion,
                              String entidad,
                              String entidadId,
                              String valorAnterior,
                              String valorNuevo,
                              String motivo) {
        if (restaurantId == null) {
            return null;
        }
        UserPrincipal up = TenantContext.getCurrentUser();
        AuditLog log = new AuditLog();
        log.setRestaurantId(restaurantId);
        log.setUsuarioEmail(up != null && up.getUsername() != null ? up.getUsername() : "sistema");
        log.setUsuarioNombre(up != null && up.getNombre() != null ? up.getNombre() : "Sistema");
        log.setUsuarioRol(up != null && up.getRole() != null ? up.getRole() : "SYSTEM");
        log.setAccion(truncate(accion, 60));
        log.setEntidad(truncate(entidad, 60));
        log.setEntidadId(truncate(entidadId, 80));
        log.setValorAnterior(truncate(valorAnterior, 300));
        log.setValorNuevo(truncate(valorNuevo, 300));
        log.setMotivo(truncate(motivo, 500));
        log.setFecha(LocalDateTime.now());
        return auditLogRep.save(log);
    }

    private String truncate(String val, int max) {
        if (val == null) return null;
        String trimmed = val.trim();
        return trimmed.length() > max ? trimmed.substring(0, max) : trimmed;
    }
}
