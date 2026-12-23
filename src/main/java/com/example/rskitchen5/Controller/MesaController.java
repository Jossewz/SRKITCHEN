package com.example.rskitchen5.Controller;

import com.example.rskitchen5.DTO.EstadoPedidoDTO;
import com.example.rskitchen5.DTO.ItemPedidoDetalleDTO;
import com.example.rskitchen5.DTO.PedidoDetalleDTO;
import com.example.rskitchen5.Model.Factura;
import com.example.rskitchen5.Model.ItemPedido;
import com.example.rskitchen5.Model.Mesa;
import com.example.rskitchen5.Model.Pedido;
import com.example.rskitchen5.Model.Platillo;
import com.example.rskitchen5.Model.Restaurant;
import com.example.rskitchen5.Model.User;
import com.example.rskitchen5.Repository.*;
import com.example.rskitchen5.Security.TenantContext;
import com.example.rskitchen5.Security.UserPrincipal;
import com.example.rskitchen5.Service.AuditLogService;
import com.example.rskitchen5.Service.FacturacionFiscalService;
import com.example.rskitchen5.Service.SaasPlanService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDateTime;
import java.util.*;

@CrossOrigin(origins = "*")
@Controller
@RequestMapping("/mesa")
public class MesaController {

    private final MesaRep mesaRepository;
    private final PedidoRep pedidoRep;
    private final UserRep userRep;
    private final PlatilloRep platilloRep;
    private final FacturaRep facturaRep;
    private final RestaurantRep restaurantRep;
    private final FacturacionFiscalService facturacionFiscalService;
    private final SaasPlanService saasPlanService;
    private final AuditLogService auditLogService;

    @Autowired
    public MesaController(MesaRep mesaRepository, PedidoRep pedidoRep,
                          UserRep userRep, PlatilloRep platilloRep, FacturaRep facturaRep,
                          RestaurantRep restaurantRep, FacturacionFiscalService facturacionFiscalService,
                          SaasPlanService saasPlanService, AuditLogService auditLogService) {
        this.mesaRepository = mesaRepository;
        this.pedidoRep = pedidoRep;
        this.userRep = userRep;
        this.platilloRep = platilloRep;
        this.facturaRep = facturaRep;
        this.restaurantRep = restaurantRep;
        this.facturacionFiscalService = facturacionFiscalService;
        this.saasPlanService = saasPlanService;
        this.auditLogService = auditLogService;
    }

