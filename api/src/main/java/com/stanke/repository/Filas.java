package com.stanke.repository;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Ayuda para las consultas de solo lectura sobre vistas y funciones
 * (v_catalogo, fn_buscar_videojuegos, ...): JdbcTemplate.queryForList
 * devuelve cada fila como Map con los nombres de columna de PostgreSQL
 * (precio_vigente); aquí se pasan a camelCase (precioVigente) para que
 * el JSON tenga el mismo estilo que el resto de la API.
 */
final class Filas {

    private Filas() { }

    static List<Map<String, Object>> camel(List<Map<String, Object>> filas) {
        return filas.stream().map(Filas::camel).toList();
    }

    static Map<String, Object> camel(Map<String, Object> fila) {
        Map<String, Object> r = new LinkedHashMap<>();
        fila.forEach((k, v) -> r.put(aCamel(k), v));
        return r;
    }

    private static String aCamel(String columna) {
        StringBuilder sb = new StringBuilder();
        boolean mayuscula = false;
        for (char c : columna.toCharArray()) {
            if (c == '_') {
                mayuscula = true;
            } else {
                sb.append(mayuscula ? Character.toUpperCase(c) : c);
                mayuscula = false;
            }
        }
        return sb.toString();
    }
}
