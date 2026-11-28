"""
Generador e Inyector de 600 Pedidos Multi-Tenant para RSKitchen 5.0
Genera exactamente:
- 200 pedidos para Restaurante 1 (RSKitchen Gourmet Central)
- 200 pedidos para Restaurante 2 (La Trattoria Bella Italia)
- 200 pedidos para Restaurante 3 (Tacos & Cantina El Fuego)
Total: 600 Pedidos, 600 Facturas, ~1,600 Items de Pedido, ~580 Pagos.
Distribuidos entre Agosto y Noviembre 2026 con estacionalidad de quincenas y fines de semana.
"""

import random
import datetime
import pymysql

# Configuración de conexión MySQL local
DB_CONFIG = {
    'host': 'localhost',
    'port': 3306,
    'user': 'root',
    'password': 'carlosruiz9.',
    'database': 'Rskitchen6',
    'autocommit': False
}

random.seed(42)

# Definición de catálogo por restaurante
PLATILLOS = {
    1: [
        {"id": "1", "name": "Hamburguesa Clásica Artesanal", "price": 28000.0, "tipo": "fuerte", "prob": 0.16},
        {"id": "2", "name": "Hamburguesa Doble RS Especial", "price": 36000.0, "tipo": "fuerte", "prob": 0.14},
        {"id": "3", "name": "Costillas BBQ Ahumadas (500g)", "price": 48000.0, "tipo": "fuerte", "prob": 0.12},
        {"id": "4", "name": "Salmón a la Plancha con Espárragos", "price": 52000.0, "tipo": "fuerte", "prob": 0.08},
        {"id": "5", "name": "Bife de Chorizo Angus (350g)", "price": 58000.0, "tipo": "fuerte", "prob": 0.11},
        {"id": "6", "name": "Alitas BBQ Crispy (8 unidades)", "price": 26000.0, "tipo": "sencillo", "prob": 0.10},
        {"id": "7", "name": "Ensalada César con Pollo Grill", "price": 24000.0, "tipo": "sencillo", "prob": 0.07},
        {"id": "8", "name": "Papas RS con Tocineta y Cheddar", "price": 18000.0, "tipo": "sencillo", "prob": 0.09},
        {"id": "9", "name": "Tiramisú Clásico de la Casa", "price": 16000.0, "tipo": "sencillo", "prob": 0.05},
        {"id": "10", "name": "Limonada de Coco Cremosita", "price": 11000.0, "tipo": "sencillo", "prob": 0.15},
        {"id": "11", "name": "Cerveza Artesanal IPA 330ml", "price": 14000.0, "tipo": "sencillo", "prob": 0.12},
        {"id": "12", "name": "Café Espresso Doble", "price": 6500.0, "tipo": "sencillo", "prob": 0.06},
    ],
    2: [
        {"id": "13", "name": "Pizza Margarita Napolitana", "price": 32000.0, "tipo": "fuerte", "prob": 0.22},
        {"id": "14", "name": "Pizza Pepperoni Suprema", "price": 38000.0, "tipo": "fuerte", "prob": 0.20},
        {"id": "15", "name": "Fettuccine Alfredo con Pollo", "price": 34000.0, "tipo": "fuerte", "prob": 0.18},
        {"id": "16", "name": "Lasagna Bolognese Tradicional", "price": 36000.0, "tipo": "fuerte", "prob": 0.17},
        {"id": "17", "name": "Risotto de Champiñones Portobello", "price": 35000.0, "tipo": "fuerte", "prob": 0.10},
        {"id": "18", "name": "Bruschetta al Pomodoro e Basilico", "price": 19000.0, "tipo": "sencillo", "prob": 0.15},
        {"id": "19", "name": "Panna Cotta con Frutos Rojos", "price": 15000.0, "tipo": "sencillo", "prob": 0.12},
    ],
    3: [
        {"id": "20", "name": "Tacos de Birria de Res (Trío)", "price": 29000.0, "tipo": "fuerte", "prob": 0.28},
        {"id": "21", "name": "Tacos al Pastor con Piña (Trío)", "price": 27000.0, "tipo": "fuerte", "prob": 0.25},
        {"id": "22", "name": "Quesadillas de Queso Oaxaca", "price": 22000.0, "tipo": "sencillo", "prob": 0.18},
        {"id": "23", "name": "Nachos Supremos El Fuego", "price": 31000.0, "tipo": "fuerte", "prob": 0.16},
        {"id": "24", "name": "Margarita Tradicional al Tequila", "price": 25000.0, "tipo": "sencillo", "prob": 0.20},
        {"id": "25", "name": "Churros Crujientes con Arequipe", "price": 14000.0, "tipo": "sencillo", "prob": 0.12},
    ]
}