    @GetMapping("")
    public String mostrarVistaMesa(Model model) {
        Long restaurantId = com.example.rskitchen5.Security.TenantContext.getCurrentRestaurantId();
        List<Mesa> mesas = (restaurantId != null) 
                ? mesaRepository.findByRestaurantId(restaurantId) 
                : Collections.emptyList();

        Map<String, String> nombresMeseros = new HashMap<>();
        Map<String, List<PedidoDetalleDTO>> pedidosPorMesa = new HashMap<>();
        Map<String, Boolean> mesaPuedeCancelarMesero = new HashMap<>();

        for (Mesa mesa : mesas) {
            if (mesa.getMeseroId() != null) {
                userRep.findByIdAndRestaurantId(mesa.getMeseroId(), restaurantId)
                        .ifPresent(mesero -> nombresMeseros.put(mesa.getId(), mesero.getName()));
            }

            List<PedidoDetalleDTO> pedidosDTO = new ArrayList<>();
            boolean todosPendientes = true;
            if (mesa.getPedidosId() != null) {
                for (String pedidoId : mesa.getPedidosId()) {
                    pedidoRep.findByIdAndRestaurantId(pedidoId, restaurantId).ifPresent(pedido -> {
                        if (pedido.getEstadoPedido() != EstadoPedidoDTO.ANULADO) {
                            PedidoDetalleDTO dto = convertirPedidoADTO(pedido, restaurantId);
                            pedidosDTO.add(dto);
                        }
                    });
                }
            }
            for (PedidoDetalleDTO dto : pedidosDTO) {
                if (dto.getEstadoPedido() != null && dto.getEstadoPedido() != EstadoPedidoDTO.PENDIENTE) {
                    todosPendientes = false;
                    break;
                }
            }
            pedidosPorMesa.put(mesa.getId(), pedidosDTO);
            mesaPuedeCancelarMesero.put(mesa.getId(), !pedidosDTO.isEmpty() && todosPendientes);
        }

        List<User> meseros = (restaurantId != null)
                ? userRep.findMeserosByRestaurantId(restaurantId).stream().filter(User::isActivo).toList()
                : Collections.emptyList();

        UserPrincipal up = TenantContext.getCurrentUser();
        boolean esMesero = up != null && up.getRole() != null && up.getRole().toUpperCase().endsWith("MESERO");
        User meseroActual = null;
        if (esMesero && restaurantId != null) {
            meseroActual = userRep.findByMail(up.getUsername())
                    .filter(u -> restaurantId.equals(u.getRestaurantId()))
                    .orElse(null);
        }

        model.addAttribute("listar", mesas);
        model.addAttribute("nuevaMesa", new Mesa());
        model.addAttribute("nombresMeseros", nombresMeseros);
        model.addAttribute("pedidosPorMesa", pedidosPorMesa);
        model.addAttribute("mesaPuedeCancelarMesero", mesaPuedeCancelarMesero);
        model.addAttribute("meseros", meseros);
        model.addAttribute("esMesero", esMesero);
        model.addAttribute("meseroActual", meseroActual);
        return "mesa";
    }

    @PostMapping("/crear")
    public String crearMesa(@ModelAttribute Mesa mesa, RedirectAttributes redirect) {
        try {
            Long restaurantId = com.example.rskitchen5.Security.TenantContext.getCurrentRestaurantId();
            if (restaurantId == null) {
                redirect.addFlashAttribute("mensajeError", "No se puede crear mesa sin un restaurante activo");
                return "redirect:/mesa";
            }
            saasPlanService.validarLimiteMesas(restaurantId);
            mesa.setRestaurantId(restaurantId);
            mesaRepository.save(mesa);
            redirect.addFlashAttribute("mensajeExito", "Mesa creada exitosamente");
        } catch (IllegalStateException e) {
            redirect.addFlashAttribute("mensajeError", e.getMessage());
        } catch (Exception e) {
            redirect.addFlashAttribute("mensajeError", "Error al crear la mesa: " + e.getMessage());
        }
        return "redirect:/mesa";
    }

    @GetMapping("/{id}")
    public String mostrarMesaDetalle(@PathVariable String id, Model model) {
        Long restaurantId = com.example.rskitchen5.Security.TenantContext.getCurrentRestaurantId();
        if (restaurantId == null) {
            return "redirect:/mesa";
        }
        Optional<Mesa> mesaOpt = mesaRepository.findByIdAndRestaurantId(id, restaurantId);
        if (mesaOpt.isEmpty()) {
            return "redirect:/mesa";
        }
        Mesa mesa = mesaOpt.get();
        model.addAttribute("mesaDetalle", mesa);

        List<PedidoDetalleDTO> pedidosDTO = new ArrayList<>();
        if (mesa.getPedidosId() != null) {
            for (String pedidoId : mesa.getPedidosId()) {
                pedidoRep.findByIdAndRestaurantId(pedidoId, restaurantId).ifPresent(pedido -> {
                    PedidoDetalleDTO dto = convertirPedidoADTO(pedido, restaurantId);
                    pedidosDTO.add(dto);
                });
            }
        }
        model.addAttribute("pedidos", pedidosDTO);

        if (mesa.getMeseroId() != null) {
            userRep.findByIdAndRestaurantId(mesa.getMeseroId(), restaurantId)
                    .ifPresent(mesero -> model.addAttribute("nombreMesero", mesero.getName()));
        }

        return "mesa";
    }

