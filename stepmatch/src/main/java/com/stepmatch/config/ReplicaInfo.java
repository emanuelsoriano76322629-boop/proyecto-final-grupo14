package com.stepmatch.config;

import java.net.InetAddress;

/** Nombre de la réplica (hostname del contenedor), calculado una sola vez. */
public final class ReplicaInfo {

    private static final String NOMBRE = calcular();

    private ReplicaInfo() {
    }

    public static String nombre() {
        return NOMBRE;
    }

    private static String calcular() {
        String host = System.getenv("HOSTNAME");
        if (host != null && !host.isBlank()) {
            return host;
        }
        try {
            return InetAddress.getLocalHost().getHostName();
        } catch (Exception e) {
            return "desconocida";
        }
    }
}