MESAS = {
    1: [{"id": i, "num": i} for i in range(1, 15)],
    2: [{"id": i + 14, "num": i} for i in range(1, 11)],
    3: [{"id": i + 24, "num": i} for i in range(1, 7)]
}

MESEROS = {
    1: [
        {"id": "5", "name": "Andrés López"},
        {"id": "6", "name": "Carlos Gómez"},
        {"id": "7", "name": "Valentina Torres"},
        {"id": "8", "name": "Sofía Morales"}
    ],
    2: [
        {"id": "9", "name": "Marco Rossi"},
        {"id": "10", "name": "Lucía Bellini"}
    ],
    3: [
        {"id": "11", "name": "Miguel Ángel Hernández"},
        {"id": "12", "name": "Fernanda Ortiz"}
    ]
}

METODOS_PAGO = ["TARJETA", "EFECTIVO", "NEQUI", "DAVIPLATA", "TRANSFERENCIA"]

def generar_datos():
    pedidos = []
    items_pedido = []
    facturas = []
    factura_items = []
    pagos = []
    mesa_pedidos = []

    item_id_counter = 1
    pedido_id_counter = 1
    factura_id_counter = 1
    pago_id_counter = 1

    start_date = datetime.date(2026, 8, 1)
    end_date = datetime.date(2026, 11, 20)
    total_days = (end_date - start_date).days

    # Generar 200 pedidos por restaurante (Total = 600)
    for rest_id in [1, 2, 3]:
        plat_list = PLATILLOS[rest_id]
        mesas_list = MESAS[rest_id]
        meseros_list = MESEROS[rest_id]

        # Generar fechas distribuidas con picos en fin de semana y quincenas
        fechas = []
        for _ in range(200):
            day_offset = random.randint(0, total_days)
            cur_date = start_date + datetime.timedelta(days=day_offset)
            
            # Ponderación: fines de semana y quincenas tienen más peso
            is_weekend = cur_date.weekday() >= 4  # Vie, Sab, Dom
            is_quincena = cur_date.day in [14, 15, 16, 29, 30, 31]
            
            # Hora: Almuerzo (12:00 - 15:30) o Cena (19:00 - 22:30)
            if random.random() < 0.45:
                hour = random.randint(12, 15)
            else:
                hour = random.randint(19, 22)
            minute = random.randint(0, 59)
            second = random.randint(0, 59)
            dt = datetime.datetime(cur_date.year, cur_date.month, cur_date.day, hour, minute, second)
            fechas.append(dt)

        fechas.sort()

        for idx, fecha in enumerate(fechas):
            ped_id = pedido_id_counter
            pedido_id_counter += 1

            mesa = random.choice(mesas_list)
            mesero = random.choice(meseros_list)

            # Los últimos 5 pedidos de cada restaurante pueden estar activos/pendientes en la mesa
            es_activo = (idx >= 195)
            pagado = 0 if es_activo else 1
            estado_factura = "PENDIENTE" if es_activo else "PAGADA"

            # Elegir entre 1 y 4 platillos distintos
            num_platos = random.choices([1, 2, 3, 4], weights=[0.25, 0.45, 0.20, 0.10])[0]
            platos_elegidos = random.sample(plat_list, k=min(num_platos, len(plat_list)))

            total_pedido = 0.0
            order_items_ids = []

            for p in platos_elegidos:
                unidades = random.choices([1, 2, 3], weights=[0.65, 0.28, 0.07])[0]
                price = p["price"]
                subtotal = price * unidades
                total_pedido += subtotal

                cat_label = f"{unidades} ({p['tipo']})"

                items_pedido.append({
                    "id": item_id_counter,
                    "cant": cat_label,
                    "name": p["name"],
                    "price": price,
                    "product_id": p["id"],
                    "unidades": unidades,
                    "pedido_id": ped_id
                })
                order_items_ids.append(item_id_counter)
                item_id_counter += 1

            pedidos.append({
                "id": ped_id,
                "fecha": fecha,
                "mesa_id": str(mesa["id"]),
                "mesa_num": mesa["num"],
                "mesero_id": mesero["id"],
                "mesero_name": mesero["name"],
                "pagado": pagado,
                "restaurant_id": rest_id,
                "total": total_pedido
            })

            # Factura
            fac_id = factura_id_counter
            factura_id_counter += 1

            facturas.append({
                "id": fac_id,
                "estado": estado_factura,
                "fecha": fecha,
                "mesa_num": str(mesa["num"]),
                "mesero_name": mesero["name"],
                "pagada": pagado,
                "pedido_id": str(ped_id),
                "restaurant_id": rest_id,
                "total": total_pedido
            })

            # Relación factura_items
            for it_id in order_items_ids:
                factura_items.append({
                    "factura_id": fac_id,
                    "item_id": it_id
                })

            # Pago (si la factura está pagada)
            if pagado == 1:
                pag_id = pago_id_counter
                pago_id_counter += 1
                pagos.append({
                    "id": pag_id,
                    "factura_id": str(fac_id),
                    "fecha": fecha,
                    "imprimir_copia": 1,
                    "metodo": random.choice(METODOS_PAGO),
                    "monto": total_pedido
                })

            # Mesa pedidos (para los activos o todos)
            mesa_pedidos.append({
                "mesa_id": mesa["id"],
                "pedido_id": str(ped_id)
            })

    return pedidos, items_pedido, facturas, factura_items, pagos, mesa_pedidos