    private PedidoDetalleDTO convertirPedidoADTO(Pedido pedido, Long restaurantId) {
        PedidoDetalleDTO dto = new PedidoDetalleDTO();
        dto.setId(pedido.getId());
        dto.setFecha(pedido.getFecha());
        dto.setTotal(pedido.getTotal());
        dto.setPagado(pedido.isPagado());
        dto.setEstadoPedido(pedido.getEstadoPedido());

        if (pedido.getMeseroId() != null && restaurantId != null) {
            userRep.findByIdAndRestaurantId(pedido.getMeseroId(), restaurantId)
                    .ifPresent(mesero -> dto.setNombreMesero(mesero.getName()));
        }

        List<ItemPedidoDetalleDTO> itemsDTO = new ArrayList<>();
        if (pedido.getItems() != null) {
            for (ItemPedido item : pedido.getItems()) {
                ItemPedidoDetalleDTO itemDTO = new ItemPedidoDetalleDTO();
                itemDTO.setCantidad(item.getCant());
                itemDTO.setPrecio(item.getPrice());
                itemDTO.setNombrePlatillo(item.getName());
                itemsDTO.add(itemDTO);
            }
        }
        dto.setItems(itemsDTO);

        return dto;
    }

    @PostMapping("/{id}/generar-factura")
    @Transactional
    public String generarFactura(@PathVariable String id, RedirectAttributes redirect) {
        Long restaurantId = com.example.rskitchen5.Security.TenantContext.getCurrentRestaurantId();
        if (restaurantId == null) {
            redirect.addFlashAttribute("mensajeError", "No se pudo identificar el restaurante activo");
            return "redirect:/mesa";
        }
        Optional<Mesa> optionalMesa = mesaRepository.findByIdAndRestaurantId(id, restaurantId);

        if (optionalMesa.isEmpty()) {
            redirect.addFlashAttribute("mensajeError", "Mesa no encontrada");
            return "redirect:/mesa";
        }

        Mesa mesa = optionalMesa.get();

        if (mesa.getPedidosId() == null || mesa.getPedidosId().isEmpty()) {
            redirect.addFlashAttribute("mensajeError", "La mesa no tiene pedidos para facturar");
            return "redirect:/mesa";
        }

        List<ItemPedido> allItems = new ArrayList<>();
        List<Pedido> pedidosFacturados = new ArrayList<>();
        double totalMesa = 0.0;
        String mainPedidoId = mesa.getPedidosId().get(0);

        for (String pedidoId : mesa.getPedidosId()) {
            Optional<Pedido> optionalPedido = pedidoRep.findByIdAndRestaurantId(pedidoId, restaurantId);
            if (optionalPedido.isPresent()) {
                Pedido pedido = optionalPedido.get();
                if (pedido.getEstadoPedido() == com.example.rskitchen5.DTO.EstadoPedidoDTO.ANULADO) {
                    continue;
                }
                if (pedido.getItems() != null) {
                    allItems.addAll(pedido.getItems());
                }
                pedidosFacturados.add(pedido);
                totalMesa += pedido.getTotal();
            }
        }

        if (allItems.isEmpty()) {
            redirect.addFlashAttribute("mensajeError", "La mesa no tiene pedidos activos para facturar");
            return "redirect:/mesa";
        }

        Factura factura = new Factura();
        factura.setPedidoId(mainPedidoId);
        factura.setMesaNum(String.valueOf(mesa.getNum()));

        if (mesa.getMeseroId() != null) {
            userRep.findByIdAndRestaurantId(mesa.getMeseroId(), restaurantId)
                    .ifPresent(mesero -> factura.setMeseroName(mesero.getName()));
        }

        factura.setFecha(LocalDateTime.now());
        factura.setItems(allItems);
        factura.setTotal(totalMesa);
        factura.setRestaurantId(mesa.getRestaurantId());

        Restaurant restaurant = restaurantRep.findById(restaurantId).orElse(null);
        facturacionFiscalService.emitirFacturaParaRestaurante(factura, restaurant, allItems);

        facturaRep.save(factura);

        for (Pedido pedido : pedidosFacturados) {
            pedido.setEstadoPedido(EstadoPedidoDTO.ENTREGADO);
            pedidoRep.save(pedido);
        }

        mesa.setOcupado(false);
        mesa.setMeseroId(null);
        mesa.setPedidosId(new ArrayList<>());
        mesaRepository.save(mesa);

        redirect.addFlashAttribute("mensajeExito", "Factura generada y mesa liberada con éxito");

        return "redirect:/mesa";
    }

    @PostMapping("/{id}/comanda")
    @Transactional
    public String tomarComandaDesdeMesa(
            @PathVariable String id,
            @RequestParam(value = "meseroId", required = false) String meseroIdParam,
            @RequestParam("platilloIds") List<Long> platilloIds,
            @RequestParam("cantidades") List<Integer> cantidades,
            RedirectAttributes redirect) {
        try {
            Long restaurantId = TenantContext.getCurrentRestaurantId();
            if (restaurantId == null) {
                redirect.addFlashAttribute("mensajeError", "No se pudo identificar el restaurante activo.");
                return "redirect:/mesa";
            }
            Mesa mesa = mesaRepository.findByIdAndRestaurantId(id, restaurantId)
                    .orElseThrow(() -> new IllegalArgumentException("Mesa no encontrada."));

            if (platilloIds == null || platilloIds.isEmpty()) {
                redirect.addFlashAttribute("mensajeError", "Debes agregar al menos un platillo a la comanda.");
                return "redirect:/mesa";
            }

            // Resolver mesero: si el usuario logueado es MESERO, se asigna automáticamente su cuenta
            UserPrincipal up = TenantContext.getCurrentUser();
            boolean esMesero = up != null && up.getRole() != null && up.getRole().toUpperCase().endsWith("MESERO");
            String resolvedMeseroId = null;
            String resolvedMeseroName = null;

            if (esMesero) {
                User meseroLogueado = userRep.findByMail(up.getUsername())
                        .filter(u -> restaurantId.equals(u.getRestaurantId()))
                        .orElseThrow(() -> new IllegalArgumentException("No se encontró tu cuenta de mesero."));
                resolvedMeseroId = String.valueOf(meseroLogueado.getId());
                resolvedMeseroName = meseroLogueado.getName();
            } else {
                String targetMeseroId = (meseroIdParam != null && !meseroIdParam.isBlank())
                        ? meseroIdParam.trim()
                        : mesa.getMeseroId();
                if (targetMeseroId != null && !targetMeseroId.isBlank()) {
                    User meseroSel = userRep.findByIdAndRestaurantId(targetMeseroId, restaurantId).orElse(null);
                    if (meseroSel != null) {
                        resolvedMeseroId = String.valueOf(meseroSel.getId());
                        resolvedMeseroName = meseroSel.getName();
                    }
                }
                if (resolvedMeseroName == null && up != null) {
                    resolvedMeseroName = up.getNombre() != null ? up.getNombre() : up.getUsername();
                }
            }

            Pedido pedido = new Pedido();
            pedido.setRestaurantId(restaurantId);
            pedido.setMesaId(mesa.getId());
            pedido.setMesaNum(mesa.getNum());
            pedido.setMeseroId(resolvedMeseroId);
            pedido.setMeseroName(resolvedMeseroName != null ? resolvedMeseroName : "Administración");
            pedido.setFecha(LocalDateTime.now());
            pedido.setPagado(false);
            pedido.setEstadoPedido(EstadoPedidoDTO.PENDIENTE);

            List<ItemPedido> items = new ArrayList<>();
            double total = 0.0;
            for (int i = 0; i < platilloIds.size(); i++) {
                Long pId = platilloIds.get(i);
                int cant = (cantidades != null && i < cantidades.size() && cantidades.get(i) != null)
                        ? cantidades.get(i) : 1;
                if (pId == null || cant <= 0) continue;

                Platillo platillo = platilloRep.findByIdAndRestaurantId(pId, restaurantId)
                        .orElseThrow(() -> new IllegalArgumentException("Platillo inválido para este restaurante."));
                ItemPedido item = new ItemPedido();
                item.setProductId(platillo.getId());
                item.setName(platillo.getName());
                item.setPrice(platillo.getPrice());
                item.setCantidad(cant);
                item.setPedido(pedido);
                items.add(item);
                total += platillo.getPrice() * cant;
            }

            if (items.isEmpty()) {
                redirect.addFlashAttribute("mensajeError", "Debes seleccionar al menos un platillo con cantidad válida.");
                return "redirect:/mesa";
            }

            pedido.setItems(items);
            pedido.setTotal(total);
            Pedido guardado = pedidoRep.save(pedido);

            if (mesa.getPedidosId() == null) {
                mesa.setPedidosId(new ArrayList<>());
            }
            mesa.getPedidosId().add(guardado.getId());
            mesa.setOcupado(true);
            if (mesa.getMeseroId() == null && resolvedMeseroId != null) {
                mesa.setMeseroId(resolvedMeseroId);
            }
            mesaRepository.save(mesa);

            redirect.addFlashAttribute("mensajeExito",
                    "Comanda #" + guardado.getId() + " enviada a cocina para Mesa " + mesa.getNum() + ".");
        } catch (Exception e) {
            redirect.addFlashAttribute("mensajeError", "Error al registrar la comanda: " + e.getMessage());
        }
        return "redirect:/mesa";
    }