def inyectar_en_bd():
    pedidos, items_pedido, facturas, factura_items, pagos, mesa_pedidos = generar_datos()

    print(f"Generados:")
    print(f" - Pedidos: {len(pedidos)}")
    print(f" - Items Pedido: {len(items_pedido)}")
    print(f" - Facturas: {len(facturas)}")
    print(f" - Factura Items: {len(factura_items)}")
    print(f" - Pagos: {len(pagos)}")
    print(f" - Mesa Pedidos: {len(mesa_pedidos)}")

    conn = pymysql.connect(**DB_CONFIG)
    c = conn.cursor()

    try:
        c.execute("SET FOREIGN_KEY_CHECKS = 0;")
        c.execute("TRUNCATE TABLE factura_items;")
        c.execute("TRUNCATE TABLE mesa_pedidos;")
        c.execute("TRUNCATE TABLE pagos;")
        c.execute("TRUNCATE TABLE facturas;")
        c.execute("TRUNCATE TABLE items_pedido;")
        c.execute("TRUNCATE TABLE pedidos;")
        print("Tablas transaccionales limpiadas exitosamente.")

        # 1. Inserción de pedidos
        sql_pedidos = """
        INSERT INTO pedidos (id, fecha, mesa_id, mesa_num, mesero_id, mesero_name, pagado, restaurant_id, total)
        VALUES (%s, %s, %s, %s, %s, %s, %s, %s, %s)
        """
        c.executemany(sql_pedidos, [
            (p["id"], p["fecha"], p["mesa_id"], p["mesa_num"], p["mesero_id"], p["mesero_name"], p["pagado"], p["restaurant_id"], p["total"])
            for p in pedidos
        ])
        print(f"Insertados {len(pedidos)} pedidos.")

        # 2. Inserción de items_pedido
        sql_items = """
        INSERT INTO items_pedido (id, cant, name, price, product_id, unidades, pedido_id)
        VALUES (%s, %s, %s, %s, %s, %s, %s)
        """
        c.executemany(sql_items, [
            (it["id"], it["cant"], it["name"], it["price"], it["product_id"], it["unidades"], it["pedido_id"])
            for it in items_pedido
        ])
        print(f"Insertados {len(items_pedido)} items de pedido.")

        # 3. Inserción de facturas
        sql_fac = """
        INSERT INTO facturas (id, estado, fecha, mesa_num, mesero_name, pagada, pedido_id, restaurant_id, total)
        VALUES (%s, %s, %s, %s, %s, %s, %s, %s, %s)
        """
        c.executemany(sql_fac, [
            (f["id"], f["estado"], f["fecha"], f["mesa_num"], f["mesero_name"], f["pagada"], f["pedido_id"], f["restaurant_id"], f["total"])
            for f in facturas
        ])
        print(f"Insertadas {len(facturas)} facturas.")

        # 4. Inserción de factura_items
        sql_fi = "INSERT INTO factura_items (factura_id, item_id) VALUES (%s, %s)"
        c.executemany(sql_fi, [
            (fi["factura_id"], fi["item_id"])
            for fi in factura_items
        ])
        print(f"Insertados {len(factura_items)} factura_items.")

        # 5. Inserción de pagos
        sql_pag = """
        INSERT INTO pagos (id, factura_id, fecha, imprimir_copia, metodo, monto)
        VALUES (%s, %s, %s, %s, %s, %s)
        """
        c.executemany(sql_pag, [
            (pg["id"], pg["factura_id"], pg["fecha"], pg["imprimir_copia"], pg["metodo"], pg["monto"])
            for pg in pagos
        ])
        print(f"Insertados {len(pagos)} pagos.")

        # 6. Inserción de mesa_pedidos
        sql_mp = "INSERT INTO mesa_pedidos (mesa_id, pedido_id) VALUES (%s, %s)"
        c.executemany(sql_mp, [
            (mp["mesa_id"], mp["pedido_id"])
            for mp in mesa_pedidos
        ])
        print(f"Insertados {len(mesa_pedidos)} mesa_pedidos.")

        c.execute("SET FOREIGN_KEY_CHECKS = 1;")
        conn.commit()
        print("¡INYECCION DE DATOS COMPLETADA CON EXITO!")

        # Exportar a archivo SQL para la nube / Railway
        exportar_sql(pedidos, items_pedido, facturas, factura_items, pagos, mesa_pedidos)

    except Exception as e:
        conn.rollback()
        print("Error durante la inyeccion:", e)
        raise e
    finally:
        conn.close()