    @PostMapping("/{id}/reasignar-mesero")
    @Transactional
    public String reasignarMesero(
            @PathVariable String id,
            @RequestParam("nuevoMeseroId") Long nuevoMeseroId,
            @RequestParam("motivo") String motivo,
            RedirectAttributes redirect) {
        try {
            Long restaurantId = TenantContext.getCurrentRestaurantId();
            if (restaurantId == null) {
                redirect.addFlashAttribute("mensajeError", "No se pudo identificar el restaurante activo.");
                return "redirect:/mesa";
            }
            if (motivo == null || motivo.trim().isEmpty()) {
                redirect.addFlashAttribute("mensajeError", "Debes indicar un motivo para reasignar el mesero.");
                return "redirect:/mesa";
            }
            Mesa mesa = mesaRepository.findByIdAndRestaurantId(id, restaurantId)
                    .orElseThrow(() -> new IllegalArgumentException("Mesa no encontrada."));

            User nuevoMesero = userRep.findByIdAndRestaurantId(nuevoMeseroId, restaurantId)
                    .orElseThrow(() -> new IllegalArgumentException("Mesero destino no encontrado."));

            String meseroAnterior = "Sin asignar";
            if (mesa.getMeseroId() != null) {
                meseroAnterior = userRep.findByIdAndRestaurantId(mesa.getMeseroId(), restaurantId)
                        .map(User::getName)
                        .orElse("ID " + mesa.getMeseroId());
            }

            mesa.setMeseroId(String.valueOf(nuevoMesero.getId()));
            mesaRepository.save(mesa);

            if (mesa.getPedidosId() != null) {
                for (String pedidoId : mesa.getPedidosId()) {
                    pedidoRep.findByIdAndRestaurantId(pedidoId, restaurantId).ifPresent(p -> {
                        if (p.getEstadoPedido() != EstadoPedidoDTO.ANULADO && !p.isPagado()) {
                            p.setMeseroId(String.valueOf(nuevoMesero.getId()));
                            p.setMeseroName(nuevoMesero.getName());
                            pedidoRep.save(p);
                        }
                    });
                }
            }

            auditLogService.registrar(
                    restaurantId,
                    "REASIGNAR_MESERO",
                    "MESA",
                    "Mesa " + mesa.getNum() + " (#" + mesa.getId() + ")",
                    meseroAnterior,
                    nuevoMesero.getName(),
                    motivo.trim()
            );

            redirect.addFlashAttribute("mensajeExito",
                    "Mesa " + mesa.getNum() + " reasignada a " + nuevoMesero.getName() + " (registrado en auditoría).");
        } catch (Exception e) {
            redirect.addFlashAttribute("mensajeError", "Error al reasignar mesero: " + e.getMessage());
        }
        return "redirect:/mesa";
    }

    @PostMapping("/{id}/cancelar")
    @Transactional
    public String cancelarMesa(
            @PathVariable String id,
            @RequestParam("motivo") String motivo,
            RedirectAttributes redirect) {
        try {
            Long restaurantId = TenantContext.getCurrentRestaurantId();
            if (restaurantId == null) {
                redirect.addFlashAttribute("mensajeError", "No se pudo identificar el restaurante activo.");
                return "redirect:/mesa";
            }
            if (motivo == null || motivo.trim().isEmpty()) {
                redirect.addFlashAttribute("mensajeError", "Debes indicar un motivo para cancelar la mesa.");
                return "redirect:/mesa";
            }
            Mesa mesa = mesaRepository.findByIdAndRestaurantId(id, restaurantId)
                    .orElseThrow(() -> new IllegalArgumentException("Mesa no encontrada."));

            UserPrincipal up = TenantContext.getCurrentUser();
            boolean esAdmin = up != null && up.getRole() != null
                    && (up.getRole().toUpperCase().endsWith("ADMIN") || up.getRole().toUpperCase().endsWith("CREATOR"));

            List<Pedido> activos = new ArrayList<>();
            if (mesa.getPedidosId() != null) {
                for (String pedidoId : mesa.getPedidosId()) {
                    pedidoRep.findByIdAndRestaurantId(pedidoId, restaurantId).ifPresent(p -> {
                        if (p.getEstadoPedido() != EstadoPedidoDTO.ANULADO && !p.isPagado()) {
                            activos.add(p);
                        }
                    });
                }
            }

            if (!esAdmin) {
                boolean hayEnCocina = activos.stream()
                        .anyMatch(p -> p.getEstadoPedido() != null && p.getEstadoPedido() != EstadoPedidoDTO.PENDIENTE);
                if (hayEnCocina) {
                    redirect.addFlashAttribute("mensajeError",
                            "Solo un administrador puede cancelar comandas que ya entraron en preparación en cocina.");
                    return "redirect:/mesa";
                }
            }

            String actor = up != null ? up.getUsername() : "sistema";
            for (Pedido p : activos) {
                p.setEstadoPedido(EstadoPedidoDTO.ANULADO);
                p.setMotivoAnulacion(motivo.trim());
                p.setAnuladoPor(actor);
                p.setFechaAnulacion(LocalDateTime.now());
                pedidoRep.save(p);
            }

            mesa.setOcupado(false);
            mesa.setMeseroId(null);
            mesa.setPedidosId(new ArrayList<>());
            mesaRepository.save(mesa);

            auditLogService.registrar(
                    restaurantId,
                    "CANCELAR_MESA",
                    "MESA",
                    "Mesa " + mesa.getNum() + " (#" + mesa.getId() + ")",
                    activos.size() + " comanda(s) activa(s)",
                    "ANULADA / LIBERADA",
                    motivo.trim()
            );

            redirect.addFlashAttribute("mensajeExito",
                    "Mesa " + mesa.getNum() + " cancelada y liberada correctamente.");
        } catch (Exception e) {
            redirect.addFlashAttribute("mensajeError", "Error al cancelar mesa: " + e.getMessage());
        }
        return "redirect:/mesa";
    }
}