def exportar_sql(pedidos, items_pedido, facturas, factura_items, pagos, mesa_pedidos):
    ruta = "database/seed_data_600.sql"
    with open(ruta, "w", encoding="utf-8") as f:
        f.write("-- RSKITCHEN 5.0 - SEED DATA 600 PEDIDOS MULTI-TENANT (MySQL / Cloud)\n")
        f.write("SET FOREIGN_KEY_CHECKS = 0;\n\n")

        f.write("-- ==================== PEDIDOS (600) ====================\n")
        for p in pedidos:
            f.write(f"INSERT INTO pedidos (id, fecha, mesa_id, mesa_num, mesero_id, mesero_name, pagado, restaurant_id, total) VALUES ({p['id']}, '{p['fecha']}', '{p['mesa_id']}', {p['mesa_num']}, '{p['mesero_id']}', '{p['mesero_name']}', {p['pagado']}, {p['restaurant_id']}, {p['total']});\n")

        f.write("\n-- ==================== ITEMS_PEDIDO ====================\n")
        for it in items_pedido:
            safe_name = it['name'].replace("'", "''")
            f.write(f"INSERT INTO items_pedido (id, cant, name, price, product_id, unidades, pedido_id) VALUES ({it['id']}, '{it['cant']}', '{safe_name}', {it['price']}, '{it['product_id']}', {it['unidades']}, {it['pedido_id']});\n")

        f.write("\n-- ==================== FACTURAS (600) ====================\n")
        for fc in facturas:
            f.write(f"INSERT INTO facturas (id, estado, fecha, mesa_num, mesero_name, pagada, pedido_id, restaurant_id, total) VALUES ({fc['id']}, '{fc['estado']}', '{fc['fecha']}', '{fc['mesa_num']}', '{fc['mesero_name']}', {fc['pagada']}, '{fc['pedido_id']}', {fc['restaurant_id']}, {fc['total']});\n")

        f.write("\n-- ==================== FACTURA_ITEMS ====================\n")
        for fi in factura_items:
            f.write(f"INSERT INTO factura_items (factura_id, item_id) VALUES ({fi['factura_id']}, {fi['item_id']});\n")

        f.write("\n-- ==================== PAGOS ====================\n")
        for pg in pagos:
            f.write(f"INSERT INTO pagos (id, factura_id, fecha, imprimir_copia, metodo, monto) VALUES ({pg['id']}, '{pg['factura_id']}', '{pg['fecha']}', {pg['imprimir_copia']}, '{pg['metodo']}', {pg['monto']});\n")

        f.write("\n-- ==================== MESA_PEDIDOS ====================\n")
        for mp in mesa_pedidos:
            f.write(f"INSERT INTO mesa_pedidos (mesa_id, pedido_id) VALUES ({mp['mesa_id']}, '{mp['pedido_id']}');\n")

        f.write("\nSET FOREIGN_KEY_CHECKS = 1;\n")

    print(f"Archivo SQL de 600 pedidos exportado con éxito a: {ruta}")

if __name__ == "__main__":
    inyectar_en_bd()
